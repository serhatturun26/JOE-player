import http.client
import json
import threading
import unittest

from unittest.mock import patch
from io import BytesIO
from http.server import ThreadingHTTPServer

from atlas_server import (
    extract_text,
    provider_input,
    handler_factory,
    RateLimit,
    gemini_contents,
    request_gemini
)


class AtlasTests(unittest.TestCase):

    def test_roles_and_validation(self):

        self.assertEqual(
            provider_input({
                "messages": [
                    {
                        "role": "user",
                        "text": "Merhaba"
                    }
                ]
            }),
            [
                {
                    "role": "user",
                    "content": "Merhaba"
                }
            ]
        )

        with self.assertRaises(ValueError):
            provider_input({
                "messages": [
                    {
                        "role": "system",
                        "text": "x"
                    }
                ]
            })

        with self.assertRaises(ValueError):
            provider_input({
                "messages": [
                    {
                        "role": "assistant",
                        "text": "x"
                    }
                ]
            })

        with self.assertRaises(ValueError):
            provider_input({
                "messages": []
            })


    def test_extract_multiple_outputs(self):

        data = {
            "candidates": [
                {
                    "content": {
                        "parts": [
                            {
                                "text": "hidden",
                                "thought": True
                            },
                            {"text": "Merhaba"},
                            {"text": "Serhat"}
                        ]
                    }
                }
            ]
        }

        self.assertEqual(
            extract_text(data),
            "Merhaba\nSerhat"
        )

        self.assertEqual(
            extract_text({"candidates": []}),
            ""
        )


    def test_gemini_roles(self):

        messages = [
            {"role": "assistant", "content": "old"},
            {"role": "user", "content": "one"},
            {"role": "user", "content": "two"},
            {"role": "assistant", "content": "reply"},
            {"role": "user", "content": "last"}
        ]

        turn = gemini_contents(messages)

        self.assertEqual(
            [m["role"] for m in turn],
            ["user", "model", "user"]
        )

        self.assertEqual(
            turn[0]["parts"],
            [{"text": "one"}, {"text": "two"}]
        )


    def test_gemini_request_contract(self):

        class FakeOpener:

            def open(self, req, timeout):

                self.req = req

                return BytesIO(
                    json.dumps({
                        "candidates": [
                            {
                                "content": {
                                    "parts": [
                                        {"text": "Merhaba"}
                                    ]
                                }
                            }
                        ]
                    }).encode()
                )

        fake = FakeOpener()

        with patch(
            "atlas_server.urllib.request.build_opener",
            return_value=fake
        ):

            text = request_gemini(
                [{"role": "user", "content": "Selam"}],
                "test-key",
                "gemini-3.1-flash-lite"
            )

        self.assertEqual(text, "Merhaba")

        self.assertEqual(
            fake.req.full_url,
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent"
        )

        self.assertEqual(
            fake.req.get_header("X-goog-api-key"),
            "test-key"
        )

        body = json.loads(fake.req.data)

        self.assertEqual(
            body["contents"],
            [
                {
                    "role": "user",
                    "parts": [{"text": "Selam"}]
                }
            ]
        )

        self.assertNotIn(
            "test-key",
            fake.req.data.decode()
        )


    def test_limit(self):

        limit = RateLimit(limit=1)

        self.assertTrue(limit.allow())
        self.assertFalse(limit.allow())


    def test_http_proxy(self):

        def fake(messages, key, model):

            self.assertEqual(
                messages[-1]["content"],
                "Merhaba"
            )

            self.assertEqual(key, "dummy-key")

            return "Merhaba Serhat"

        server = ThreadingHTTPServer(
            ("127.0.0.1", 0),
            handler_factory(
                "dummy-key",
                "dummy-token",
                "fake-model",
                fake
            )
        )

        thread = threading.Thread(
            target=server.serve_forever,
            daemon=True
        )

        thread.start()

        try:

            client = http.client.HTTPConnection(
                "127.0.0.1",
                server.server_port,
                timeout=3
            )

            client.request("GET", "/health")

            response = client.getresponse()

            self.assertEqual(response.status, 200)

            response.read()

            payload = json.dumps({
                "messages": [
                    {
                        "role": "user",
                        "text": "Merhaba"
                    }
                ]
            })

            client.request(
                "POST",
                "/chat",
                payload,
                {"Content-Type": "application/json"}
            )

            response = client.getresponse()

            self.assertEqual(response.status, 401)

            response.read()

            client.request(
                "POST",
                "/chat",
                payload,
                {
                    "Content-Type": "application/json",
                    "Authorization": "Bearer dummy-token"
                }
            )

            response = client.getresponse()

            self.assertEqual(response.status, 200)

            self.assertEqual(
                json.loads(response.read()),
                {"reply": "Merhaba Serhat"}
            )

            client.close()

        finally:

            server.shutdown()
            server.server_close()
            thread.join()


if __name__ == "__main__":
    unittest.main()
