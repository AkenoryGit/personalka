"""Выпуск в TestFlight без Apple: testflight.py разговаривает с подставным App Store Connect.

Настоящий выпуск не отрепетируешь — людям уйдёт уведомление, поэтому порядок действий проверяется здесь.

Запуск: python3 -m unittest .github/scripts/test-testflight.py  (или сам файл)
"""
import contextlib
import importlib.util
import io
import json
import os
import re
import sys
import threading
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import ec

BUILD = "b903"


class Apple:
    """Одна сборка, одна внешняя и одна внутренняя группа."""

    def __init__(self, looks: list[tuple[str, str]], refusals: int = 0, approves: bool = True, locales: tuple = ("ru",)):
        self.looks, self.refusals, self.approves = looks, refusals, approves
        self.texts = {f"l{i}": [locale, None] for i, locale in enumerate(locales)}
        self.notify = False
        self.outside = ""
        self.opened: list[str] = []
        self.changes: list[str] = []

    def builds(self) -> dict:
        if self.looks:
            done, self.outside = self.looks.pop(0)
        else:
            done = "VALID"
            if self.outside == "WAITING_FOR_BETA_REVIEW" and self.approves and self.opened:
                self.outside = "IN_BETA_TESTING"
        if not done:
            return {"data": []}
        return {
            "data": [{"type": "builds", "id": BUILD, "attributes": {"version": "903", "processingState": done}}],
            "included": [{"type": "buildBetaDetails", "id": BUILD, "attributes": {"externalBuildState": self.outside}}],
        }

    def read(self, path: str, query: str) -> dict:
        if path == "apps":
            return {"data": [{"id": "app"}]}
        if path == "builds":
            if "betaReviewState" in query:
                return {"data": [{"attributes": {"version": "901"}}]}
            if "sort=-uploadedDate" in query:
                return {"data": [{"attributes": {"version": "903"}}], "included": [{"type": "preReleaseVersions", "attributes": {"version": "0.1.0"}}]}
            return self.builds()
        if path == f"builds/{BUILD}/betaBuildLocalizations":
            return {"data": [{"id": k, "attributes": {"locale": v[0], "whatsNew": v[1]}} for k, v in self.texts.items()]}
        if path == f"builds/{BUILD}/buildBetaDetail":
            return {"data": {"id": BUILD, "attributes": {"autoNotifyEnabled": self.notify}}}
        if path == "betaGroups":
            return {"data": [{"id": "in", "attributes": {"isInternalGroup": True}}, {"id": "out", "attributes": {"isInternalGroup": False}}]}
        if path == "betaGroups/out/relationships/builds":
            return {"data": [{"id": "b539"}] + [{"id": BUILD} for _ in self.opened]}
        raise KeyError(path)

    def write(self, method: str, path: str, data) -> int:
        self.changes.append(f"{method} {re.sub(r'/(l[0-9]+|b903)$', '', path)}")
        if path == "betaAppReviewSubmissions":
            assert data["relationships"]["build"]["data"]["id"] == BUILD
            if self.refusals:
                self.refusals -= 1
                return 422
            self.outside = "WAITING_FOR_BETA_REVIEW"
        elif path.startswith("betaBuildLocalizations/"):
            self.texts[path.split("/")[1]][1] = data["attributes"]["whatsNew"]
        elif path == "betaBuildLocalizations":
            self.texts["new"] = [data["attributes"]["locale"], data["attributes"]["whatsNew"]]
        elif path == f"buildBetaDetails/{BUILD}":
            self.notify = data["attributes"]["autoNotifyEnabled"]
        elif path == "betaGroups/out/relationships/builds":
            assert [b["id"] for b in data] == [BUILD]
            self.opened.append(BUILD)
            return 204
        else:
            return 404
        return 201 if method == "POST" else 200


class Handler(BaseHTTPRequestHandler):
    apple: Apple

    def answer(self, code: int, body: dict | None = None) -> None:
        self.send_response(code)
        self.end_headers()
        if body is not None and code != 204:
            self.wfile.write(json.dumps(body).encode())

    def do_GET(self):
        path, _, query = self.path.partition("?")
        self.answer(200, self.apple.read(path.strip("/"), query))

    def change(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        code = self.apple.write(self.command, self.path.strip("/"), body["data"])
        self.answer(code, {"errors": [{"code": "ENTITY_UNPROCESSABLE", "detail": "Please try again later."}]} if code == 422 else {})

    do_POST = do_PATCH = change

    def log_message(self, *args):
        pass


class ReleaseTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.server = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
        threading.Thread(target=cls.server.serve_forever, daemon=True).start()
        key = ec.generate_private_key(ec.SECP256R1()).private_bytes(
            serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8, serialization.NoEncryption())
        os.environ.update(ASC_API=f"http://127.0.0.1:{cls.server.server_port}", ASC_PAUSE="0.01", ASC_KEY_ID="K", ASC_ISSUER_ID="I", ASC_KEY_P8=key.decode())
        spec = importlib.util.spec_from_file_location("testflight", Path(__file__).with_name("testflight.py"))
        cls.script = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(cls.script)

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()

    def release(self, apple: Apple, *args: str) -> tuple[int, str]:
        Handler.apple = apple
        sys.argv = ["testflight.py", "release", *(args or ("--version", "0.1.0", "--build", "903"))]
        out, code = io.StringIO(), 0
        with contextlib.redirect_stdout(out):
            try:
                self.script.main()
            except SystemExit as e:
                code = e.code
        return code, out.getvalue()

    def test_everything_in_order(self):
        apple = Apple([("", ""), ("PROCESSING", "PROCESSING"), ("VALID", "PROCESSING"), ("VALID", "READY_FOR_BETA_SUBMISSION")], locales=("en-US", "ru"))
        code, out = self.release(apple)
        self.assertEqual(0, code, out)
        self.assertIn("::notice title=iPhone: TestFlight::Сборка 0.1.0 (903) у людей", out)
        self.assertEqual([
            "PATCH betaBuildLocalizations", "PATCH betaBuildLocalizations", "PATCH buildBetaDetails",
            "POST betaAppReviewSubmissions", "POST betaGroups/out/relationships/builds",
        ], apple.changes)
        self.assertTrue(apple.notify)
        self.assertEqual({self.script.WHAT_TO_TEST.read_text(encoding="utf-8").strip()}, {text for _, text in apple.texts.values()})
        # Второй запуск ничего не трогает.
        apple.changes.clear()
        self.assertEqual(0, self.release(apple)[0])
        self.assertEqual([], apple.changes)

    def test_waits_for_review(self):
        apple = Apple([("VALID", "READY_FOR_BETA_SUBMISSION")], approves=False, locales=())
        code, out = self.release(apple)
        self.assertEqual(0, code, out)
        self.assertIn("ждёт проверки Apple. Одобрят — TestFlight сам пришлёт людям уведомление", out)
        self.assertEqual("ru", apple.texts["new"][0])
        self.assertEqual([BUILD], apple.opened)

    def test_try_again_later(self):
        apple = Apple([("VALID", "READY_FOR_BETA_SUBMISSION")], refusals=2)
        self.assertEqual(0, self.release(apple)[0])
        self.assertEqual(3, apple.changes.count("POST betaAppReviewSubmissions"))
        self.assertEqual([BUILD], apple.opened)

    def test_refused_is_not_opened(self):
        # Сборка в группе, но не на проверке: в App Store Connect кнопки «Отправить» у неё уже нет.
        apple = Apple([("VALID", "READY_FOR_BETA_SUBMISSION")], refusals=99)
        code, out = self.release(apple)
        self.assertEqual(1, code)
        self.assertIn("::error title=iPhone: TestFlight::Apple не приняла сборку 0.1.0 (903)", out)
        self.assertIn("Ещё на проверке — сборка 901.", out)
        self.assertEqual([], apple.opened)

    def test_broken_build(self):
        code, out = self.release(Apple([("PROCESSING", ""), ("INVALID", "")]))
        self.assertEqual(1, code)
        self.assertIn("INVALID", out)

    def test_dry_changes_nothing(self):
        apple = Apple([("VALID", "READY_FOR_BETA_SUBMISSION")])
        code, out = self.release(apple, "--dry")
        self.assertEqual(0, code, out)
        self.assertEqual([], apple.changes)
        self.assertEqual(4, out.count("сделал бы: "), out)
        self.assertIn("Сборка 0.1.0 (903): проба, ничего не изменено", out)


if __name__ == "__main__":
    unittest.main()
