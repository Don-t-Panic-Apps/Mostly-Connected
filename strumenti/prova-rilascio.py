"""Prova la versione di rilascio su un telefono collegato o simulato: python3 strumenti/prova-rilascio.py app-release.apk

Apre l'app, gira le quattro sezioni, gioca il primo livello e riceve una raccolta. Si ferma se l'app si chiude.
"""
import re, subprocess, sys, time
from pathlib import Path

APP = "com.dontpanicapps.mostlyconnected"
OUT = Path("prova"); OUT.mkdir(exist_ok=True)


def adb(*a, check=True):
    return subprocess.run(["adb", *a], check=check, capture_output=True).stdout


def screen():
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
        xml = adb("shell", "cat", "/sdcard/ui.xml", check=False).decode("utf8", "ignore")
        if APP in xml: return xml
        time.sleep(2)
    return ""


def alive(step):
    (OUT / f"{step}.png").write_bytes(adb("exec-out", "screencap", "-p"))
    log = adb("logcat", "-d", "-b", "crash").decode("utf8", "ignore")
    (OUT / "crash.txt").write_text(log)
    if APP in log or not adb("shell", "pidof", APP, check=False).strip():
        sys.exit(f"L'app si è chiusa: {step}\n{log[-4000:]}")
    print("ok:", step)


def tap(text):
    """Tocca la scritta: più in basso se compare più volte, perché le sezioni stanno in fondo."""
    boxes = re.findall(r'(?:text|content-desc)="' + re.escape(text) + r'"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', screen())
    if not boxes: sys.exit(f"Non trovo «{text}»")
    a, b, c, d = map(int, max(boxes, key=lambda x: int(x[1])))
    adb("shell", "input", "tap", str((a + c) // 2), str((b + d) // 2)); time.sleep(3)


adb("wait-for-device"); adb("logcat", "-c", check=False)
print(adb("install", "-r", sys.argv[1]).decode())
adb("shell", "monkey", "-p", APP, "-c", "android.intent.category.LAUNCHER", "1"); time.sleep(12)
alive("1-apertura")
for i, name in enumerate(["Journey", "Lab", "Notebook", "Play"]):
    tap(name); alive(f"2-{i}-{name.lower()}")
tap("Settings"); alive("3-impostazioni")
for _ in range(6):
    if 'text="Choose and add"' in screen(): break
    adb("shell", "input", "swipe", "500", "1600", "500", "900", "400"); time.sleep(1)
tap("Choose and add"); alive("3-widget")
adb("shell", "input", "keyevent", "BACK"); time.sleep(1); adb("shell", "input", "keyevent", "BACK"); time.sleep(1)
adb("shell", "am", "start", "-a", "android.intent.action.VIEW", "-d", "mostlyconnected://apri#AAAAAAAAAAAA", APP); time.sleep(4)
alive("3-link-rovinato")
# Un link del sito si apre nell'app. Qui l'associazione si accetta a mano: il telefono simulato non ha i servizi che la controllano.
adb("shell", "am", "force-stop", APP); adb("shell", "pm", "set-app-links", "--package", APP, "1", "all")
adb("shell", "am", "start", "-a", "android.intent.action.VIEW", "-c", "android.intent.category.BROWSABLE", "-d", "https://don-t-panic-apps.github.io/Mostly-Connected/apri/#AAAAAAAAAAAA"); time.sleep(8)
alive("4-link-del-sito")
if APP not in screen(): sys.exit("Il link del sito non apre l'app")
adb("shell", "input", "keyevent", "BACK"); adb("shell", "am", "force-stop", APP)
adb("shell", "monkey", "-p", APP, "-c", "android.intent.category.LAUNCHER", "1"); time.sleep(8)
alive("5-riapertura")
print("La versione di rilascio funziona.")
