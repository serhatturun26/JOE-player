import http.client
import json
import threading
import unittest

from http.server import ThreadingHTTPServer

from atlas_server import (
    extract_text,
    provider_input,
    handler_factory,
    RateLimit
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

        self.assertEqual(

            extract_text({
                "output": [

                    {
                        "type": "reasoning"
                    },

                    {
                        "type": "message",

                        "content": [

                            {
                                "type": "output_text",
                                "text": "Merhaba"
                            },

                            {
                                "type": "output_text",
                                "text": "Serhat"
                            }
                        ]
                    }
                ]
            }),

            "Merhaba\nSerhat"
        )

    def test_limit(self):

        limit = RateLimit(limit=1)

        self.assertTrue(
            limit.allow()
        )

        self.assertFalse(
            limit.allow()
        )

    def test_http_proxy(self):

        def fake(messages, key, model):

            self.assertEqual(

                messages[-1]["content"],

                "Merhaba"
            )

            self.assertEqual(

                key,

                "dummy-key"
            )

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

            client.request(
                "GET",
                "/health"
            )

            response = client.getresponse()

            self.assertEqual(
                response.status,
                200
            )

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

                {
                    "Content-Type": "application/json"
                }
            )

            response = client.getresponse()

            self.assertEqual(
                response.status,
                401
            )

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

            self.assertEqual(
                response.status,
                200
            )

            self.assertEqual(

                json.loads(response.read()),

                {
                    "reply": "Merhaba Serhat"
                }
            )

            client.close()

        finally:

            server.shutdown()

            server.server_close()

            thread.join()


if __name__ == "__main__":

    unittest.main()
