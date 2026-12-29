import hmac
import json
import os
import threading
import time
import re
import urllib.error
import urllib.request
from collections import deque
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

MAX_BODY = 400_000
WINDOW_SECONDS = 60
MAX_REQUESTS = 12
MAX_PARALLEL = 2

SYSTEM = (
    "Sen ATLAS, Türkçe konuşan kişisel bir yapay zekâ asistanısın. "
    "Doğal, kısa ve yardımcı ol. Belirsizlikleri dürüstçe belirt. "
    "Telefon üzerinde işlem yapabildiğini iddia etme: "
    "telefon komutlarını Android uygulaması işletir. "
    "İnternet araması veya gerçek zamanlı veri erişimin yok."
)


class RateLimit:

    def __init__(
        self,
        limit=MAX_REQUESTS,
        window=WINDOW_SECONDS
    ):
        self.limit = limit
        self.window = window
        self.entries = deque()
        self.lock = threading.Lock()

    def allow(self):

        now = time.monotonic()

        with self.lock:

            while (
                self.entries
                and self.entries[0] <= now - self.window
            ):
                self.entries.popleft()

            if len(self.entries) >= self.limit:
                return False

            self.entries.append(now)
            return True


def provider_input(payload):

    if not isinstance(payload, dict):
        raise ValueError("invalid payload")

    messages = payload.get("messages")

    if (
        not isinstance(messages, list)
        or not 1 <= len(messages) <= 16
    ):
        raise ValueError("invalid messages")

    result = []

    for message in messages:

        if not isinstance(message, dict):
            raise ValueError("invalid message")

        role = message.get("role")
        text = message.get("text")

        if (
            role not in ("user", "assistant")
            or not isinstance(text, str)
            or not 1 <= len(text.strip()) <= 4000
            or len(text) > 4000
        ):
            raise ValueError("invalid message")

        result.append({
            "role": role,
            "content": text
        })

    if result[-1]["role"] != "user":
        raise ValueError("last message must be from user")

    return result


def gemini_contents(messages):

    turns = []

    for message in messages:

        role = (
            "user"
            if message["role"] == "user"
            else "model"
        )

        if not turns and role == "model":
            continue

        part = {"text": message["content"]}

        if turns and turns[-1]["role"] == role:
            turns[-1]["parts"].append(part)
        else:
            turns.append({
                "role": role,
                "parts": [part]
            })

    return turns


def extract_text(data):

    candidates = data.get("candidates") or []

    if not candidates:
        return ""

    parts = candidates[0].get(
        "content", {}
    ).get("parts", [])

    return "\n".join(
        p["text"]
        for p in parts
        if isinstance(p, dict)
        and isinstance(p.get("text"), str)
        and not p.get("thought", False)
    ).strip()


def request_gemini(messages, api_key, model):

    if not re.fullmatch(
        r"[A-Za-z0-9._-]{1,100}",
        model
    ):
        raise ValueError("invalid model")

    body = json.dumps({
        "systemInstruction": {
            "parts": [{"text": SYSTEM}]
        },
        "contents": gemini_contents(messages),
        "generationConfig": {
            "maxOutputTokens": 1600,
            "candidateCount": 1
        }
    }, ensure_ascii=False).encode("utf-8")

    url = (
        "https://generativelanguage.googleapis.com/"
        "v1beta/models/"
        + model
        + ":generateContent"
    )

    req = urllib.request.Request(
        url,
        data=body,
        method="POST",
        headers={
            "x-goog-api-key": api_key,
            "Content-Type": "application/json"
        }
    )

    class NoRedirect(urllib.request.HTTPRedirectHandler):

        def redirect_request(self, *args, **kwargs):
            return None

    with urllib.request.build_opener(
        NoRedirect()
    ).open(req, timeout=50) as response:

        data = json.loads(
            response.read(2_000_000)
        )

    text = extract_text(data)

    if not text:

        if (
            data.get(
                "promptFeedback", {}
            ).get("blockReason")
            or any(
                c.get("finishReason") in (
                    "SAFETY",
                    "PROHIBITED_CONTENT",
                    "BLOCKLIST",
                    "SPII",
                    "RECITATION"
                )
                for c in (data.get("candidates") or [])
            )
        ):
            return (
                "Bu isteğe yanıt üretemiyorum. "
                "Başka bir soru sorabilirsin."
            )

        raise ValueError("empty Gemini response")

    return text[:12000]


def handler_factory(
    api_key,
    token,
    model,
    provider=request_gemini
):

    limiter = RateLimit()

    slots = threading.BoundedSemaphore(
        MAX_PARALLEL
    )

    class Handler(BaseHTTPRequestHandler):

        def setup(self):
            super().setup()
            self.connection.settimeout(15)

        def log_message(self, *_):
            pass

        def send_json(self, status, payload):

            data = json.dumps(
                payload,
                ensure_ascii=False
            ).encode("utf-8")

            self.send_response(status)

            self.send_header(
                "Content-Type",
                "application/json; charset=utf-8"
            )

            self.send_header(
                "Content-Length",
                str(len(data))
            )

            self.send_header(
                "Cache-Control",
                "no-store"
            )

            self.send_header(
                "Connection",
                "close"
            )

            self.end_headers()
            self.wfile.write(data)

            self.close_connection = True

        def do_GET(self):

            if self.path == "/health":
                self.send_json(
                    200,
                    {"status": "ok"}
                )
            else:
                self.send_json(
                    404,
                    {"error": "not found"}
                )

        def do_POST(self):

            if self.path != "/chat":

                return self.send_json(
                    404,
                    {"error": "not found"}
                )

            header = self.headers.get(
                "Authorization", ""
            ).encode("utf-8")

            expected = (
                "Bearer " + token
            ).encode("utf-8")

            if not hmac.compare_digest(
                header,
                expected
            ):

                return self.send_json(
                    401,
                    {"error": "unauthorized"}
                )

            if (
                self.headers.get_content_type()
                != "application/json"
            ):

                return self.send_json(
                    415,
                    {"error": "JSON required"}
                )

            try:

                length = int(
                    self.headers.get(
                        "Content-Length",
                        "0"
                    )
                )

                if not 1 <= length <= MAX_BODY:

                    return self.send_json(
                        413,
                        {"error": "invalid body size"}
                    )

                messages = provider_input(
                    json.loads(
                        self.rfile.read(length)
                    )
                )

            except (ValueError, UnicodeError, OSError):

                return self.send_json(
                    400,
                    {"error": "invalid request"}
                )

            if (
                not limiter.allow()
                or not slots.acquire(blocking=False)
            ):

                return self.send_json(
                    429,
                    {"error": "rate limit"}
                )

            try:

                reply = provider(
                    messages,
                    api_key,
                    model
                )

                self.send_json(
                    200,
                    {"reply": reply}
                )

            except urllib.error.HTTPError as exc:

                print(
                    "Gemini upstream HTTP status:",
                    exc.code,
                    flush=True
                )

                self.send_json(
                    429 if exc.code == 429 else 502,
                    {"error": "provider failure"}
                )

            except (
                OSError,
                ValueError,
                TypeError,
                AttributeError
            ):

                self.send_json(
                    502,
                    {"error": "provider failure"}
                )

            finally:
                slots.release()

    return Handler


def main():

    key = os.environ.get(
        "GEMINI_API_KEY", ""
    ).strip()

    token = os.environ.get(
        "ATLAS_TOKEN", ""
    ).strip()

    model = os.environ.get(
        "GEMINI_MODEL",
        "gemini-3.1-flash-lite"
    ).strip()

    if (
        not key
        or len(token) < 32
        or not token.isascii()
        or any(c.isspace() for c in token)
        or not model
    ):

        raise SystemExit(
            "Set GEMINI_API_KEY, ATLAS_TOKEN "
            "(min. 32 ASCII characters, no spaces), "
            "and optionally GEMINI_MODEL."
        )

    port = int(
        os.environ.get("PORT", "8080")
    )

    server = ThreadingHTTPServer(
        ("0.0.0.0", port),
        handler_factory(
            key,
            token,
            model
        )
    )

    print("ATLAS server ready", flush=True)

    server.serve_forever()


if __name__ == "__main__":
    main()
