#!/usr/bin/env python3
"""Проверка обновления на эмуляторе Android (шаг 5.59) — её запускает `.github/workflows/upgrade.yml`.

Телефон проходит тот же путь, что и люди: стоит прежняя сборка, 0.1.647, в ней данные и вход в аккаунт,
дальше новую версию предлагает и ставит само приложение. Потом сверяется база до и после, очередь правок и сервер.

Настоящие сервер и GitHub не участвуют. Их адреса на время проверки ведут сюда: сервер собран из этого же кода и стоит
на чистой базе PostgreSQL, вместо страницы релиза отвечает [Front]. Дорога к настоящему серверу закрыта в iptables,
поэтому промах с адресом закончится ошибкой, а не записью в чужие данные.

Сценарии: A — обновление с данными и неотправленной правкой, C — итог месяца 2 января, B — старая и новая версия на
одном аккаунте, D — первая установка и обновление с выдачей разрешения, E — виджеты, которые уже стоят на экране телефона
(вместо рабочего стола — программа из `widgets-android/`). Итоги — отметками и таблицей в сводке запуска, экраны — в папке `--out`.

Отдельно, только по просьбе (`--only R`) — настоящий выпуск: телефон с прежней сборкой спрашивает настоящий GitHub и
обновляется на то, что лежит в «Последней сборке», как у людей. Аккаунта в нём нет, настоящий сервер закрыт и здесь.
"""
import argparse
import email
import email.header
import gzip
import hashlib
import http.client
import http.server
import json
import os
import re
import shlex
import shutil
import socketserver
import sqlite3
import ssl
import subprocess
import sys
import threading
import time
import traceback
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
import zipfile
from collections import namedtuple
from datetime import datetime, timedelta, timezone
from pathlib import Path

APP = "com.akenory.personalka"
DATA = f"/data/data/{APP}"
DESK = "com.akenory.personalka.desk"
WIDGETS = 10
SERVER = "trener.planovo-app.ru"
HOSTS = (SERVER, "api.github.com", "github.com")
RELEASE = "/repos/AkenoryGit/personalka/releases/tags/latest-build"
APK = "/AkenoryGit/personalka/releases/download/latest-build/personalka.apk"
LOCAL = "http://127.0.0.1:8090"
SCHEMA = max(int(p.stem) for p in Path(__file__).resolve().parents[2].glob("shared/data/schemas/*/*.json"))
CLUB = timezone(timedelta(hours=5))
NOW = datetime(2026, 12, 28, 16, 20, tzinfo=CLUB)
NEW_YEAR = datetime(2027, 1, 2, 10, 5, tzinfo=CLUB)
MAIL = "coach@example.com"
PASSWORD = "Proverka-2026"

Node = namedtuple("Node", "text desc cls x1 y1 x2 y2 click checked enabled pkg")


def log(text: str) -> None:
    print(f"{time.strftime('%H:%M:%S')} {text}", flush=True)


def run(*cmd, check=True, timeout=120, data=None, binary=False, env=None):
    done = subprocess.run(cmd, input=data, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=timeout, env=env)
    if check and done.returncode != 0:
        raise RuntimeError(f"{' '.join(map(str, cmd))[:300]} → {done.returncode}: {(done.stderr or done.stdout).decode(errors='replace')[-600:]}")
    return done.stdout if binary else done.stdout.decode(errors="replace")


def until(what: str, probe, timeout=60, pause=1.0):
    """Ждать, пока [probe] не ответит чем-то непустым."""
    end = time.time() + timeout
    while True:
        value = probe()
        if value:
            return value
        if time.time() > end:
            raise RuntimeError(f"не дождались: {what}")
        time.sleep(pause)


class Results:
    """Что проверено; первая же строка с ошибкой видна в отметке запуска. [name] — на чём: «Android, API 33», [what] — что."""

    def __init__(self, name: str, what: str = "Обновление"):
        self.name = name
        self.what = what
        self.rows: list[tuple[str, str, str]] = []

    def add(self, mark: str, title: str, detail: str = "") -> None:
        self.rows.append((mark, title, detail))
        log(f"[{mark}] {title}" + (f" — {detail}" if detail else ""))

    def check(self, title: str, good: bool, detail: str = "") -> bool:
        self.add("да" if good else "НЕТ", title, detail)
        return good

    def note(self, title: str, detail: str = "") -> None:
        self.add("—", title, detail)

    @property
    def failed(self) -> list[tuple[str, str, str]]:
        return [r for r in self.rows if r[0] == "НЕТ"]

    def report(self) -> None:
        def esc(text: str) -> str:
            return text.replace("%", "%25").replace("\r", "").replace("\n", "%0A")

        # Заголовок отметки кончается на запятой или двоеточии, поэтому в нём они тоже закрыты.
        def head(text: str) -> str:
            return esc(text).replace(":", "%3A").replace(",", "%2C")

        lines = [f"### {self.name}", "", "| | Проверка | Подробности |", "|---|---|---|"]
        lines += [f"| {m} | {t} | {d.replace('|', '/').replace(chr(10), '<br>')[:900]} |" for m, t, d in self.rows]
        if os.environ.get("GITHUB_STEP_SUMMARY"):
            with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as f:
                f.write("\n".join(lines) + "\n\n")
        passed = [f"{t}" + (f": {d}" if d and len(d) < 120 else "") for m, t, d in self.rows if m == "да"]
        print(f"::notice title={head(f'{self.what}, {self.name}: прошло проверок — {len(passed)}')}::{esc(chr(10).join(passed))}")
        for _, title, detail in self.failed[:8]:
            print(f"::error title={head(f'{self.what}, {self.name}')}::{esc(f'{title}. {detail}'[:1500])}")


# ─── Подставные почта, GitHub и сервер ───────────────────────────────────────────────────────────────────────────────

class Mail(socketserver.StreamRequestHandler):
    """Почтовый ящик: письмо никуда не уходит, код из темы лежит в [codes]."""

    codes: dict[str, str] = {}

    def say(self, line: str) -> None:
        self.wfile.write((line + "\r\n").encode())

    def handle(self):
        to = ""
        self.say("220 mail")
        while line := self.rfile.readline():
            word = line.decode(errors="replace").strip()
            up = word.upper()
            if up.startswith("EHLO"):
                self.say("250-mail")
                self.say("250 AUTH PLAIN")
            elif up.startswith("AUTH"):
                self.say("235 ok")
            elif up.startswith("RCPT"):
                to = re.search(r"<(.+)>", word).group(1)
                self.say("250 ok")
            elif up == "DATA":
                self.say("354 go")
                body = []
                while (part := self.rfile.readline()) not in (b".\r\n", b""):
                    body.append(part)
                subject = str(email.header.make_header(email.header.decode_header(email.message_from_bytes(b"".join(body))["Subject"])))
                if code := re.search(r"\d{6}", subject):
                    Mail.codes[to] = code.group()
                self.say("250 ok")
            elif up == "QUIT":
                self.say("221 bye")
                return
            else:
                self.say("250 ok")


class Front(http.server.BaseHTTPRequestHandler):
    """Все три адреса сразу: сервер — пересылкой, страница релиза и APK — свои."""

    protocol_version = "HTTP/1.1"
    online = True
    build = 0
    apk = b""
    seen: list[str] = []

    def log_message(self, *args):
        pass

    def body(self) -> bytes:
        if self.headers.get("Transfer-Encoding", "").lower() == "chunked":
            parts = []
            while size := int(self.rfile.readline().split(b";")[0].strip() or b"0", 16):
                parts.append(self.rfile.read(size))
                self.rfile.readline()
            self.rfile.readline()
            return b"".join(parts)
        return self.rfile.read(int(self.headers.get("Content-Length") or 0))

    def reply(self, status: int, data: bytes, kind: str) -> None:
        self.send_response(status)
        self.send_header("Content-Type", kind)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(data)

    def answer(self):
        host = (self.headers.get("Host") or "").split(":")[0]
        Front.seen.append(f"{self.command} {host}{self.path.split('?')[0]}")
        if host == SERVER:
            return self.forward()
        if host == "api.github.com" and self.path == RELEASE:
            digest = hashlib.sha256(Front.apk).hexdigest()
            asset = {
                "name": "personalka.apk", "state": "uploaded", "size": len(Front.apk), "digest": f"sha256:{digest}",
                "browser_download_url": f"https://github.com{APK}",
            }
            text = f"Сборка {Front.build} (версия 0.1.{Front.build}) из коммита 0000000. Ставится поверх прежней, данные сохраняются."
            return self.reply(200, json.dumps({"tag_name": "latest-build", "body": text, "assets": [asset]}).encode(), "application/json; charset=utf-8")
        if host == "github.com" and self.path == APK:
            return self.reply(200, Front.apk, "application/octet-stream")
        self.reply(404, b"{}", "application/json")

    def forward(self):
        data = self.body()
        if not Front.online:
            # Связи нет: соединение обрывается без ответа.
            self.close_connection = True
            self.connection.close()
            return
        link = http.client.HTTPConnection("127.0.0.1", 8090, timeout=60)
        try:
            skip = {"connection", "transfer-encoding", "content-length", "keep-alive"}
            link.request(self.command, self.path, data or None, {k: v for k, v in self.headers.items() if k.lower() not in skip})
            got = link.getresponse()
            answer = got.read()
        finally:
            link.close()
        self.send_response(got.status)
        for k, v in got.getheaders():
            if k.lower() not in skip:
                self.send_header(k, v)
        self.send_header("Content-Length", str(len(answer)))
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(answer)

    do_GET = do_POST = do_PUT = do_PATCH = do_DELETE = do_HEAD = answer


class Threads(http.server.ThreadingHTTPServer):
    daemon_threads = True
    request_queue_size = 64

    def handle_error(self, request, client_address):
        pass


class Stand:
    """Сервер «Персоналки» на чистой базе, почта и адреса, которые на время проверки ведут сюда."""

    def __init__(self, folder: Path, server_jar: Path):
        self.folder = folder
        self.jar = server_jar
        self.process: subprocess.Popen | None = None
        self.hosts_before: str | None = None

    def certificates(self) -> tuple[Path, str]:
        """Свой центр сертификации: телефон начинает ему доверять только на время проверки."""
        from cryptography import x509
        from cryptography.hazmat.primitives import hashes, serialization
        from cryptography.hazmat.primitives.asymmetric import rsa
        from cryptography.x509.oid import ExtendedKeyUsageOID, NameOID

        def key():
            return rsa.generate_private_key(public_exponent=65537, key_size=2048)

        def pem(k):
            return k.private_bytes(serialization.Encoding.PEM, serialization.PrivateFormat.TraditionalOpenSSL, serialization.NoEncryption())

        # С запасом назад: часы телефона в проверке стоят на 28 декабря 2026 года, когда бы она ни запускалась.
        since, till = datetime(2026, 1, 1), datetime(2028, 6, 1)
        ca_key, web_key = key(), key()
        ca_name = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "Personalka upgrade check")])
        usage = dict(
            digital_signature=True, content_commitment=False, key_encipherment=False, data_encipherment=False, key_agreement=False,
            key_cert_sign=True, crl_sign=True, encipher_only=False, decipher_only=False,
        )
        ca = (
            x509.CertificateBuilder().subject_name(ca_name).issuer_name(ca_name).public_key(ca_key.public_key())
            .serial_number(x509.random_serial_number()).not_valid_before(since).not_valid_after(till)
            .add_extension(x509.BasicConstraints(ca=True, path_length=None), critical=True)
            .add_extension(x509.KeyUsage(**usage), critical=True).sign(ca_key, hashes.SHA256())
        )
        web = (
            x509.CertificateBuilder().subject_name(x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, SERVER)])).issuer_name(ca_name)
            .public_key(web_key.public_key()).serial_number(x509.random_serial_number()).not_valid_before(since).not_valid_after(till)
            .add_extension(x509.SubjectAlternativeName([x509.DNSName(h) for h in HOSTS]), critical=False)
            .add_extension(x509.ExtendedKeyUsage([ExtendedKeyUsageOID.SERVER_AUTH]), critical=False).sign(ca_key, hashes.SHA256())
        )
        ca_file, web_file = self.folder / "ca.pem", self.folder / "web.pem"
        ca_file.write_bytes(ca.public_bytes(serialization.Encoding.PEM))
        web_file.write_bytes(web.public_bytes(serialization.Encoding.PEM) + pem(web_key))
        name = run("openssl", "x509", "-inform", "PEM", "-subject_hash_old", "-noout", "-in", str(ca_file)).strip()
        self.web_file = web_file
        return ca_file, name

    def listen(self, port=8443) -> None:
        mail = socketserver.ThreadingTCPServer(("127.0.0.1", 2525), Mail, bind_and_activate=False)
        mail.allow_reuse_address = mail.daemon_threads = True
        mail.server_bind()
        mail.server_activate()
        threading.Thread(target=mail.serve_forever, daemon=True).start()
        front = Threads(("0.0.0.0", port), Front)
        context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
        context.load_cert_chain(self.web_file)
        front.socket = context.wrap_socket(front.socket, server_side=True, do_handshake_on_connect=False)
        threading.Thread(target=front.serve_forever, daemon=True).start()

    def server(self) -> str:
        env = dict(
            os.environ, TRENER_DB_URL="jdbc:postgresql://127.0.0.1:5432/trener_test", TRENER_DB_USER="trener_test", TRENER_DB_PASSWORD="trener_test",
            TRENER_DOMAIN=SERVER, TRENER_PORT="8090", TRENER_SMTP_HOST="127.0.0.1", TRENER_SMTP_PORT="2525", TRENER_SMTP_TLS="none",
            TRENER_SMTP_USER="robot@example.com", TRENER_SMTP_PASSWORD="robot", TRENER_BACKUP_STATUS=str(self.folder / "backup-status"),
        )
        self.log = open(self.folder / "server.log", "wb")
        self.process = subprocess.Popen(["java", "-Xmx512m", "-jar", str(self.jar)], env=env, stdout=self.log, stderr=subprocess.STDOUT)

        def health():
            if self.process.poll() is not None:
                raise RuntimeError("сервер не запустился: " + (self.folder / "server.log").read_text(errors="replace")[-1500:])
            try:
                return urllib.request.urlopen(f"{LOCAL}/health", timeout=3).read().decode()
            except (urllib.error.URLError, OSError):
                return None

        return until("ответ сервера", health, 60)

    @staticmethod
    def shut() -> None:
        """Дорога к настоящему серверу закрыта."""
        real = {line.split()[0] for line in run("getent", "ahostsv4", SERVER, check=False).splitlines() if line.strip()}
        for ip in real - {"10.0.2.2", "127.0.0.1"}:
            run("sudo", "iptables", "-I", "OUTPUT", "-d", ip, "-j", "REJECT")

    def redirect(self) -> None:
        """Адреса — на этот компьютер (для телефона он 10.0.2.2), а настоящий сервер закрыт совсем."""
        self.shut()
        # Телефон стучится в 10.0.2.2:443, для этого компьютера это 127.0.0.1:443. Порт может быть занят — переводим на свой.
        run("sudo", "iptables", "-t", "nat", "-I", "OUTPUT", "-d", "127.0.0.1", "-p", "tcp", "--dport", "443", "-j", "REDIRECT", "--to-ports", "8443")
        self.hosts_before = Path("/etc/hosts").read_text()
        extra = "".join(f"10.0.2.2 {h}\n" for h in HOSTS)
        run("sudo", "tee", "/etc/hosts", data=(self.hosts_before.rstrip("\n") + "\n" + extra).encode())
        run("sudo", "resolvectl", "flush-caches", check=False)

    def close(self) -> None:
        if self.hosts_before is not None:
            run("sudo", "tee", "/etc/hosts", data=self.hosts_before.encode(), check=False)
            run("sudo", "resolvectl", "flush-caches", check=False)
        if self.process:
            self.process.terminate()

    def post(self, path: str, body: dict, token: str | None = None) -> dict:
        headers = {"Content-Type": "application/json"} | ({"Authorization": f"Bearer {token}"} if token else {})
        ask = urllib.request.Request(LOCAL + path, json.dumps(body).encode(), headers)
        try:
            return json.load(urllib.request.urlopen(ask, timeout=30))
        except urllib.error.HTTPError as e:
            raise RuntimeError(f"{path}: {e.code} {e.read().decode(errors='replace')[:300]}") from None

    def account(self, name="Андрей") -> None:
        """Аккаунт тренера: регистрация и код из письма — как в приложении."""
        self.post("/api/v1/auth/register", {"email": MAIL, "password": PASSWORD, "display_name": name})
        code = until("письмо с кодом", lambda: Mail.codes.get(MAIL), 20)
        self.post("/api/v1/auth/confirm", {"email": MAIL, "password": PASSWORD, "code": code, "device_name": "Проверка"})

    @staticmethod
    def sql(query: str) -> list[str]:
        env = dict(os.environ, PGPASSWORD="trener_test")
        out = run("psql", "-h", "127.0.0.1", "-U", "trener_test", "-d", "trener_test", "-At", "-c", query, env=env)
        return [line for line in out.split("\n") if line]

    def rows(self) -> dict[tuple[str, str], dict]:
        """Записи тренера на сервере: таблица и id → строка, как её прислал телефон."""
        got = map(json.loads, self.sql("SELECT json_build_object('e', entity, 'i', id, 'd', data)::text FROM sync_row WHERE owner <> ''"))
        return {(r["e"], r["i"]): r["d"] for r in got}


# ─── Телефон ─────────────────────────────────────────────────────────────────────────────────────────────────────────

class Phone:
    def __init__(self, out: Path, results: Results, api: int):
        self.out = out
        self.results = results
        self.api = api
        self.shots = 0

    def sh(self, command: str, check=True, timeout=90) -> str:
        return run("adb", "shell", command, check=check, timeout=timeout)

    # — экран —

    def nodes(self) -> list[Node]:
        """Что на экране. Окно «не отвечает» у системы на медленном эмуляторе — обычное дело: нажимаем «Подождать»."""
        path = "/data/local/tmp/ui.xml"
        for attempt in range(12):
            text = self.sh(f"rm -f {path}; uiautomator dump {path} >/dev/null 2>&1; cat {path} 2>/dev/null", check=False)
            if "<hierarchy" not in text:
                time.sleep(1)
                continue
            found = []
            for n in ET.fromstring(text[text.index("<?xml"):]).iter("node"):
                box = [int(v) for v in re.findall(r"-?\d+", n.get("bounds", "[0,0][0,0]"))]
                found.append(Node(
                    n.get("text") or "", n.get("content-desc") or "", (n.get("class") or "").rsplit(".", 1)[-1], *box,
                    n.get("clickable") == "true", n.get("checked") == "true", n.get("enabled") == "true", n.get("package") or "",
                ))
            stuck = next((n for n in found if "isn't responding" in n.text or "не отвечает" in n.text), None)
            wait = next((n for n in found if n.text in ("Wait", "Подождать")), None)
            if stuck and wait:
                self.results.note("Окно «не отвечает»", stuck.text)
                self.tap_at(wait)
                time.sleep(2)
                continue
            return found
        raise RuntimeError("экран не читается")

    @staticmethod
    def same(node: Node, what) -> bool:
        if isinstance(what, re.Pattern):
            return bool(what.search(node.text) or what.search(node.desc))
        return what in (node.text, node.desc)

    def texts(self, nodes=None) -> list[str]:
        return [t for n in (nodes if nodes is not None else self.nodes()) for t in (n.text, n.desc) if t]

    def seen(self, what, nodes=None) -> Node | None:
        return next((n for n in (nodes if nodes is not None else self.nodes()) if self.same(n, what) and n.x2 > n.x1 and n.y2 > n.y1), None)

    def wait(self, what, timeout=40) -> Node:
        end = time.time() + timeout
        while True:
            nodes = self.nodes()
            if node := self.seen(what, nodes):
                return node
            if time.time() > end:
                name = what.pattern if isinstance(what, re.Pattern) else what
                raise RuntimeError(f"на экране нет «{name}»; есть: {' | '.join(self.texts(nodes))[:700]}")
            time.sleep(0.7)

    def wait_any(self, *what, timeout=40) -> Node:
        return self.wait(re.compile("|".join(f"^{re.escape(w)}$" for w in what)), timeout)

    def gone(self, what, timeout=20) -> bool:
        end = time.time() + timeout
        while self.seen(what):
            if time.time() > end:
                return False
            time.sleep(0.7)
        return True

    def tap_at(self, node: Node) -> None:
        self.sh(f"input tap {(node.x1 + node.x2) // 2} {(node.y1 + node.y2) // 2}")

    def tap(self, what, timeout=40, pause=0.8) -> Node:
        node = self.wait(what, timeout)
        self.tap_at(node)
        time.sleep(pause)
        return node

    def tap_low(self, what, timeout=40, pause=1.0) -> None:
        """Нажать на самое нижнее [what]: то же слово бывает и в шапке экрана."""
        self.wait(what, timeout)
        self.tap_at(max((n for n in self.nodes() if self.same(n, what)), key=lambda n: n.y1))
        time.sleep(pause)

    def nav(self, title: str) -> None:
        """Вкладка внизу экрана."""
        self.tap_low(title)

    def fill(self, label: str, text: str) -> None:
        """Набрать [text] в поле с подписью [label] и сверить, что получилось: пока поле не готово, первые буквы теряются.

        Только латиница и цифры — других букв `input text` не умеет. Пароль на экране точками, у него сверяется длина.
        """
        def field():
            nodes = self.nodes()
            edits = [n for n in nodes if n.cls == "EditText"]
            exact = [n for n in edits if self.same(n, label)]
            title = self.seen(label, nodes)
            below = sorted((n for n in edits if title and n.y1 >= title.y1), key=lambda n: n.y1)
            return next(iter(exact or below), None)

        got = ""
        for attempt in range(4):
            self.tap_at(until(f"поле «{label}»", field, 30))
            time.sleep(1 + attempt)
            if attempt:
                # Курсор в конец и стереть всё, что набралось.
                self.sh("input keyevent 123 " + "67 " * (len(got) + 3))
                time.sleep(0.5)
            self.sh(f"input text {shlex.quote(text)}")
            time.sleep(0.8)
            got = until(f"поле «{label}»", field, 30).text
            if got == text or (got and not got.strip("•") and len(got) == len(text)):
                return
            log(f"поле «{label}»: набралось «{got}», ещё раз")
        raise RuntimeError(f"в поле «{label}» не набирается «{text}»: «{got}»")

    @property
    def size(self) -> tuple[int, int]:
        got = re.findall(r"(\d+)x(\d+)", self.sh("wm size"))[-1]
        return int(got[0]), int(got[1])

    def swipe(self, up=True, part=0.35) -> None:
        w, h = self.size
        a, b = int(h * (0.5 + part / 2)), int(h * (0.5 - part / 2))
        self.sh(f"input swipe {w // 2} {a if up else b} {w // 2} {b if up else a} 400")
        time.sleep(0.8)

    def top(self) -> None:
        """К началу списка: раздел помнит, где его оставили."""
        before = None
        for _ in range(10):
            now = self.texts()
            if now == before:
                return
            before = now
            self.swipe(up=False)

    def scroll_to(self, what, tries=14) -> Node:
        """Долистать до [what]; низ экрана занимает панель вкладок, поэтому нижняя шестая не считается."""
        _, h = self.size
        before = None
        for _ in range(tries):
            nodes = self.nodes()
            node = next((n for n in nodes if self.same(n, what) and h * 0.08 < (n.y1 + n.y2) / 2 < h * 0.84), None)
            if node:
                return node
            now = self.texts(nodes)
            if now == before:
                break
            before = now
            self.swipe()
        name = what.pattern if isinstance(what, re.Pattern) else what
        raise RuntimeError(f"не долистали до «{name}»; на экране: {' | '.join(self.texts())[:700]}")

    def back(self) -> None:
        self.sh("input keyevent 4")
        time.sleep(0.9)

    def enter(self) -> None:
        """«Готово» на клавиатуре, чтобы она не закрывала кнопку под полем. Не «Назад»: без клавиатуры он закроет саму форму."""
        self.sh("input keyevent 66")
        time.sleep(0.8)

    def front(self) -> str:
        """Чьё окно сейчас перед глазами."""
        got = re.search(r"mCurrentFocus=Window\{\S+ \S+ ([^}]+)\}", self.sh("dumpsys window | grep mCurrentFocus", check=False))
        return got.group(1) if got else ""

    def shot(self, name: str) -> None:
        self.shots += 1
        png = run("adb", "exec-out", "screencap", "-p", binary=True, check=False)
        file = self.out / f"{self.shots:02d}-{name}.jpg"
        try:
            import io

            from PIL import Image

            image = Image.open(io.BytesIO(png)).convert("RGB")
            image.thumbnail((720, 1600))
            image.save(file, quality=82)
        except Exception as e:  # noqa: BLE001 — снимок только для глаз, проверку он не останавливает
            log(f"снимок {name}: {e}")

    # — приложение —

    def start(self) -> None:
        self.sh(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {APP}/{APP}.android.MainActivity")

    def stop(self) -> None:
        self.sh(f"am force-stop {APP}")
        time.sleep(1)

    def version(self) -> int:
        got = re.search(r"versionCode=(\d+)", self.sh(f"dumpsys package {APP}"))
        return int(got.group(1)) if got else 0

    def install(self, apk: Path) -> None:
        run("adb", "install", "-r", "-g", str(apk), timeout=300)

    def clock(self, moment: datetime) -> None:
        # У Android 10 команды `cmd alarm` ещё нет.
        zone = "cmd alarm set-timezone Asia/Yekaterinburg" if self.api >= 30 else "service call alarm 3 s16 Asia/Yekaterinburg"
        self.sh(f"settings put global auto_time 0; settings put global auto_time_zone 0; {zone}", check=False)
        self.sh(f"cmd alarm set-time {int(moment.timestamp() * 1000)}", check=False)
        got = datetime.fromtimestamp(int(self.sh("date +%s").strip()), CLUB)
        if abs((got - moment).total_seconds()) > 120:
            self.sh(f"TZ=UTC date -u {moment.astimezone(timezone.utc).strftime('%m%d%H%M%Y.%S')}")
            got = datetime.fromtimestamp(int(self.sh("date +%s").strip()), CLUB)
        if abs((got - moment).total_seconds()) > 120:
            raise RuntimeError(f"часы телефона не переводятся: {got}")

    def seed(self, database: bytes, folder: Path) -> None:
        """Положить в телефон готовую базу [database]. Пишется в файл, который создало приложение: владелец и права остаются его."""
        file = folder / "seed.db"
        file.write_bytes(database)
        self.stop()
        run("adb", "push", str(file), "/data/local/tmp/seed.db")
        base = f"{DATA}/databases/personalka.db"
        self.sh(f"[ -f {base} ] && cat /data/local/tmp/seed.db > {base} && rm -f {base}-wal {base}-shm {base}-journal")

    def database(self, name: str) -> "Base":
        """База телефона целиком; приложение перед этим закрывается, чтобы файл не менялся под руками."""
        self.stop()
        folder = self.out.parent / f"db-{name}"
        shutil.rmtree(folder, ignore_errors=True)
        folder.mkdir(parents=True)
        for file in self.sh(f"ls {DATA}/databases").split():
            if file.startswith("personalka.db") and not file.endswith(".lck"):
                run("adb", "pull", f"{DATA}/databases/{file}", str(folder / file))
        return Base(folder / "personalka.db")

    def crashes(self) -> str:
        """Падения приложения: системный журнал и собственный файл `last-crash.txt`."""
        system = self.sh("logcat -b crash -d", check=False)
        own = self.sh(f"cat {DATA}/files/last-crash.txt 2>/dev/null", check=False)
        found = [system[system.index(APP) - 200 if system.index(APP) > 200 else 0:][:1500]] if APP in system else []
        return "\n".join(found + ([own[:1500]] if own.strip() else []))


class Base:
    """Снимок базы: строки таблиц, очередь правок и версия."""

    def __init__(self, path: Path):
        link = sqlite3.connect(path)
        link.row_factory = sqlite3.Row
        self.version = link.execute("PRAGMA user_version").fetchone()[0]
        names = [r[0] for r in link.execute("SELECT name FROM sqlite_master WHERE type = 'table'")]
        skip = re.compile(r"^(sqlite_|android_|room_|sync_outbox$)")
        self.tables = {t: {r["id"]: dict(r) for r in link.execute(f"SELECT * FROM `{t}`")} for t in names if not skip.match(t)}
        self.queue = {(r["entity"], r["rowId"]): r["updatedAt"] for r in link.execute("SELECT * FROM sync_outbox")}
        self.intact = link.execute("PRAGMA integrity_check").fetchone()[0]
        link.close()

    @property
    def count(self) -> int:
        return sum(len(rows) for rows in self.tables.values())

    def changes(self, after: "Base") -> list[str]:
        """Чем [after] отличается: пропавшие и новые строки, другие значения в столбцах, которые были."""
        found = []
        for table, rows in self.tables.items():
            other = after.tables.get(table)
            if other is None:
                found.append(f"нет таблицы {table}")
                continue
            found += [f"{table}: пропала {i}" for i in rows.keys() - other.keys()]
            found += [f"{table}: появилась {i}" for i in other.keys() - rows.keys()]
            for i in rows.keys() & other.keys():
                found += [f"{table}.{c}: {rows[i][c]!r} → {other[i].get(c)!r}" for c in rows[i] if other[i].get(c) != rows[i][c]]
        return found

    def against(self, server: dict[tuple[str, str], dict]) -> list[str]:
        """Чем база телефона отличается от сервера. Сетка ставок — данные клуба, тренер её не отправляет."""
        found = []
        mine = {(t, i): row for t, rows in self.tables.items() if t != "club_rate_grid" for i, row in rows.items() if row.get("scope") != "CLUB"}
        found += [f"нет на сервере: {t} {i}" for t, i in mine.keys() - server.keys()]
        found += [f"нет в телефоне: {t} {i}" for t, i in server.keys() - mine.keys() if server[(t, i)]]
        for key in mine.keys() & server.keys():
            for column, value in mine[key].items():
                if column in server[key] and server[key][column] != value:
                    found.append(f"{key[0]}.{column}: в телефоне {value!r}, на сервере {server[key][column]!r}")
        return found


# ─── Сценарии ────────────────────────────────────────────────────────────────────────────────────────────────────────

class Scenarios:
    def __init__(self, args, results: Results):
        self.args = args
        self.r = results
        self.out = Path(args.out).resolve()
        self.out.mkdir(parents=True, exist_ok=True)
        self.work = self.out.parent / "work"
        shutil.rmtree(self.work, ignore_errors=True)
        self.work.mkdir()
        self.api = int(args.api)
        self.phone = Phone(self.out, results, self.api)
        self.stand = Stand(self.work, Path(args.server))
        self.old = Path(args.old)
        self.new = Path(args.new)
        self.low = Path(args.low)

    # — подготовка —

    @staticmethod
    def newest(folder: str) -> Path:
        """Самая новая версия инструментов Android на этом компьютере."""
        def number(p: Path) -> list[int]:
            return [int(x) for x in re.findall(r"\d+", p.name)]

        return max((p for p in Path(os.environ["ANDROID_HOME"], folder).iterdir() if number(p)), key=number)

    @classmethod
    def build(cls, apk: Path) -> int:
        got = re.search(r"versionCode='(\d+)'", run(str(cls.newest("build-tools") / "aapt2"), "dump", "badging", str(apk)))
        return int(got.group(1))

    def desk_app(self) -> Path:
        """Собрать «рабочий стол» с виджетами: один файл Java, без Gradle."""
        source = Path(__file__).resolve().parent / "widgets-android"
        tools, android = self.newest("build-tools"), self.newest("platforms") / "android.jar"
        folder = self.work / "desk"
        shutil.rmtree(folder, ignore_errors=True)
        (folder / "classes").mkdir(parents=True)
        apk = folder / "desk.apk"
        run(str(tools / "aapt2"), "link", "-I", str(android), "--manifest", str(source / "AndroidManifest.xml"), "--min-sdk-version", "29", "--target-sdk-version", "36", "-o", str(folder / "base.apk"))
        run("javac", "-nowarn", "--release", "17", "-classpath", str(android), "-d", str(folder / "classes"), str(source / "Desk.java"))
        run(str(tools / "d8"), "--lib", str(android), "--min-api", "29", "--output", str(folder), *(str(p) for p in (folder / "classes").rglob("*.class")))
        with zipfile.ZipFile(folder / "base.apk", "a") as pack:
            pack.write(folder / "classes.dex", "classes.dex")
        run(str(tools / "zipalign"), "-f", "4", str(folder / "base.apk"), str(apk))
        key = folder / "desk.keystore"
        run("keytool", "-genkeypair", "-keystore", str(key), "-storepass", "personalka", "-alias", "desk", "-keyalg", "RSA", "-validity", "30", "-dname", "CN=desk")
        run(str(tools / "apksigner"), "sign", "--ks", str(key), "--ks-pass", "pass:personalka", str(apk))
        return apk

    def offer(self, apk: Path) -> None:
        """Что лежит в «Последней сборке»."""
        Front.apk = apk.read_bytes()
        Front.build = self.build(apk)

    def trust(self, ca: Path, name: str) -> None:
        """Сертификат проверки — к системным. С Android 14 они лежат в модуле conscrypt, и у каждого процесса он свой."""
        p = self.phone
        run("adb", "push", str(ca), f"/data/local/tmp/{name}.0")
        certs = "/system/etc/security/cacerts"
        module = "/apex/com.android.conscrypt/cacerts"
        script = f"""
set -e
source={certs}
[ -d {module} ] && source={module}
rm -rf /data/local/tmp/certs && mkdir -p /data/local/tmp/certs
cp $source/* /data/local/tmp/certs/
mount -t tmpfs tmpfs {certs}
cp /data/local/tmp/certs/* {certs}/
cp /data/local/tmp/{name}.0 {certs}/
chown root:root {certs}/*
chmod 644 {certs}/*
chcon u:object_r:system_file:s0 {certs}/*
if [ -d {module} ] && [ {self.api} -ge 34 ]; then
  for z in $(pidof zygote64) $(pidof zygote); do
    nsenter --mount=/proc/$z/ns/mnt -- /system/bin/mount --bind {certs} {module}
  done
fi
echo ready
"""
        file = self.work / "trust.sh"
        file.write_text(script)
        run("adb", "push", str(file), "/data/local/tmp/trust.sh")
        if "ready" not in p.sh("sh /data/local/tmp/trust.sh"):
            raise RuntimeError("сертификат проверки не поставился")

    def prepare(self) -> None:
        ca, name = self.stand.certificates()
        self.stand.listen()
        health = self.stand.server()
        log("сервер: " + " / ".join(health.split("\n")))
        self.stand.redirect()
        self.stand.account()
        self.awake()
        self.phone.clock(NOW)
        self.trust(ca, name)
        self.addresses()
        self.phone.sh("logcat -G 16M; logcat -b all -c", check=False)
        self.r.note("Версии", f"прежняя 0.1.{self.build(self.old)}, проверяется 0.1.{self.build(self.new)}, Android API {self.api}")

    def awake(self) -> None:
        """Права на телефоне, экран горит, анимаций и лишних проверок нет."""
        p = self.phone
        # Сразу после загрузки телефон ещё рвёт соединение, поэтому несколько попыток.
        until("права на телефоне", lambda: run("adb", "root", check=False) and p.sh("id -u", check=False).strip() == "0", 120, 3)
        p.sh(
            "settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put global animator_duration_scale 0; "
            "settings put secure show_ime_with_hard_keyboard 0; settings put global package_verifier_enable 0; settings put global verifier_verify_adb_installs 0; "
            "settings put system screen_off_timeout 1800000; svc power stayon true; wm dismiss-keyguard; setprop log.tag.Personalka DEBUG",
            check=False,
        )

    def addresses(self) -> None:
        """Все три адреса в телефоне ведут на этот компьютер. Одного файла hosts машины мало: 28.12.2026 на одной из них запросы к
        серверу сюда приходили, а к `api.github.com` — ни разу, и обновления телефон не видел. Поэтому свой файл есть и в телефоне."""
        p = self.phone

        def astray() -> list[str]:
            replies = {h: " ".join(p.sh(f"ping -c 1 -W 2 {h} 2>&1", check=False).split()) for h in HOSTS}
            return [f"{h} → {text[:90] or 'нет ответа'}" for h, text in replies.items() if "10.0.2.2" not in text]

        if before := astray():
            log("без своего файла hosts телефон не нашёл сюда дорогу: " + "; ".join(before))
        hosts = self.work / "hosts"
        hosts.write_text("127.0.0.1 localhost\n::1 ip6-localhost\n" + "".join(f"10.0.2.2 {h}\n" for h in HOSTS))
        run("adb", "push", str(hosts), "/data/local/tmp/hosts")
        said = p.sh(
            "chcon u:object_r:system_file:s0 /data/local/tmp/hosts; chmod 644 /data/local/tmp/hosts; "
            "nsenter --mount=/proc/1/ns/mnt -- /system/bin/mount --bind /data/local/tmp/hosts /system/etc/hosts 2>&1; "
            "grep -c 10.0.2.2 /system/etc/hosts",
            check=False,
        )
        log(f"свой файл hosts в телефоне, строк с адресами: {' '.join(said.split())}")
        if lost := astray():
            raise RuntimeError("адреса в телефоне ведут не сюда: " + "; ".join(lost))

    def fresh(self, apk: Path) -> None:
        """Чистая установка."""
        run("adb", "uninstall", APP, check=False)
        self.phone.install(apk)

    # — общие шаги —

    def sign_in(self) -> None:
        p = self.phone
        p.fill("Почта", MAIL)
        p.fill("Пароль", PASSWORD)
        p.enter()
        p.shot("vhod")
        p.tap_low("Войти")

    def live(self, query: str) -> str:
        """Ответ базы телефона, пока приложение открыто; пусто — в телефоне нет `sqlite3`."""
        return self.phone.sh(f"sqlite3 {DATA}/databases/personalka.db {shlex.quote(query)} 2>/dev/null", check=False).strip()

    def sent(self, timeout=150) -> None:
        """Подождать конца обмена: очередь правок пуста, в телефоне есть всё, что на сервере, и числа больше не меняются.

        Записей в телефоне бывает больше: данные клуба тренер не отправляет.
        """
        def counts(lines: list[str]) -> dict[str, int]:
            return {table: int(n) for table, n in (line.split("|") for line in lines)}

        last = None

        def done():
            nonlocal last
            server = counts(self.stand.sql("SELECT entity, count(*) FROM sync_row WHERE owner <> '' AND data::text <> '{}' GROUP BY entity"))
            if not server:
                return False
            phone = counts(self.live(" UNION ALL ".join(f"SELECT '{t}', count(*) FROM `{t}`" for t in sorted(server))).splitlines())
            queue = self.live("SELECT count(*) FROM sync_outbox")
            now = (server, phone, queue)
            same, last = now == last, now
            return same and queue in ("", "0") and (not phone or all(phone[t] >= n for t, n in server.items()))

        try:
            until("всё ушло на сервер и пришло с него", done, timeout, 3)
        except RuntimeError as e:
            raise RuntimeError(f"{e}; сервер, телефон, очередь: {last}") from None

    def money(self) -> list[str]:
        """Суммы на экране «Зарплата»."""
        self.phone.nav("Зарплата")
        time.sleep(2)
        return sorted({t for t in self.phone.texts() if "₽" in t})

    def system_install(self, want: int | None = None) -> None:
        """Окно Android «Обновить приложение?» и ожидание, пока версия сменится на [want], обычно — на проверяемую."""
        p = self.phone
        want = want or self.build(self.new)
        p.wait(re.compile(r"^(Update|Install|Обновить|Установить)$"), 60)
        p.shot("okno-android")
        p.tap(re.compile(r"^(Update|Install|Обновить)$"))
        until("новая версия установлена", lambda: p.version() == want, 180, 2)

    def open_updated(self, ours: bool) -> None:
        """Что остаётся на экране сразу после установки и открывает ли приложение кнопка «Открыть».

        [ours] — установщик открыла проверяемая версия, и «Открыть» обязана работать; у прежней версии это уже не исправить.
        """
        p = self.phone
        offered = None
        for _ in range(6):
            if offered := p.seen(re.compile(r"^(Open|Открыть)$")):
                break
            time.sleep(1)
        p.shot("srazu-posle-ustanovki")
        if offered:
            p.tap_at(offered)
            time.sleep(5)
        front = p.front()
        opened = bool(offered) and front.startswith(APP)
        detail = f"на экране {front}" if offered else f"кнопки нет, на экране {front}"
        if ours:
            self.r.check("«Открыть» после установки открывает приложение", opened, detail)
        else:
            self.r.note("«Открыть» после установки из прежней версии", "открывает приложение" if opened else detail)
        if not opened:
            p.start()
            time.sleep(4)

    # — A —

    def upgrade(self) -> None:
        """A: данные, вход, правка без связи, обновление из приложения."""
        p, r = self.phone, self.r
        self.offer(self.old)
        self.fresh(self.old)
        p.start()
        p.wait("Начать на телефоне", 90)
        p.seed(gzip.decompress(Path(self.args.seed).read_bytes()), self.work)
        p.start()
        p.wait("Календарь", 60)
        p.shot("prezhnyaya-glavnaya")
        p.nav("Ещё")
        p.tap_at(p.scroll_to("Аккаунт"))
        p.tap("Не выполнен вход")
        self.sign_in()
        # Почта видна и в самой форме, поэтому ждём то, что бывает только после входа.
        p.wait(re.compile("^(Выйти|Устройства)$"), 60)
        self.sent()
        p.shot("prezhnyaya-akkaunt")
        r.check("Прежняя версия: вход и копия на сервере", True, f"на сервере {len(self.stand.rows())} записей")

        # Правка без связи: она должна пережить обновление и уйти потом.
        Front.online = False
        p.back()
        p.nav("Клиенты")
        p.tap("Новый клиент")
        p.fill("Фамилия", "Bezsvyazi")
        p.fill("Имя", "Boris")
        p.tap("Сохранить")
        p.wait(re.compile("Bezsvyazi Boris"), 30)
        p.shot("prezhnyaya-bez-svyazi")
        sums = self.money()
        p.shot("prezhnyaya-zarplata")
        before = p.database("before")
        waiting = [k for k in before.queue if k[0] == "client"]
        r.check("Правка без связи ждёт отправки", len(waiting) == 1, f"в очереди {len(before.queue)}")

        # Обновление предлагает само приложение. Разрешение на установку у этих людей уже выдано — они так обновлялись.
        self.offer(self.new)
        p.sh(f"appops set {APP} REQUEST_INSTALL_PACKAGES allow")
        p.start()
        p.wait(re.compile("Есть новая версия"), 60)
        p.shot("predlozhenie")
        p.tap("Скачать")
        p.wait(re.compile("Файл проверен"), 120)
        p.shot("skachano")
        p.tap("Установить")
        self.system_install()
        r.check("Обновилось кнопкой из прежней версии", True, f"0.1.{p.version()}")
        self.open_updated(ours=False)

        p.wait("Что нового", 90)
        p.shot("chto-novogo")
        r.check("«Что нового» после обновления", True, " · ".join(t for t in p.texts() if len(t) < 40)[:300])
        p.tap("Понятно")
        r.check("«Что нового» закрывается", p.gone("Что нового"))
        p.shot("novaya-glavnaya")
        after_sums = self.money()
        p.shot("novaya-zarplata")
        r.check("Суммы «Зарплаты» прежние", set(sums) <= set(after_sums), f"было {sums}, стало {after_sums}")

        after = p.database("after")
        r.check("База перешла на новую версию и цела", after.version == SCHEMA and after.intact == "ok", f"{before.version} → {after.version}, {after.intact}")
        lost = before.changes(after)
        r.check("Все записи на месте", not lost, f"сверено {before.count}" if not lost else f"{len(lost)}: " + "; ".join(lost[:12]))
        r.check("Очередь правок та же", before.queue == after.queue, f"{len(before.queue)} → {len(after.queue)}")
        copies = p.sh(f"ls {DATA}/files/update-backups 2>/dev/null", check=False).split()
        r.check("Копия перед обновлением сделана", bool(copies), ", ".join(copies))

        Front.online = True
        p.start()
        p.wait("Календарь", 60)
        time.sleep(5)
        r.check("Второй раз «Что нового» не показывается", not p.seen("Что нового"))
        r.check("Повторно обновиться не предлагает", not p.seen(re.compile("Есть новая версия")))
        self.sent()
        server = self.stand.rows()
        r.check("Правка без связи ушла на сервер", any(e == "client" and d.get("lastName") == "Bezsvyazi" for (e, _), d in server.items()))
        differ = p.database("synced").against(server)
        r.check("Телефон и сервер одинаковы", not differ, f"{len(server)} записей" if not differ else f"{len(differ)}: " + "; ".join(differ[:12]))
        self.crashed("после обновления")

    SECTIONS = (
        "Группы", "Соревнования", "Свободные слоты", "Сверки", "Отчёты", "Отпуск", "Оплата", "Места и виды тренировок", "Расписание", "Отмены",
        "Дневник", "Уведомления", "Профиль", "Оформление", "Аккаунт", "Резервная копия и выгрузки", "О приложении",
    )

    def walk(self) -> None:
        """Все разделы новой версии открываются: в обычной сборке лишний код убран, и пропажа видна только при запуске."""
        p, r = self.phone, self.r
        p.start()
        for tab in ("Главная", "Календарь", "Клиенты", "Зарплата"):
            p.nav(tab)
            time.sleep(1)
            p.shot(f"razdel-{tab}")
        missed = []
        p.nav("Ещё")
        p.shot("razdel-Ещё")
        for title in self.SECTIONS:
            try:
                p.nav("Ещё")
                p.tap_at(p.scroll_to(title))
                time.sleep(1.5)
                if not p.sh(f"pidof {APP}", check=False).strip():
                    missed.append(f"{title}: приложение закрылось")
                    p.start()
                    continue
                p.shot(f"razdel-{title}")
                if p.seen("Поиск по настройкам"):
                    missed.append(f"{title}: не открылся")
                    continue
                if title == "О приложении":
                    p.tap("Что нового")
                    p.wait("Понятно", 20)
                    p.shot("chto-novogo-snova")
                    p.tap("Понятно")
                p.back()
            except RuntimeError as e:
                missed.append(f"{title}: {str(e)[:200]}")
                p.stop()
                p.start()
                p.wait("Календарь", 60)
        r.check("Открываются все разделы", not missed, "; ".join(missed) or f"{len(self.SECTIONS) + 4}")
        self.crashed("при обходе разделов")

    def files(self) -> None:
        """Отчёт 1С, Excel и календарь: файлы читает и собирает код приложения, без проверки делом его пропажу не заметить."""
        p, r = self.phone, self.r
        cache = f"{DATA}/cache"
        p.stop()
        run("adb", "push", str(self.args.report), "/data/local/tmp/report.pdf")
        p.sh(
            f"cat /data/local/tmp/report.pdf > {cache}/report.pdf && chown $(stat -c %u:%g {DATA}/files) {cache}/report.pdf",
        )
        p.sh(f"am start -W -a android.intent.action.VIEW -t application/pdf -d file://{cache}/report.pdf -n {APP}/{APP}.android.MainActivity")
        p.wait(re.compile("В отчёте — Тренеров"), 60)
        p.shot("otchet-1s")
        r.check("Отчёт 1С читается", True, next(t for t in p.texts() if "Тренеров" in t))
        p.stop()
        p.start()
        p.nav("Ещё")
        p.tap_at(p.scroll_to("Резервная копия и выгрузки"))
        p.tap_at(p.scroll_to("Выгрузки"))
        made = []
        for button, mask in (("Выгрузить в календарь (.ics)", "*.ics"), ("Выгрузить в Excel", "*.xlsx")):
            p.tap(button)
            name = until(f"файл {mask}", lambda: p.sh(f"ls {cache}/shared/{mask} 2>/dev/null", check=False).strip(), 60)
            time.sleep(2)
            p.shot("vygruzka-" + mask.strip("*."))
            made.append(self.work / Path(name).name)
            run("adb", "pull", name, str(made[-1]))
            p.back()
            p.wait(button, 20)
        events = made[0].read_text(encoding="utf-8").count("BEGIN:VEVENT")
        with zipfile.ZipFile(made[1]) as book:
            sheets = [n for n in book.namelist() if n.startswith("xl/worksheets/")]
            whole = book.testzip() is None
        r.check("Календарь и Excel выгружаются", events > 0 and whole and len(sheets) > 1, f"событий {events}, листов {len(sheets)}")
        self.crashed("файлы")

    def due(self) -> None:
        """Срок «Сдать до» в новой версии: прежняя такого поля не знает, она встретит его в сценарии B."""
        p, r = self.phone, self.r
        p.start()
        p.nav("Ещё")
        p.top()
        p.tap_at(p.scroll_to("Соревнования"))
        p.tap("Кубок города")
        p.tap("Изменить")
        p.tap_at(p.scroll_to("Без срока"))
        p.tap("Готово")
        p.wait("Сдать до")
        p.shot("sorevnovanie-srok")
        p.tap("Сохранить")
        p.wait(re.compile("^Сдать до "), 30)
        p.shot("sorevnovanie")
        self.sent()
        got = [d.get("dueDate") for (e, _), d in self.stand.rows().items() if e == "competition"]
        r.check("Срок соревнования дошёл до сервера", any(got), str(got))
        p.stop()

    def crashed(self, where: str) -> None:
        text = self.phone.crashes()
        self.r.check(f"Падений нет ({where})", not text, text)

    # — C —

    def new_year(self) -> None:
        """C: 2 января на «Главной» итог декабря, картинкой можно поделиться, потом он остаётся в «Зарплате»."""
        p, r = self.phone, self.r
        p.stop()
        p.clock(NEW_YEAR)
        p.start()
        p.wait("Календарь", 60)
        p.nav("Главная")
        time.sleep(3)
        # Группа 30 декабря ещё не отмечена: итог ждёт, пока месяц отметят целиком, и потом появляется сам.
        r.check("Пока есть неотмеченная группа, итога нет", not p.seen("Итог декабря"))
        p.tap_at(p.scroll_to("Группа без отметки"))
        p.tap("Отметить, кто пришёл")
        p.tap("Все пришли")
        time.sleep(1)
        p.shot("itog-gruppa-otmechena")
        # Панель вкладок видна и под карточкой, поэтому закрыта ли она — по самой карточке.
        for _ in range(3):
            if not p.seen(re.compile("^Состав")):
                break
            p.back()
            time.sleep(1)
        p.top()
        row = p.scroll_to("Итог декабря")
        p.shot("itog-na-glavnoi")
        p.tap_at(row)
        p.wait("Поделиться", 30)
        p.shot("itog-kartochka")
        words = " | ".join(p.texts())
        r.check("Карточка месяца открывается и без сумм", "₽" not in words, words[:300])
        p.tap("Поделиться")
        time.sleep(4)
        p.shot("itog-podelitsya")
        focus = p.sh("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp'", check=False)
        r.check("«Поделиться» открывает окно Android", APP not in focus.split("mFocusedApp")[0], focus.strip()[:200])
        p.back()
        time.sleep(1)
        if p.seen("Закрыть"):
            p.tap("Закрыть")
        else:
            p.back()
        # С чистого запуска: «Главная» открывается с начала, и видно, что итог не вернулся.
        p.stop()
        p.start()
        p.wait("Календарь", 60)
        p.nav("Главная")
        time.sleep(3)
        p.shot("itog-ushel")
        left = p.seen("Итог декабря")
        for _ in range(3):
            p.swipe()
            left = left or p.seen("Итог декабря")
        r.check("Открытый итог с «Главной» уходит", not left)
        p.nav("Зарплата")
        p.tap("Месяц")
        # Итог есть только у закончившегося месяца: если открыт январь, листаем назад.
        if not p.seen(re.compile("^Декабрь")):
            p.tap("Прошлый месяц")
        p.shot("zarplata-dekabr")
        p.tap_at(p.scroll_to("Итог месяца"))
        p.wait("Поделиться", 30)
        r.check("Итог открывается снова из «Зарплаты»", True, " | ".join(p.texts())[:200])
        p.shot("itog-snova")
        self.crashed("итог месяца")
        p.stop()
        p.clock(NOW)

    # — B —

    def mixed(self) -> None:
        """B: второй телефон с прежней версией на том же аккаунте, потом он тоже обновляется."""
        p, r = self.phone, self.r
        p.clock(NOW)
        self.offer(self.old)
        self.fresh(self.old)
        p.start()
        p.tap("Войти", 90)
        self.sign_in()
        p.wait("Календарь", 120)
        self.sent()
        p.shot("vtoroi-telefon")
        loaded = p.database("second-old")
        differ = loaded.against(self.stand.rows())
        r.check("Прежняя версия берёт данные с нового сервера", not differ, f"{loaded.count} записей" if not differ else f"{len(differ)}: " + "; ".join(differ[:12]))
        p.start()
        p.nav("Клиенты")
        p.tap("Новый клиент")
        p.fill("Фамилия", "Staryi")
        p.fill("Имя", "Semen")
        p.tap("Сохранить")
        p.wait(re.compile("Staryi Semen"), 30)
        self.sent()
        r.check("Правка прежней версии доходит до нового сервера", any(d.get("lastName") == "Staryi" for d in self.stand.rows().values()))
        before = p.database("second-before")
        self.offer(self.new)
        p.install(self.new)
        p.start()
        p.wait("Что нового", 90)
        p.tap("Понятно")
        # Прежняя версия «Сдать до» пропустила; после обновления телефон один раз получает всё с начала.
        if self.live("SELECT 1"):
            until("срок соревнования пришёл", lambda: self.live("SELECT count(*) FROM competition WHERE dueDate IS NOT NULL").strip("0"), 90, 3)
        else:
            time.sleep(30)
        self.sent()
        after = p.database("second-after")
        lost = before.changes(after)
        r.check("Второй телефон обновился без потерь", not lost and after.version == SCHEMA, f"сверено {before.count}" if not lost else f"{len(lost)}: " + "; ".join(lost[:12]))
        due = [row["dueDate"] for row in after.tables["competition"].values()]
        differ = after.against(self.stand.rows())
        r.check("Второй телефон получил срок соревнования с первого", any(due) and not differ, "; ".join([str(due)] + differ[:12]))
        self.crashed("второй телефон")

    # — D —

    def newcomer(self) -> None:
        """D: новый человек. Приложение поставлено только что, а уже есть сборка новее — с выдачей разрешения Android."""
        p, r = self.phone, self.r
        p.clock(NOW)
        self.offer(self.new)
        run("adb", "uninstall", APP, check=False)
        run("adb", "install", "-g", str(self.low), timeout=300)
        p.start()
        p.wait(re.compile("Есть новая версия"), 90)
        p.shot("novichok-predlozhenie")
        p.tap("Скачать")
        p.wait("В настройки", 120)
        p.shot("novichok-razreshenie")
        p.tap("В настройки")
        p.wait(re.compile("Allow from this source|Разрешить"), 40)
        p.shot("novichok-nastroiki-android")
        pid = p.sh(f"pidof {APP}", check=False).strip()
        p.tap(re.compile("Allow from this source|Разрешить"))
        time.sleep(2)
        r.note("Приложение после выдачи разрешения", "осталось открытым" if p.sh(f"pidof {APP}", check=False).strip() == pid else "Android его перезапустил")
        p.shot("novichok-razresheno")
        p.back()
        time.sleep(3)
        p.shot("novichok-vernulsya")
        # Android мог закрыть приложение вместе с выдачей разрешения: тогда обновление предлагается снова.
        steps = 0
        while not p.seen(re.compile(r"^(Update|Install)$")) and steps < 6:
            steps += 1
            for step in ("Установить", "Скачать"):
                if p.seen(step):
                    p.tap(step)
                    time.sleep(4)
                    break
            else:
                time.sleep(3)
        r.note("Лишних нажатий после разрешения", str(steps))
        self.system_install()
        r.check("Новый человек обновился из приложения", True, f"0.1.{p.version()}")
        self.open_updated(ours=True)
        p.tap("Начать на телефоне", 90)
        p.fill("Фамилия", "Novikov")
        p.fill("Имя", "Nikita")
        p.shot("novichok-imya")
        p.tap("Далее")
        p.wait("Места и виды", 30)
        p.tap_at(p.scroll_to("ББ"))
        p.tap_at(p.scroll_to("ПТ"))
        time.sleep(1)
        p.shot("novichok-mesta")
        p.tap("Готово")
        p.wait("Календарь", 60)
        time.sleep(3)
        p.shot("novichok-znakomstvo")
        r.check("Новому человеку «Что нового» не показывается", not p.seen("Что нового"))
        self.crashed("новый человек")

    # — E —

    def desk(self, page: int, fold=False, loose=False) -> None:
        """Показать «рабочий стол»: 1 — обычные виджеты, 2 — яркие, 3 — картинки из списка виджетов."""
        want = {"page": page, "fold": fold, "loose": loose}
        self.phone.sh(f"am start -W -n {DESK}/.Desk --ei page {page} --ez fold {str(fold).lower()} --ez loose {str(loose).lower()}")
        # Запись стола остаётся на диске с прошлого раза, а сам он ещё выезжает: нажатие в эту секунду пропало бы.
        until(f"стол, страница {page}", lambda: self.phone.front().startswith(DESK + "/") and (s := self.seen_on_desk()) and all(s[k] == v for k, v in want.items()), 30, 0.5)
        time.sleep(1)

    def seen_on_desk(self) -> dict:
        text = self.phone.sh(f"cat /data/data/{DESK}/files/state.json 2>/dev/null", check=False)
        return json.loads(text) if text.strip() else {}

    def redrawn(self) -> bool:
        """На столе новые виджеты: у каждого рисунок во весь размер, ни один не «не удалось загрузить»."""
        cells = self.seen_on_desk()["cells"]
        return bool(cells) and all(c["picture"] and not c["broken"] for c in cells)

    def places(self) -> dict[str, list[tuple[float, ...]]]:
        """Где на рисунке стоят надписи, в тысячных долях: левый край, середина и правый край, середина по высоте."""
        found = {}
        for c in self.seen_on_desk()["cells"]:
            left, top, right, bottom = c["inner"]
            across, down = 1000 / (right - left), 1000 / (bottom - top)
            found[c["name"]] = [((x1 - left) * across, ((x1 + x2) / 2 - left) * across, (x2 - left) * across, ((y1 + y2) / 2 - top) * down) for x1, y1, x2, y2 in c["places"]]
        return found

    def widgets(self) -> None:
        """E: виджеты прежней версии стоят на экране, приложение обновляется — новые приходят сами, открывать его не нужно."""
        p, r = self.phone, self.r
        p.stop()
        p.clock(NOW.replace(hour=14, minute=0))
        p.sh("cmd uimode night no", check=False)
        # Обновление здесь ставит проверка: окно «Есть новая версия» не нужно.
        self.offer(self.old)
        self.fresh(self.old)
        p.start()
        p.wait("Начать на телефоне", 90)
        p.seed(gzip.decompress(Path(self.args.seed).read_bytes()), self.work)
        p.start()
        p.wait("Календарь", 60)
        time.sleep(4)
        run("adb", "uninstall", DESK, check=False)
        run("adb", "install", "-r", str(self.desk_app()), timeout=300)
        p.sh(f"appwidget grantbind --package {DESK} --user 0")
        # На Android 10 прежние яркие роняют рабочий стол: угол заливки у них 290°, а там можно только кратный 45°.
        # Поэтому там до обновления стоят одни обычные, яркие ставятся уже новые.
        pages = (1, 2) if self.api >= 30 else (1,)
        count = placed = 0
        for page in pages:
            self.desk(page)
            time.sleep(6)
            cells = self.seen_on_desk()["cells"]
            placed += len(cells)
            count += sum(1 for c in cells if c["texts"] and not c["broken"])
            p.shot(f"vidzhety-prezhnie-{page}")
        r.check("Прежние виджеты стоят на экране", 0 < placed == count, f"{count} из {placed}")

        # Приложение закрыто: обновлять виджеты после установки должен сам Android.
        self.desk(1)
        p.sh(f"am kill {APP}", check=False)
        p.install(self.new)
        began = time.time()
        until("обычные виджеты сменились", self.redrawn, 120, 1)
        took = time.time() - began
        r.check("Виджеты сменились сами, приложение не открывали", True, f"через {took:.0f} с после установки")
        time.sleep(3)
        p.shot("vidzhety-novye-1")
        plain = self.seen_on_desk()["cells"]
        self.desk(2)
        until("яркие виджеты сменились", self.redrawn, 60, 1)
        time.sleep(2)
        p.shot("vidzhety-novye-2")
        cells = {c["name"]: c for c in plain + self.seen_on_desk()["cells"]}
        lines = [f"{name}: {c['picture']}, {' · '.join(c['texts'])}" for name, c in cells.items()]
        r.check("Все новые виджеты нарисованы", len(cells) == WIDGETS and all(len(c["texts"]) > 1 for c in cells.values()), "\n".join(lines))

        self.desk(3)
        time.sleep(3)
        p.shot("vidzhety-spisok")
        kinds = self.seen_on_desk()["kinds"]
        r.check("В списке виджетов у каждого картинка", len(kinds) == WIDGETS and all(k["picture"] for k in kinds), "; ".join(f"{k['label']} {k['picture']}" for k in kinds))

        # Ночь: на Android 12 и новее в виджете сразу обе картинки, раньше её рисует приложение.
        self.desk(1)
        day = {c["name"]: c["light"] for c in self.seen_on_desk()["cells"]}
        p.sh("cmd uimode night yes")
        try:
            until("ночь на столе", lambda: self.seen_on_desk()["night"] and self.redrawn(), 40, 1)
            time.sleep(6)
            p.shot("vidzhety-noch-1")
            night = {c["name"]: c["light"] for c in self.seen_on_desk()["cells"]}
            r.check("Ночью обычные виджеты тёмные", all(night[name] < light / 2 for name, light in day.items()), "; ".join(f"{name} {light} → {night[name]}" for name, light in day.items()))
            self.desk(2)
            time.sleep(3)
            p.shot("vidzhety-noch-2")
        finally:
            p.sh("cmd uimode night no")
        time.sleep(3)

        # Экран назвал размер неточно, место на 16 dp меньше: рисунок сжимается, и надписи должны ехать вместе с ним.
        for page in (1, 2):
            self.desk(page)
            time.sleep(3)
            true = self.places()
            self.desk(page, loose=True)
            time.sleep(3)
            p.shot(f"vidzhety-netochno-{page}")
            moved = {name: max((max(min(abs(a - b) for a, b in zip(was[:3], now[:3])), abs(was[3] - now[3])) for was, now in zip(true[name], rows)), default=1000) for name, rows in self.places().items()}
            r.check(f"Размер назван неточно, {'обычные' if page == 1 else 'яркие'}: надписи на месте", max(moved.values()) < 12, "; ".join(f"{name}: сдвиг до {x:.0f} ‰" for name, x in moved.items()))
        self.desk(1)

        if self.api >= 31:
            # Складной телефон называет четыре размера сразу — картинок вчетверо больше, а предел у системы тот же.
            for page in (1, 2):
                self.desk(page, fold=True)
                time.sleep(6)
                p.shot(f"vidzhety-skladnoi-{page}")
                state = self.seen_on_desk()["cells"]
                r.check(f"Складной телефон, {'обычные' if page == 1 else 'яркие'}", self.redrawn(), "; ".join(f"{c['name']} {c['picture']}" for c in state))

        # Начало тренировки: отсчёт дошёл до нуля — виджет сам показывает идущую.
        self.desk(1)
        p.clock(NOW.replace(hour=15, minute=9, second=5))
        until("отсчёт до начала", lambda: "до начала" in " ".join(self.on_desk("WidgetSmallNow")["texts"]), 40, 1)
        p.shot("vidzhety-skoro")
        until("идущая тренировка", lambda: "осталось" in " ".join(self.on_desk("WidgetSmallNow")["texts"]), 90, 0.5)
        late = (datetime.fromtimestamp(int(p.sh("date +%s").strip()), CLUB) - NOW.replace(hour=15, minute=10, second=0)).total_seconds()
        p.shot("vidzhety-idet")
        r.check("Тренировка началась — виджет сменился сам", late < 8, f"через {late:.0f} с после начала: {' · '.join(self.on_desk('WidgetSmallNow')['texts'])}")

        # Нажатие на виджет — первое открытие после обновления.
        x1, y1, x2, y2 = self.on_desk("WidgetSmallNow")["box"]
        p.sh(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
        time.sleep(8)
        p.shot("vidzhety-nazhatie")
        r.check("Нажатие на виджет открывает приложение", p.front().startswith(APP + "/"), p.front())
        if p.seen("Что нового"):
            p.tap("Понятно")
            time.sleep(2)
            p.shot("vidzhety-nazhatie-posle-novostei")
        words = p.texts()
        r.check("Открыта карточка этой тренировки", any("Разминка 200" in t for t in words), " | ".join(words)[:300])
        self.desk(1)
        rows = self.on_desk("WidgetLarge")["taps"]
        r.note("Нажатия большого виджета", "; ".join(t["label"] for t in rows))
        row = next((t for t in rows if t["label"] not in ("", "null")), None)
        if row:
            x1, y1, x2, y2 = row["box"]
            p.sh(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
            time.sleep(6)
            p.shot("vidzhety-nazhatie-stroka")
            # На самом столе надписи не прочитать: отсчёт меняется каждую секунду, а чтение ждёт, пока экран замрёт.
            opened = p.front().startswith(APP + "/")
            r.check("Строка большого виджета открывает приложение", opened, f"{row['label']}: {' | '.join(p.texts())[:200] if opened else p.front()}")
        self.crashed("виджеты")
        p.stop()
        p.clock(NOW)

    # — R —

    def released(self) -> None:
        """R: настоящий выпуск — прежняя сборка с данными сама находит его на GitHub, скачивает и ставит."""
        p, r = self.phone, self.r
        request = urllib.request.Request("https://api.github.com" + RELEASE)
        if token := os.environ.get("GH_TOKEN"):
            request.add_header("Authorization", f"Bearer {token}")
        with urllib.request.urlopen(request, timeout=30) as answer:
            want = int(re.search(r"Сборка (\d+)", json.load(answer)["body"]).group(1))
        r.note("Версии", f"прежняя 0.1.{self.build(self.old)}, в «Последней сборке» 0.1.{want}, Android API {self.api}")

        # Первый запуск и данные — без связи, иначе предложение обновиться закроет экран раньше времени.
        p.sh("svc wifi disable; svc data disable", check=False)
        self.fresh(self.old)
        p.start()
        p.wait("Начать на телефоне", 90)
        p.seed(gzip.decompress(Path(self.args.seed).read_bytes()), self.work)
        p.start()
        p.wait("Календарь", 60)
        p.shot("vypusk-prezhnyaya")
        before = p.database("released-before")
        p.sh(f"appops set {APP} REQUEST_INSTALL_PACKAGES allow")
        p.sh("svc wifi enable; svc data enable", check=False)

        # Связь у эмулятора возвращается не сразу, а приложение спрашивает GitHub один раз при открытии.
        def offered():
            p.stop()
            p.start()
            try:
                return p.wait(re.compile("Есть новая версия"), 30)
            except RuntimeError:
                return None

        try:
            until("прежняя версия предложила обновиться", offered, 240, 5)
        except RuntimeError as e:
            # Без входа GitHub отвечает на 60 запросов в час с одного адреса, а у машин Actions адреса общие.
            with urllib.request.urlopen("https://api.github.com/rate_limit", timeout=30) as answer:
                left = json.load(answer)["resources"]["core"]["remaining"]
            raise RuntimeError(f"{e}; этому адресу GitHub ответит ещё {left} раз") from None
        p.shot("vypusk-predlozhenie")
        p.tap("Скачать")
        p.wait(re.compile("Файл проверен"), 240)
        p.shot("vypusk-skachano")
        p.tap("Установить")
        self.system_install(want)
        r.check("Настоящий выпуск поставился кнопкой из прежней версии", True, f"0.1.{p.version()}")
        self.open_updated(ours=False)
        p.wait("Что нового", 90)
        p.shot("vypusk-chto-novogo")
        p.tap("Понятно")
        r.check("«Что нового» показано и закрывается", p.gone("Что нового"))
        p.shot("vypusk-glavnaya")

        after = p.database("released-after")
        r.check("База перешла на новую версию и цела", after.version == SCHEMA and after.intact == "ok", f"{before.version} → {after.version}, {after.intact}")
        lost = before.changes(after)
        r.check("Все записи на месте", not lost, f"сверено {before.count}" if not lost else f"{len(lost)}: " + "; ".join(lost[:12]))
        copies = p.sh(f"ls {DATA}/files/update-backups 2>/dev/null", check=False).split()
        r.check("Копия перед обновлением сделана", bool(copies), ", ".join(copies))
        p.start()
        p.wait("Календарь", 60)
        time.sleep(10)
        r.check("Второй раз «Что нового» не показывается", not p.seen("Что нового"))
        r.check("Повторно обновиться не предлагает", not p.seen(re.compile("Есть новая версия")))
        self.crashed("настоящий выпуск")

    def on_desk(self, name: str) -> dict:
        return next(c for c in self.seen_on_desk()["cells"] if c["name"] == name)

    def all(self) -> None:
        plan = (
            ("A: обновление", self.upgrade), ("A: обход разделов", self.walk), ("A: файлы", self.files), ("A: срок соревнования", self.due),
            ("C: итог месяца", self.new_year),
            ("B: две версии вместе", self.mixed), ("D: новый человек", self.newcomer), ("E: виджеты", self.widgets),
        )
        released = "R" in self.args.only
        if released:
            plan = (("R: настоящий выпуск", self.released),)
        try:
            if released:
                self.stand.shut()
                self.awake()
            else:
                self.prepare()
            for title, step in plan:
                if self.args.only and title[0] not in self.args.only:
                    continue
                log(f"=== {title}")
                try:
                    step()
                except Exception as e:  # noqa: BLE001 — остальные сценарии всё равно нужны
                    traceback.print_exc()
                    self.phone.shot("oshibka")
                    self.r.check(title, False, str(e))
                    self.crashed(title)
                    Front.online = True
        except Exception as e:  # noqa: BLE001
            traceback.print_exc()
            self.r.check("Подготовка", False, str(e))
        finally:
            self.stand.close()
            (self.out / "zaprosy.txt").write_text("\n".join(Front.seen))
            log_file = self.work / "server.log"
            if log_file.exists():
                shutil.copy(log_file, self.out / "server.log")
            tags = "ActivityTaskManager:I ActivityManager:I PackageManager:I PackageInstaller:V InstallInstalling:V AndroidRuntime:E System.err:W Personalka:V *:S"
            (self.out / "logcat.txt").write_text(run("adb", "logcat", "-d", *tags.split(), check=False))


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--api", required=True, help="версия Android (API) эмулятора")
    parser.add_argument("--old", required=True, help="APK прежней сборки, её собирает upgrade.yml")
    parser.add_argument("--new", required=True, help="APK, который собираются выпустить")
    parser.add_argument("--low", required=True, help="тот же код с маленьким номером сборки")
    parser.add_argument("--server", required=True, help="personalka-server.jar")
    parser.add_argument("--seed", required=True, help="база прежней версии с придуманными данными, gzip")
    parser.add_argument("--report", required=True, help="отчёт 1С (PDF) с придуманными именами")
    parser.add_argument("--out", required=True, help="куда класть экраны")
    parser.add_argument("--only", default="", help="первые буквы сценариев, например AC; R — настоящий выпуск")
    args = parser.parse_args()
    results = Results(f"Android, API {args.api}")
    Scenarios(args, results).all()
    results.report()
    return 1 if results.failed else 0


if __name__ == "__main__":
    sys.exit(main())
