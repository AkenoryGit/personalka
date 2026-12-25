import re, subprocess, time, xml.etree.ElementTree as ET

def adb(*args, check=True):
    return subprocess.run(["adb",*args],check=check,capture_output=True,text=True).stdout

def dump():
    adb("shell","uiautomator","dump","/sdcard/personalka-ui.xml",check=False)
    raw=adb("exec-out","cat","/sdcard/personalka-ui.xml",check=False)
    try: return list(ET.fromstring(raw).iter("node"))
    except ET.ParseError: return []

def labels(node):
    return [node.get("text",""),node.get("content-desc","")]

def wait_label(label,timeout=60):
    deadline=time.time()+timeout
    while time.time()<deadline:
        for node in dump():
            if label in labels(node): return node
        time.sleep(1)
    raise AssertionError("Expected app UI label absent: "+label)

def tap(node):
    m=re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",node.get("bounds",""))
    if not m: raise AssertionError("UI node has no bounds")
    x1,y1,x2,y2=map(int,m.groups())
    adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))

def tap_label(label):
    tap(wait_label(label))

def scroll_up():
    nodes=dump()
    root=nodes[0] if nodes else None
    m=re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",root.get("bounds","") if root is not None else "")
    if not m: raise AssertionError("Actual viewport bounds absent")
    x1,y1,x2,y2=map(int,m.groups()); x=(x1+x2)//2
    adb("shell","input","swipe",str(x),str(y1+(y2-y1)*65//100),str(x),str(y1+(y2-y1)*28//100),"400")

def choose_training_type():
    # Compose emits merged checkbox semantics, e.g. ПТ, ПТ · 50 мин, not always a separate exact text node.
    for _ in range(8):
        nodes=dump()
        for node in nodes:
            if any(re.match(r"^ПТ(?:$|[\s,·:])",label.strip()) for label in labels(node)):
                tap(node);return
        scroll_up();time.sleep(1)
    print("Synthetic UI labels:", [label for node in dump() for label in labels(node) if label][:45],flush=True)
    raise AssertionError("Actual training type selection absent")

def edit_fields():
    deadline=time.time()+30
    while time.time()<deadline:
        fields=[n for n in dump() if n.get("class")=="android.widget.EditText"]
        if len(fields)>=2:return fields
        time.sleep(1)
    raise AssertionError("Expected actual name edit fields")

def passed(name):
    print("PASS:",name,flush=True)

# Actual Android Activity (offline synthetic local profile, no account or user data).
# Fixture may have a cached public release notice. Never download or replace the exact APK under test.
try:
    wait_label("Начать на телефоне",12)
except AssertionError:
    nodes=dump()
    if any(any(label.startswith("Есть новая версия ") for label in labels(n)) for n in nodes):
        tap_label("Позже")
    wait_label("Начать на телефоне",60)
passed("actual Android first-run UI launched")
tap_label("Начать на телефоне")
wait_label("Как вас зовут?")
fields=edit_fields();tap(fields[0]);adb("shell","input","text","Fixture")
wait_label("Fixture",15)
adb("shell","input","keyevent","4")
time.sleep(1)
fields=edit_fields();tap(fields[1]);time.sleep(1)
adb("shell","input","text","Synthetic")
wait_label("Synthetic",15)
passed("actual Android surname and given name entered")
adb("shell","input","keyevent","4")
time.sleep(1)
# Bottom action sits above IME, or close keyboard if necessary.
try: tap_label("Далее")
except AssertionError:
    adb("shell","input","keyevent","4");tap_label("Далее")
wait_label("Места и типы")
tap_label("ББ")
choose_training_type()
for attempt in range(6):
    try:
        button=wait_label("Готово",6)
        if button.get("enabled")!="true": raise AssertionError("Готово disabled after selecting place/type")
        tap(button);break
    except AssertionError:
        scroll_up()
else: raise AssertionError("Actual onboarding finish control absent")
wait_label("Ещё",90)
passed("actual offline onboarding saved synthetic local Room profile")
tap_label("Ещё")
time.sleep(2)
text=" ".join(" ".join(labels(n)) for n in dump())
assert "Изменение расписания ассистентом" not in text and "Запись дневника ассистентом" not in text
passed("ordinary app no unsupported assistant write controls")
adb("shell","am","force-stop","com.akenory.personalka")
adb("shell","am","start","-W","-n","com.akenory.personalka/com.akenory.personalka.android.MainActivity")
wait_label("Ещё",90)
passed("actual app restart preserves local profile and main navigation")
