#!/usr/bin/env python3
"""Виджеты на симуляторе iPhone (шаг 5.58) — запускает `.github/workflows/widgets-iphone.yml`.

Собираются только виджеты и маленькая подставка вместо «Персоналки» (`iosApp/tools/widgets/phone/Host.swift`): Kotlin
для этого не нужен, поэтому всё готово за пару минут. Подставка кладёт виджетам кадры из `WidgetFramesTest`, сдвинутые
на «сейчас», и рисует все состояния картинками. Потом настоящие виджеты ставятся на экран «Домой» — днём, ночью, с
отсчётом и нажатиями. Готовой команды для этого нет, поэтому на выключенном симуляторе правится раскладка экрана.

iPhone зовёт виджеты не сразу: на медленной машине первые кадры приходят через минуты, до этого на экране пусто. Поэтому
снимок — только когда на диск легли свежие кадры каждого вида.

Итоги — отметками и таблицей в сводке запуска, картинки и журналы — в папке `--out`.
"""
import argparse
import importlib.util
import json
import os
import plistlib
import re
import shutil
import subprocess
import sys
import threading
import time
import traceback
import uuid
from pathlib import Path

spec = importlib.util.spec_from_file_location("upgrade_iphone", Path(__file__).with_name("upgrade-iphone.py"))
base = importlib.util.module_from_spec(spec)
spec.loader.exec_module(base)
APP, Results, log, run = base.APP, base.common.Results, base.common.log, base.common.run

ROOT = Path(__file__).resolve().parents[2]
WIDGETS = ROOT / "iosApp/PersonalkaWidgets"
HOST = ROOT / "iosApp/tools/widgets/phone/Host.swift"
EXTENSION = f"{APP}.widgets"
WIDE = {"large": "large", "money": "medium", "pool": "medium", "lane": "medium", "tyulya": "medium"}
PAGES = (("large", "now", "month"), ("money", "pool", "lane"), ("tyulya", "bonus", "day", "payday"))
KINDS = [kind for page in PAGES for kind in page]
# В этих кадрах нарочно длинная фамилия: многоточие в ней — так и задумано.
LONG = ("first", "long")


def fail(title: str, text: str) -> None:
    text = text.replace("%", "%25").replace("\r", "").replace("\n", "%0A")
    print(f"::error title={title}::{text[:3500]}", flush=True)


# ─── Сборка ──────────────────────────────────────────────────────────────────────────────────────────────────────────

def compiled(title: str, *cmd) -> str:
    done = subprocess.run(cmd, cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    text = done.stdout.decode(errors="replace")
    if done.returncode != 0:
        bad = [line.replace(str(ROOT) + "/", "") for line in text.splitlines() if re.search(r"error:|error |FAILED", line)]
        print(text[-12000:], flush=True)
        fail(title, "\n".join(dict.fromkeys(bad))[:3400] or text[-1500:])
        sys.exit(1)
    return text


def build(work: Path) -> Path:
    """Расширение виджетов — настоящим проектом, подставка — одной командой; вместе — приложение «Персоналка»."""
    sdk = run("xcrun", "--sdk", "iphonesimulator", "--show-sdk-path").strip()
    target = ("-sdk", sdk, "-target", "arm64-apple-ios16.0-simulator", "-swift-version", "5")
    swiftc = run("xcrun", "--find", "swiftc").strip()
    sources = sorted(str(f) for f in WIDGETS.glob("*.swift"))
    log(run("xcodebuild", "-version").replace("\n", " "))
    said = compiled("Код виджетов не собирается", swiftc, "-typecheck", *target, "-module-name", "PersonalkaWidgets", *sources)
    print(said[-6000:], flush=True)
    compiled(
        "Виджеты не собрались", "xcodebuild", "-project", "iosApp/iosApp.xcodeproj", "-target", "PersonalkaWidgets", "-configuration", "Release", "-sdk", "iphonesimulator",
        f"SYMROOT={work}/sym", f"OBJROOT={work}/obj", "ARCHS=arm64", "ONLY_ACTIVE_ARCH=NO", "CODE_SIGN_STYLE=Manual", "CODE_SIGN_IDENTITY=-", "DEVELOPMENT_TEAM=", "PROVISIONING_PROFILE_SPECIFIER=", "build",
    )
    extension = work / "sym/Release-iphonesimulator/PersonalkaWidgets.appex"
    about = plistlib.loads((extension / "Info.plist").read_bytes())

    app = work / "Personalka.app"
    shutil.rmtree(app, ignore_errors=True)
    (app / "PlugIns").mkdir(parents=True)
    (app / "Info.plist").write_bytes(plistlib.dumps({
        "CFBundleIdentifier": APP, "CFBundleExecutable": "Personalka", "CFBundleName": "Personalka", "CFBundleDisplayName": "Персоналка", "CFBundlePackageType": "APPL",
        "CFBundleInfoDictionaryVersion": "6.0", "CFBundleDevelopmentRegion": "ru", "CFBundleLocalizations": ["ru"],
        "CFBundleVersion": about["CFBundleVersion"], "CFBundleShortVersionString": about["CFBundleShortVersionString"],
        "CFBundleSupportedPlatforms": ["iPhoneSimulator"], "DTPlatformName": "iphonesimulator", "MinimumOSVersion": "16.0", "UIDeviceFamily": [1], "LSRequiresIPhoneOS": True,
        "UILaunchScreen": {}, "UISupportedInterfaceOrientations": ["UIInterfaceOrientationPortrait"],
        "CFBundleURLTypes": [{"CFBundleURLName": APP, "CFBundleURLSchemes": ["personalka"]}],
    }))
    # Права на общую папку симулятор читает из самой программы — туда их кладёт и Xcode; в подписи им не место: её смотрит Mac.
    rights, signed = work / "host.xcent", work / "signed.xcent"
    rights.write_bytes(plistlib.dumps({"application-identifier": APP, "com.apple.security.application-groups": [base.GROUP]}))
    signed.write_bytes(plistlib.dumps({"com.apple.security.get-task-allow": True}))
    run("/usr/bin/derq", "query", "-f", "xml", "-i", str(rights), "-o", f"{rights}.der", "--raw")
    linker = [x for part in (("__entitlements", rights), ("__ents_der", f"{rights}.der")) for word in ("-sectcreate", "__TEXT", *map(str, part)) for x in ("-Xlinker", word)]
    pure = [f for f in sources if not f.endswith("/PersonalkaWidgets.swift")]
    compiled("Подставка не собралась", swiftc, "-O", "-parse-as-library", *target, "-module-name", "Personalka", *pure, str(HOST), *linker, "-o", str(app / "Personalka"))
    # Те же рисунки, что у виджетов.
    shutil.copytree(extension / "Pictures", app / "Pictures")
    shutil.copytree(extension, app / "PlugIns/PersonalkaWidgets.appex")
    run("codesign", "--force", "--sign", "-", "--entitlements", str(signed), "--generate-entitlement-der", str(app))
    size = sum(f.stat().st_size for f in extension.rglob("*") if f.is_file())
    log(f"Виджеты весят {size // 1024} КБ, рисунки — {sum(f.stat().st_size for f in (extension / 'Pictures').iterdir()) // 1024} КБ")
    return app


# ─── Кадры ───────────────────────────────────────────────────────────────────────────────────────────────────────────

def shifted(text: str, now: int) -> str:
    """Кадры, у которых первый — в [now]: времена словами остаются прежними, отсчёт идёт по-настоящему."""
    frames = json.loads(text)
    delta = now - frames["entries"][0]["t"]

    def move(part: dict, *keys) -> None:
        for key in keys:
            if part.get(key) is not None:
                part[key] += delta

    move(frames, "till")
    for entry in frames["entries"]:
        move(entry, "t", "start", "end")
        move(entry["clock"], "until")
        move(entry["mascot"], "until")
    return json.dumps(frames, ensure_ascii=False)


class Memory(threading.Thread):
    """Сколько памяти занимает расширение, пока готовит кадры. На iPhone ему дают 30 МБ на все виджеты вместе; займёт
    больше — iPhone его закроет, и виджеты замрут без единой ошибки. На симуляторе предела нет, поэтому считаем сами."""

    # С запасом: на симуляторе расширение тяжелее, чем на телефоне.
    ENOUGH = 28

    def __init__(self, notes: Path):
        super().__init__(daemon=True)
        self.notes = notes
        self.now = self.most = 0.0
        self.stopped = False

    def look(self) -> None:
        for pid in subprocess.run(["pgrep", "-f", "PersonalkaWidgets.appex/PersonalkaWidgets"], capture_output=True, text=True).stdout.split():
            try:
                text = subprocess.run(["vmmap", "--summary", pid], capture_output=True, text=True, timeout=120).stdout
            except subprocess.TimeoutExpired:
                continue
            found = [re.search(rf"Physical footprint{word}:\s*([\d.]+)([KMG])", text) for word in ("", r" \(peak\)")]
            if all(found):
                now, most = (float(x[1]) * {"K": 1 / 1024, "M": 1, "G": 1024}[x[2]] for x in found)
                self.now, self.most = now, max(self.most, most)
                self.notes.write_text(f"{pid}\n{text}", "utf-8")

    def run(self) -> None:
        while not self.stopped:
            self.look()
            time.sleep(0.5)

    def done(self) -> float:
        """Замер занимает секунды, поэтому последний — после кадров: самое большое число расширение помнит само."""
        self.stopped = True
        self.join()
        self.look()
        return self.most


# ─── Телефон ─────────────────────────────────────────────────────────────────────────────────────────────────────────

class Check:
    def __init__(self, args):
        self.out = Path(args.out).resolve()
        self.shots = self.out / "phone"
        self.shots.mkdir(parents=True, exist_ok=True)
        self.frames = Path(args.frames).resolve()
        self.phone = base.Iphone(self.shots, args.ios == "oldest")
        self.r = Results("iPhone", "Виджеты")
        self.app: Path | None = None

    @property
    def documents(self) -> Path:
        return Path(self.phone.sim("get_app_container", self.phone.udid, APP, "data").strip()) / "Documents"

    @property
    def disk(self) -> Path:
        return Path.home() / "Library/Developer/CoreSimulator/Devices" / self.phone.udid / "data"

    def put(self, state: str, pictures=False, ago=0) -> str:
        """Положить виджетам кадры [state], первый — [ago] секунд назад; [pictures] — заодно нарисовать все состояния."""
        p, folder = self.phone, self.documents
        now = int(time.time())
        shutil.rmtree(folder / "states", ignore_errors=True)
        (folder / "done.txt").unlink(missing_ok=True)
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "frames.json").write_text(shifted((self.frames / f"{state}.json").read_text("utf-8"), now - ago), "utf-8")
        if pictures:
            (folder / "states").mkdir()
            for file in sorted(self.frames.glob("*.json")):
                (folder / "states" / file.name).write_text(shifted(file.read_text("utf-8"), now), "utf-8")
        p.launch()
        base.until("подставка положила кадры", lambda: (folder / "done.txt").exists(), 240)
        said = (folder / "done.txt").read_text("utf-8")
        log(said.replace("\n", "; "))
        return said

    def place(self) -> None:
        """Все виджеты — на экран «Домой», тремя страницами. Раскладку iPhone читает только при запуске."""
        p = self.phone
        p.sim("shutdown", p.udid, timeout=300)
        file = self.disk / "Library/SpringBoard/IconState.plist"
        base.until("экран «Домой» сохранил раскладку", file.exists, 30)
        shutil.copy(file, self.out / "IconState.plist")
        layout = plistlib.loads(file.read_bytes())

        def widget(kind: str) -> dict:
            return {
                "allowsExternalSuggestions": False, "allowsSuggestions": False, "bundleIdentifier": EXTENSION, "containerBundleIdentifier": APP, "displayIdentifier": str(uuid.uuid4()).upper(),
                "elementType": "widget", "gridSize": WIDE.get(kind, "small"), "iconType": "custom", "uniqueIdentifier": str(uuid.uuid4()).upper(), "widgetIdentifier": f"personalka.{kind}",
            }

        # Значок — в нижний ряд: закрыв приложение, iPhone показывает ту страницу, где его значок, а нужна — с виджетами.
        layout["iconLists"] = [[widget(k) for k in page] for page in PAGES] + [[icon for icon in page if icon != APP] for page in layout["iconLists"]]
        layout["buttonBar"] = [icon for icon in layout["buttonBar"] if icon != APP] + [APP]
        if "listUniqueIdentifiers" in layout:
            layout["listUniqueIdentifiers"] = [str(uuid.uuid4()).upper() for _ in PAGES] + layout["listUniqueIdentifiers"]
        file.write_bytes(plistlib.dumps(layout, fmt=plistlib.FMT_BINARY))
        (file.parent / "DesiredIconState.plist").unlink(missing_ok=True)
        p.boot()

    def drawn(self) -> dict[str, float]:
        """Когда на диск легли последние кадры каждого вида."""
        found: dict[str, float] = {}
        for file in self.disk.rglob("*.chrono-timeline"):
            kind = re.search(r"/timelines/personalka\.(\w+)/", str(file))
            if kind:
                found[kind[1]] = max(found.get(kind[1], 0), file.stat().st_mtime)
        return found

    def wait(self, since: float, kinds, most: int) -> list[str]:
        """Дождаться кадров новее [since]; ответ — у каких видов их так и нет."""
        end = time.time() + most
        while True:
            fresh = self.drawn()
            late = [k for k in kinds if fresh.get(k, 0) < since]
            if not late or time.time() > end:
                return late
            time.sleep(3)

    def look(self, dark: bool) -> None:
        self.phone.sim("ui", self.phone.udid, "appearance", "dark" if dark else "light")
        time.sleep(6)

    def turned(self, number: int) -> list:
        """Дорога на страницу [number] экрана «Домой»: первое нажатие закрывает приложение, второе ведёт на первую
        страницу. Нажатие посреди движения пропадает, поэтому третье; на первой странице оно ничего не делает."""
        home = [{"pressKey": "home"}, base.calm(3)]
        return home * 3 + [self.TURN, base.calm(3)] * (number - 1)

    TURN = {"swipe": {"start": "90%, 45%", "end": "10%, 45%", "duration": 300}}

    def page(self, number: int) -> None:
        self.phone.act(f"stranitsa-{number}", *self.turned(number))

    def leaves(self, name: str) -> list:
        return [*self.turned(1), base.shot(f"{name}-1"), *(x for n in range(2, len(PAGES) + 1) for x in (self.TURN, base.calm(3), base.shot(f"{name}-{n}")))]

    def leaf(self, name: str, *steps) -> None:
        """Снимки всех страниц одним заходом: каждый новый заход — ещё полминуты."""
        try:
            self.phone.act(name, *(steps or self.leaves(name)))
        finally:
            # Maestro кладёт снимки в свою скрытую папку, а её GitHub в архив не берёт.
            for file in (self.phone.work / "maestro").rglob("takeScreenshot/*.png"):
                shutil.move(file, self.shots / file.name)

    # ─── Проверки ───

    def pictures(self) -> None:
        said = self.put("day", pictures=True)
        unreadable = (self.documents / "unreadable.txt").read_text("utf-8").splitlines()
        self.r.check("Все записи приложения дают кадр виджета", not unreadable, ", ".join(unreadable))
        shutil.copytree(self.documents / "pictures", self.out / "pictures", dirs_exist_ok=True)
        count = len(list((self.out / "pictures").glob("*.png")))
        self.r.check("Все состояния нарисованы", count > 300, f"картинок {count}; {said.replace(chr(10), '; ')}")
        cut = (self.documents / "cut.txt").read_text("utf-8")
        (self.out / "obrezano.txt").write_text(cut, "utf-8")
        bad = [line for line in cut.splitlines() if not line.startswith(LONG)]
        self.r.check("Слова в виджетах не обрезаны", not bad, "; ".join(bad))

    def pages(self) -> None:
        """Все виджеты на экране «Домой», днём и ночью."""
        began = time.time()
        self.place()
        # После перезапуска телефона приложение никто не открывал: кадры iPhone берёт сам.
        late = self.wait(began, KINDS, 180)
        self.r.note("После перезапуска нарисовались сами", f"все, через {time.time() - began:.0f} с" if not late else "не дождались: " + ", ".join(late))
        if late:
            self.put("day")
            late = self.wait(began, KINDS, 300)
        self.r.check("iPhone получил рисунки всех виджетов", not late, "нет: " + ", ".join(late) if late else "")
        for dark in (False, True):
            self.look(dark)
            self.leaf("ekran-noch" if dark else "ekran-den")
        self.look(False)
        for number, kinds in enumerate(PAGES, 1):
            self.r.note(f"Экран {number}", ", ".join(kinds))

    def again(self) -> None:
        """Приложение поменяло данные — виджеты на экране меняются сами. Памяти хватает, и от раза к разу её уходит столько
        же: расширение живёт долго, а за день данные меняются много раз."""
        states = ("win", "soon", "first", "empty", "day", "win")
        used = []
        for number, state in enumerate(states + states[:4] * 2):
            memory = Memory(self.out / f"pamyat-{number + 1}.txt")
            memory.start()
            since = time.time()
            self.put(state)
            late = self.wait(since, KINDS, 180)
            took = time.time() - since
            used.append((memory.done(), memory.now))
            title = f"Новые данные дошли до виджетов, {number + 1}-й раз, «{state}»"
            self.r.check(title, not late, "нет: " + ", ".join(late) if late else f"через {took:.0f} с, память расширения до {memory.most:.1f} МБ")
            if number < len(states):
                self.leaf(f"dannye-{number + 1}-{state}")
        most = max(most for most, _ in used)
        self.r.check("Памяти хватает", min(most for most, _ in used) > 0 and most < Memory.ENOUGH, f"до {most:.1f} МБ, iPhone закрывает расширение на 30")
        self.r.note("Память после каждого раза, МБ", "; ".join(f"{now:.1f} (до {most:.1f})" for most, now in used))

    def minutes(self) -> None:
        """Отсчёт переходит через десять минут: цифр становится меньше, а место их прежнее."""
        for state, until, number in (("day", 1560, 1), ("break", 3000, 3)):
            since = time.time()
            self.put(state, ago=until - 780)
            self.wait(since, PAGES[number - 1], 120)
            self.page(number)
            turn = since + 180
            time.sleep(max(0.0, turn - 12 - time.time()))
            for i in range(8):
                self.phone.shot(f"otschet-{state}-{i + 1}")
                time.sleep(5)

    def tones(self) -> None:
        """Однотонные и прозрачные значки: цвета iPhone убирает сам, а рисунки и слова должны читаться — смотреть глазами.
        Включить их командой нельзя, только нажатиями; места и подписи — как в iOS 26, на прежних они другие."""
        if int(self.phone.ios.split(".")[0]) < 26:
            return
        menu = [*self.turned(1), {"longPressOn": {"point": "50%, 25%"}}, {"tapOn": {"point": "18%, 4%"}}, {"tapOn": {"text": "Настроить.*"}}]
        # Виджеты перекрашиваются не сразу: время даёт ожидание того, чего на экране нет.
        pause = {"extendedWaitUntil": {"visible": "не появится", "timeout": 25000, "optional": True}}
        looks = (("odnotonnye", "Однотонные"), ("prozrachnye", "Прозрачные"))
        self.leaf("znachki", *(x for name, word in looks for x in (*menu, {"tapOn": {"text": word}}, pause, *self.leaves(name))))
        missing = [f"{name}-{n}" for name, _ in looks for n in range(1, len(PAGES) + 1) if not (self.shots / f"{name}-{n}.png").exists()]
        self.r.check("Однотонные и прозрачные значки сняты", not missing, "нет: " + ", ".join(missing) if missing else "")

    def taps(self) -> None:
        """Нажатия на большой виджет: деньги — «Главная», строка — своя карточка."""
        p = self.phone
        since = time.time()
        self.put("day")
        self.wait(since, PAGES[0], 120)
        # Подставка осталась открытой: на iOS 18.5 Maestro описал бы её, а не экран «Домой».
        self.page(1)
        nodes = []

        def walk(node: dict) -> None:
            a = node.get("attributes", {})
            found = re.fullmatch(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]", a.get("bounds", ""))
            if found:
                nodes.append((" ".join(str(a.get(k, "")) for k in ("text", "accessibilityText", "title", "value", "resource-id")), [int(x) for x in found.groups()]))
            for child in node.get("children", []):
                walk(child)

        # У Maestro свой значок, и iPhone, закрывая его, открывает страницу с ним: какая она, не угадать. Но ряды на всех
        # страницах одни: большой виджет занимает место широкого и ряда под ним.
        tree = run("maestro", "--device", p.udid, "hierarchy", check=False, timeout=600)
        (self.out / "derevo.json").write_text(tree, "utf-8")
        if "{" in tree:
            walk(json.loads(tree[tree.index("{"):]))
        boxes = sorted((b for t, b in nodes if "Виджет" in t and "Персоналка" in t), key=lambda b: b[1])
        wide = next((b for b in boxes if b[2] - b[0] > 250), None)
        if not wide:
            self.r.check("Виджеты найдены на экране", False, "; ".join(f"{t.strip()} {b}" for t, b in nodes if t.strip())[:800])
            return
        left, top, right, bottom = wide
        if bottom - top < 300:
            bottom = next(b[3] for b in boxes if b[1] >= bottom)
        want = {"dengi": (0.3, 0.12), "seichas": (0.3, 0.57), "stroka-1": (0.4, 0.74), "stroka-2": (0.4, 0.83)}
        got = {}
        for name, (x, y) in want.items():
            file = self.documents / "opened.txt"
            file.unlink(missing_ok=True)
            try:
                p.act(f"nazhatie-{name}", *self.turned(1), {"tapOn": {"point": f"{int(left + (right - left) * x)},{int(top + (bottom - top) * y)}"}})
            except RuntimeError as e:
                log(str(e))
            for _ in range(10):
                if file.exists():
                    break
                time.sleep(1)
            got[name] = file.read_text("utf-8") if file.exists() else "—"
            p.shot(f"nazhatie-{name}")
        now = json.loads((self.frames / "day.json").read_text("utf-8"))["entries"][0]
        cards = [f"personalka://card/{x}" for x in (now["id"], now["next"][0]["id"], now["next"][1]["id"])]
        self.r.check("Нажатия открывают своё", list(got.values()) == ["personalka://home", *cards], json.dumps(got, ensure_ascii=False))

    def journals(self) -> None:
        """Журнал расширения и вес готовых рисунков: слишком большие iPhone не принимает и показывает пустой виджет."""
        p = self.phone
        text = p.sim("spawn", p.udid, "log", "show", "--last", "40m", "--style", "compact", "--predicate",
                     f'process == "PersonalkaWidgets" OR (process == "chronod" AND eventMessage CONTAINS "{EXTENSION}")', check=False, timeout=300)
        (self.out / "zhurnal.txt").write_text(text, "utf-8")
        # Отказы вызвать виджет сразу после запуска телефона не в счёт: iPhone повторяет сам, а что рисунки дошли, видно по файлам.
        bad = [line for line in text.splitlines() if re.search(r"archiv\w* (failed|error)|too large|exceed|jetsam|EXC_", line, re.I) and "begin request" not in line]
        self.r.check("Рисунки виджетов приняты", not bad, "\n".join(dict.fromkeys(re.sub(r"^\S+ \S+ ", "", b)[:300] for b in bad))[:1200])
        weights: dict[str, int] = {}
        for file in self.disk.rglob("*.chrono-timeline"):
            if "personalka" in str(file):
                name = re.sub(r"[0-9A-F-]{30,}", "", str(file.relative_to(self.disk)))
                weights[name[-120:]] = max(weights.get(name[-120:], 0), file.stat().st_size)
        rows = [f"{size / 1024 / 1024:.2f} МБ {name}" for name, size in sorted(weights.items(), key=lambda x: -x[1])]
        (self.out / "ves.txt").write_text("\n".join(rows), "utf-8")
        most = max(weights.values(), default=0) / 1024 / 1024
        self.r.check("Готовые кадры легче 10 МБ", 0 < most < 10, f"самые тяжёлые — {most:.2f} МБ, файлов {len(weights)}")
        crashed = p.crashes()
        self.r.check("Без падений", not crashed, crashed[:1500])

    PARTS = {"pictures": "Картинки", "pages": "Экран «Домой»", "again": "Новые данные", "minutes": "Последние десять минут", "tones": "Однотонные и прозрачные значки", "taps": "Нажатия", "journals": "Журналы"}

    def all(self, only=()) -> None:
        """Вся проверка — около часа; [only] — только эти части."""
        try:
            self.phone.prepare()
            self.r.name = f"iOS {self.phone.ios}"
            self.phone.install(self.app)
            if only and "pages" not in only:
                self.place()
        except Exception as e:  # noqa: BLE001
            traceback.print_exc()
            self.r.check("Подготовка", False, str(e))
            return
        for name, title in self.PARTS.items():
            if only and name not in only:
                continue
            log(f"=== {title}")
            try:
                getattr(self, name)()
            except Exception as e:  # noqa: BLE001 — остальное всё равно нужно увидеть
                traceback.print_exc()
                self.phone.shot(f"oshibka-{len(self.r.rows)}")
                self.r.check(title, False, str(e))


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--frames", required=True, help="папка кадров из WidgetFramesTest")
    parser.add_argument("--ios", choices=("newest", "oldest"), default="newest", help="какую iOS взять из стоящих на машине")
    parser.add_argument("--only", nargs="*", choices=tuple(Check.PARTS), default=[], help="только эти части, без них — вся проверка")
    parser.add_argument("--work", required=True, help="где собирать")
    parser.add_argument("--out", required=True, help="куда класть картинки и журналы")
    args = parser.parse_args()
    work = Path(args.work).resolve()
    work.mkdir(parents=True, exist_ok=True)
    os.environ.update({"MAESTRO_CLI_NO_ANALYTICS": "1", "MAESTRO_CLI_ANALYSIS_NOTIFICATION_DISABLED": "true", "MAESTRO_DRIVER_STARTUP_TIMEOUT": "300000"})
    check = Check(args)
    check.app = build(work)
    check.all(args.only)
    check.r.report()
    return 1 if check.r.failed else 0


if __name__ == "__main__":
    sys.exit(main())
