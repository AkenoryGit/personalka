#!/usr/bin/env python3
"""Проверка обновления на симуляторе iPhone (шаг 5.59) — её запускает `.github/workflows/upgrade-iphone.yml`.

Ставится сборка, которая сейчас в TestFlight, в неё кладётся база с придуманными данными, тренер добавляет клиента. Новая
версия ставится сверху, как её ставит TestFlight: личная папка остаётся. Потом сверяется база до и после, открываются
все разделы и ставится приложение с нуля.

Входа в аккаунт здесь нет, поэтому с настоящим сервером приложение не связывается. Обмен и две версии на одном аккаунте
проверяет `upgrade-check.py` на Android: этот код у телефонов общий. Нажимает Maestro — метки Compose на iPhone видны ему
как идентификаторы. Итоги — отметками и таблицей в сводке запуска, экраны — в папке `--out`.
"""
import argparse
import gzip
import importlib.util
import json
import os
import plistlib
import re
import shutil
import subprocess
import sys
import time
import traceback
from pathlib import Path

spec = importlib.util.spec_from_file_location("upgrade_check", Path(__file__).with_name("upgrade-check.py"))
common = importlib.util.module_from_spec(spec)
spec.loader.exec_module(common)
APP, SCHEMA, Base, Results, log, run, until = (getattr(common, n) for n in ("APP", "SCHEMA", "Base", "Results", "log", "run", "until"))

GROUP = "group.com.akenory.personalka"
# Метки строк «Ещё» (MoreMenu.kt; у бывших строк «Настроек» они прежние) и сколько раз перед ними пролистнуть список: строка
# у самого низа видна под плавающей панелью, и нажатие попало бы в панель.
SECTIONS = (
    (0, ("more-groups", "more-competitions", "more-slots", "more-reconcile", "more-reports", "more-settings/vacation", "settings-rates", "settings-places")),
    (1, ("settings-calendar", "settings-cancels", "settings-diary", "settings-reminders", "settings-profile")),
    (4, ("settings-look", "settings-server", "settings-data", "more-about")),
)


# ─── Нажатия ─────────────────────────────────────────────────────────────────────────────────────────────────────────

def place(tag: str = "", text: str = "") -> dict:
    return {"id": tag} if tag else {"text": text}


def tap(tag: str = "", text: str = "", **more) -> dict:
    return {"tapOn": {**place(tag, text), **more}}


def see(tag: str = "", text: str = "", timeout=30) -> dict:
    return {"extendedWaitUntil": {"visible": place(tag, text), "timeout": timeout * 1000}}


def gone(tag: str = "", text: str = "", timeout=15) -> dict:
    return {"extendedWaitUntil": {"notVisible": place(tag, text), "timeout": timeout * 1000}}


def find(tag: str = "", text: str = "") -> dict:
    return {"scrollUntilVisible": {"element": place(tag, text), "direction": "DOWN", "timeout": 30000, "visibilityPercentage": 100}}


def calm(seconds=5) -> dict:
    return {"waitForAnimationToEnd": {"timeout": seconds * 1000}}


def shot(name: str) -> dict:
    return {"takeScreenshot": name}


def allow() -> list:
    """Окно iOS «…запрашивает разрешение на отправку уведомлений». Maestro сам отвечает только на английское."""
    return [{"extendedWaitUntil": {"visible": place(text="Разрешить"), "timeout": 60000, "optional": True}}, tap(text="Разрешить", optional=True)]


def back() -> dict:
    """Стрелка в шапке. В «Отчётах» словом «Назад» подписана и стрелка месяца, она ниже."""
    return tap(text="Назад", index=0)


def typed(text: str) -> dict:
    return {"inputText": text}


OPEN = {"launchApp": {"appId": APP, "stopApp": True, "permissions": {"all": "allow", "notifications": "allow"}}}
LIST = {"swipe": {"start": "50%, 60%", "end": "50%, 30%", "duration": 800}}


class Iphone:
    """Симулятор: установка, личная папка приложения, нажатия и падения."""

    def __init__(self, out: Path, oldest: bool):
        self.out = out
        self.work = out.parent
        self.oldest = oldest
        self.udid = ""
        self.ios = ""
        self.model = ""
        self.began = time.time()

    @staticmethod
    def sim(*args, **more) -> str:
        return run("xcrun", "simctl", *args, **more)

    def choose(self) -> None:
        """Самая новая (или самая старая) iOS из тех, что стоят на машине, и обычный iPhone под неё."""
        runtimes = [r for r in json.loads(self.sim("list", "-j", "runtimes"))["runtimes"] if r["isAvailable"] and r.get("platform") == "iOS"]
        runtime = (min if self.oldest else max)(runtimes, key=lambda r: [int(x) for x in r["version"].split(".")])
        log("iOS на машине: " + ", ".join(sorted(r["version"] for r in runtimes)))
        models = [t for t in runtime["supportedDeviceTypes"] if re.fullmatch(r"iPhone \d+", t["name"])]
        model = max(models, key=lambda t: int(t["name"].split()[1]))
        self.ios, self.model = runtime["version"], model["name"]
        self.udid = self.sim("create", "Personalka", model["identifier"], runtime["identifier"]).strip()

    def boot(self) -> None:
        self.sim("boot", self.udid, timeout=300)
        self.sim("bootstatus", self.udid, "-b", timeout=900)

    def prepare(self) -> None:
        self.choose()
        self.boot()
        # Телефон на русском, как у людей: окна iOS («Поделиться», разрешения) — тоже. Первый запуск на медленной машине
        # занимает телефон ещё на минуты, поэтому ждём долго.
        self.sim("spawn", self.udid, "defaults", "write", "-g", "AppleLanguages", "-array", "ru-RU", timeout=600)
        self.sim("spawn", self.udid, "defaults", "write", "-g", "AppleLocale", "-string", "ru_RU", timeout=600)
        # Клавиатура не переделывает придуманные фамилии и не показывает подсказку при первом открытии.
        for domain in ("com.apple.Preferences", "com.apple.keyboard.preferences"):
            for key, value in (("KeyboardAutocorrection", "NO"), ("KeyboardPrediction", "NO"), ("DidShowContinuousPathIntroduction", "YES")):
                self.sim("spawn", self.udid, "defaults", "write", domain, key, "-bool", value, check=False)
        self.sim("shutdown", self.udid, timeout=300)
        self.boot()
        log(f"{self.model}, iOS {self.ios}")

    def install(self, app: Path) -> None:
        self.sim("install", self.udid, str(app), timeout=300)

    def uninstall(self) -> None:
        self.sim("uninstall", self.udid, APP, timeout=120)

    def launch(self) -> None:
        """Сразу после загрузки медленная машина бывает занята и не отвечает минутами — тогда пробуем ещё."""
        for left in (2, 1, 0):
            try:
                self.sim("launch", "--terminate-running-process", self.udid, APP, timeout=300)
                return
            except subprocess.TimeoutExpired:
                log(f"приложение не открылось за пять минут, осталось попыток: {left}")
                if not left:
                    raise

    def stop(self) -> None:
        self.sim("terminate", self.udid, APP, check=False)
        time.sleep(1)

    def alive(self) -> bool:
        listed = self.sim("spawn", self.udid, "launchctl", "list", check=False)
        return bool(re.search(rf"^\d+\s+\S+\s+UIKitApplication:{re.escape(APP)}\[", listed, re.M))

    def build(self) -> int:
        app = Path(self.sim("get_app_container", self.udid, APP, "app").strip())
        return int(plistlib.loads((app / "Info.plist").read_bytes())["CFBundleVersion"])

    @property
    def folder(self) -> Path:
        """Личная папка приложения. Система вправе перенести её при обновлении, поэтому путь спрашивается каждый раз."""
        return Path(self.sim("get_app_container", self.udid, APP, "data").strip()) / "Library/Application Support/Personalka"

    def seed(self, database: bytes) -> None:
        self.stop()
        for tail in ("-wal", "-shm", "-journal"):
            (self.folder / f"personalka.db{tail}").unlink(missing_ok=True)
        (self.folder / "personalka.db").write_bytes(database)

    def database(self, name: str) -> "Base":
        """База целиком; приложение перед этим закрывается, чтобы файл не менялся под руками."""
        self.stop()
        kept = self.work / f"db-{name}"
        shutil.rmtree(kept, ignore_errors=True)
        kept.mkdir(parents=True)
        for file in self.folder.glob("personalka.db*"):
            if not file.name.endswith(".lck"):
                shutil.copy(file, kept / file.name)
        return Base(kept / "personalka.db")

    def widget(self) -> dict | None:
        """Кадры виджета из общей папки приложения и виджета; None — общей папки нет или в ней пусто."""
        found = self.sim("get_app_container", self.udid, APP, GROUP, check=False).strip()
        file = Path(found) / f"Library/Preferences/{GROUP}.plist"
        # Настройки система пишет на диск не сразу.
        for _ in range(20):
            if found and file.exists():
                text = plistlib.loads(file.read_bytes()).get("widget.timeline")
                if text:
                    return json.loads(text)
            time.sleep(1)
        return None

    def shot(self, name: str) -> None:
        self.sim("io", self.udid, "screenshot", str(self.out / f"{name}.png"), check=False)

    def act(self, name: str, *steps) -> None:
        """Нажатия одним заходом. Имена экранов — [shot]; не дошло до конца — ошибка со словами Maestro и экраном."""
        flow = self.work / f"{name}.yaml"
        flow.write_text(f"appId: {APP}\n---\n" + "".join(f"- {json.dumps(s, ensure_ascii=False)}\n" for s in steps), encoding="utf-8")
        for again in (False, True):
            log(f"— {name}" + (", ещё раз" if again else ""))
            done = subprocess.run(
                ["maestro", "--device", self.udid, "test", "--debug-output", str(self.work / "maestro"), str(flow)],
                cwd=self.out, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=900,
            )
            said = re.sub(r"\x1b\[[0-9;?]*[A-Za-z]", "", done.stdout.decode(errors="replace"))
            print(said, flush=True)
            if done.returncode == 0:
                return
            # Ни одного проваленного шага, а Maestro сдался: у него оборвалась связь с симулятором. Приложение ни при чём.
            if re.search(r"FAILED|not found|Assertion", said):
                break
        self.shot(f"oshibka-{name}")
        tree = run("maestro", "--device", self.udid, "hierarchy", check=False, timeout=300)
        (self.out / f"oshibka-{name}.json").write_text(tree, encoding="utf-8")
        bad = [line.strip() for line in said.splitlines() if re.search(r"FAILED|Element not found|Assertion|Exception|rror", line)]
        raise RuntimeError(f"{name}: " + ("; ".join(dict.fromkeys(bad))[:900] or "у Maestro оборвалась связь с симулятором"))

    def crashes(self) -> str:
        """Отчёты о падениях приложения и виджетов, появившиеся за время проверки."""
        folder = Path.home() / "Library/Logs/DiagnosticReports"
        found = []
        for file in sorted(folder.rglob("Personalka*")):
            if file.stat().st_mtime < self.began:
                continue
            text = file.read_text(errors="replace")
            shutil.copy(file, self.out / f"{file.stem}.txt")
            try:
                body = json.loads(text.split("\n", 1)[1])
                frames = [f.get("symbol", "?") for f in body["threads"][body["faultingThread"]]["frames"][:12]]
                found.append(f"{file.name}: {body.get('exception')} {body.get('termination')} {body.get('asi')} {frames}"[:1500])
            except (ValueError, KeyError, IndexError):
                found.append(f"{file.name}: {text[:800]}")
        return "\n".join(found)


# ─── Сценарии ────────────────────────────────────────────────────────────────────────────────────────────────────────

class Scenarios:
    def __init__(self, args):
        self.args = args
        self.out = Path(args.out).resolve()
        self.out.mkdir(parents=True, exist_ok=True)
        self.phone = Iphone(self.out, args.ios == "oldest")
        self.r = Results("iPhone")
        self.told: set[str] = set()
        self.updated = False

    def did(self, title: str, name: str, *steps) -> None:
        """Нажатия, у которых сбой — отметка, а не конец: сверка базы и остальные разделы всё равно нужны."""
        try:
            self.phone.act(name, *steps)
        except RuntimeError as e:
            self.r.check(title, False, str(e))
        else:
            self.r.check(title, self.phone.alive())

    def crashed(self, where: str) -> None:
        """Одно падение — одна строка: отчёт о нём остаётся лежать до конца проверки."""
        text = self.phone.crashes()
        fresh = [line for line in text.splitlines() if line not in self.told]
        self.told.update(fresh)
        self.r.check(f"Без падений: {where}", not fresh, "\n".join(fresh)[:1500])

    def upgrade(self) -> None:
        """Прежняя версия с данными и правкой → новая сверху."""
        p, r = self.phone, self.r
        p.install(Path(self.args.old))
        p.launch()
        until("прежняя версия создала базу", lambda: (p.folder / "personalka.db").exists(), 90)
        time.sleep(8)
        p.shot("prezhnyaya-pervyi-zapusk")
        p.seed(gzip.decompress(Path(self.args.seed).read_bytes()))
        old = p.build()
        self.did(
            f"Прежняя версия ({old}) открылась и записала клиента",
            "prezhnyaya", OPEN, *allow(), see("nav-HOME", timeout=90), shot("prezhnyaya-glavnaya"),
            tap("nav-CLIENTS"), tap("client-add"), tap("client-last"), typed("Проверкин"), tap("client-first"), typed("Тимофей"),
            tap(text="Сохранить"), see(text=".*Проверкин Тимофей.*"), shot("prezhnyaya-klient"),
            tap("nav-SALARY"), calm(), shot("prezhnyaya-zarplata"),
        )
        before = p.database("before")
        self.crashed("прежняя версия")

        p.install(Path(self.args.new))
        new = p.build()
        r.check("Номер новой сборки больше прежнего", new > old, f"{old} → {new}")
        self.updated = True
        self.did(
            "Новая версия открылась, «Что нового» показалось и закрылось",
            "obnovlenie", OPEN, see("whats-new", timeout=90), calm(), shot("chto-novogo"),
            tap(text="Понятно"), gone("whats-new"), see("nav-HOME"), shot("novaya-glavnaya"),
            tap("nav-SALARY"), calm(), shot("novaya-zarplata"),
            tap("nav-CLIENTS"), tap("client-search"), typed("Проверкин"), see(text=".*Проверкин Тимофей.*"), shot("novaya-klient"),
        )
        after = p.database("after")
        r.check("База перешла на новую версию и цела", after.version == SCHEMA and after.intact == "ok", f"{before.version} → {after.version}, {after.intact}")
        lost = before.changes(after)
        r.check("Все записи на месте", not lost, f"сверено {before.count}" if not lost else f"{len(lost)}: " + "; ".join(lost[:12]))
        r.check("Очередь правок та же", before.queue == after.queue, f"{len(before.queue)} → {len(after.queue)}")
        copies = sorted(f.name for f in (p.folder / "update-backups").glob("*"))
        r.check("Копия перед обновлением сделана", bool(copies), ", ".join(copies))
        self.did("Второй раз «Что нового» не показывается", "vtoroi-zapusk", OPEN, see("nav-HOME", timeout=90), calm(), {"assertNotVisible": place("whats-new")})
        frames = p.widget()
        r.check("Кадры для виджетов записаны", bool(frames), json.dumps(frames, ensure_ascii=False)[:300])
        self.crashed("после обновления")

    def walk(self) -> None:
        """Разделы новой версии открываются на iPhone; каждый — отдельным заходом, чтобы один сбой не спрятал остальные."""
        p, r = self.phone, self.r
        p.act("vkladki", OPEN, see("nav-HOME", timeout=90), *(
            step for tab in ("HOME", "CALENDAR", "CLIENTS", "SALARY", "MORE")
            for step in (tap(f"nav-{tab}"), calm(4), shot(f"razdel-{tab.lower()}"))
        ))
        missed = []
        for swipes, tags in SECTIONS:
            steps = [OPEN, see("nav-HOME", timeout=90), tap("nav-MORE"), see("more-search")] + [LIST] * swipes
            for tag in tags:
                name = "razdel-" + re.sub(r"^(more|settings)-|/", "", tag)
                steps += [find(tag), tap(tag), gone("more-search"), calm(4), shot(name)]
                if tag == "more-about":
                    steps += [tap("about-news"), see("whats-new"), shot("chto-novogo-snova"), tap(text="Понятно"), gone("whats-new")]
                steps += [back(), see("more-search")]
            try:
                p.act(f"razdely-{swipes}", *steps)
            except RuntimeError as e:
                missed.append(str(e))
        r.check("Открываются все разделы", not missed, "; ".join(missed) or str(sum(len(tags) for _, tags in SECTIONS) + 5))
        self.crashed("при обходе разделов")

    def month(self) -> None:
        """Итог месяца: карточка, «Поделиться» и новый клиент — то, что на iPhone делает свой код."""
        p, r = self.phone, self.r
        p.act(
            "itog", OPEN, see("nav-HOME", timeout=90), tap("nav-MORE"), find("more-reports"), tap("more-reports"),
            # Строка бывает уже «видна», но под нижней панелью: на iPhone 16 нажатие уходило мимо.
            tap("reports-prev"), find("month-result-link"), LIST, calm(2), tap("month-result-link"), see("month-card-share"),
            calm(), shot("itog-kartochka"),
            tap("month-card-share"), calm(8),
        )
        time.sleep(3)
        p.shot("itog-podelitsya")
        r.check("Итог месяца открывается, «Поделиться» не роняет приложение", p.alive())
        self.crashed("итог месяца")

    def newcomer(self) -> None:
        """Новый человек: приложение ставится с нуля."""
        p = self.phone
        p.uninstall()
        p.install(Path(self.args.new))
        self.did(
            "Новая версия ставится с нуля и знакомится",
            "novichok", OPEN, see(text="Начать на телефоне", timeout=90), shot("novichok-nachalo"), tap(text="Начать на телефоне"),
            tap("last-name"), typed("Новиков"), tap("first-name"), typed("Никита"), shot("novichok-imya"),
            tap(text="Далее"), see(text="Места и виды.*"), tap(text="ББ"), tap("setup-type-ПТ"), shot("novichok-mesta"),
            tap(text="Готово"), *allow(), see(text="Знакомство.*"), {"assertNotVisible": place("whats-new")}, shot("novichok-znakomstvo"),
        )
        self.crashed("новый человек")

    def all(self) -> None:
        try:
            self.phone.prepare()
            self.r.name = f"iPhone, iOS {self.phone.ios}"
        except Exception as e:  # noqa: BLE001
            traceback.print_exc()
            self.r.check("Подготовка", False, str(e))
            return
        for title, step in (("Обновление", self.upgrade), ("Обход разделов", self.walk), ("Итог месяца", self.month), ("Новый человек", self.newcomer)):
            if step in (self.walk, self.month) and not self.updated:
                continue
            log(f"=== {title}")
            try:
                step()
            except Exception as e:  # noqa: BLE001 — остальные сценарии всё равно нужны
                traceback.print_exc()
                self.phone.shot("oshibka")
                self.r.check(title, False, str(e))
                self.crashed(title)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--old", required=True, help="Personalka.app для симулятора: код сборки из TestFlight")
    parser.add_argument("--new", required=True, help="Personalka.app для симулятора: код этой ветки")
    parser.add_argument("--seed", required=True, help="база прежней версии с придуманными данными, gzip")
    parser.add_argument("--ios", choices=("newest", "oldest"), default="newest", help="какую iOS взять из стоящих на машине")
    parser.add_argument("--out", required=True, help="куда класть экраны")
    scenarios = Scenarios(parser.parse_args())
    os.environ.update({"MAESTRO_CLI_NO_ANALYTICS": "1", "MAESTRO_CLI_ANALYSIS_NOTIFICATION_DISABLED": "true", "MAESTRO_DRIVER_STARTUP_TIMEOUT": "300000"})
    scenarios.all()
    scenarios.r.report()
    return 1 if scenarios.r.failed else 0


if __name__ == "__main__":
    sys.exit(main())
