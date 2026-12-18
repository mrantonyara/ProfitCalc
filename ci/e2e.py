"""Сценарий на эмуляторе: настройка, видео, виджет, окно поверх виджета."""
import re, subprocess, sys, time, xml.etree.ElementTree as ET, os
OUT = "shots"; os.makedirs(OUT, exist_ok=True)
URL = "rtsp://cam:secret1@10.0.2.2:8554/cam"
def sh(*a, **k): return subprocess.run(["adb", *a], capture_output=True, timeout=90, **k).stdout
def shot(n):
    open(f"{OUT}/{n}.png", "wb").write(sh("exec-out", "screencap", "-p")); print("shot", n, flush=True)
def nodes():
    for _ in range(6):
        sh("shell", "uiautomator", "dump", "/sdcard/u.xml")
        x = sh("exec-out", "cat", "/sdcard/u.xml").decode("utf8", "ignore")
        try: return list(ET.fromstring(x).iter("node"))
        except ET.ParseError: time.sleep(2)
    return []
def find(rx, pkg=None):
    for n in nodes():
        t = (n.get("text") or "") + "|" + (n.get("content-desc") or "")
        if re.search(rx, t, re.I) and (not pkg or n.get("package") == pkg):
            return [int(v) for v in re.findall(r"\d+", n.get("bounds"))]
def tap(b): sh("shell", "input", "tap", str((b[0]+b[2])//2), str((b[1]+b[3])//2))
def need(rx):
    for _ in range(8):
        b = find(rx)
        if b: return b
        time.sleep(2)
    shot("FAIL"); print("TEXTS", [n.get("text") for n in nodes() if n.get("text")]); sys.exit(f"не найдено: {rx}")
sh("logcat", "-c")
sh("shell", "am", "start", "-W", "-n", "kz.camwidget/.SetupActivity"); time.sleep(4); shot("01_setup")
tap(need("rtsp://")); time.sleep(2)
sh("shell", "input", "text", URL); time.sleep(1); sh("shell", "input", "keyevent", "111"); time.sleep(2); shot("02_filled")
tap(need("Сохранить")); 
for i in (1, 4, 8): time.sleep(i if i == 1 else 4); shot(f"03_player_{i}s")
sh("shell", "input", "keyevent", "4"); time.sleep(2)
tap(need("Добавить виджет")); time.sleep(4); shot("04_pin")
tap(need(r"^(add to home screen|add automatically|add)\|")); time.sleep(4)
sh("shell", "input", "keyevent", "3"); time.sleep(4); shot("05_home")
w = None
for _ in range(4):
    w = find(r"^\d\d\.\d\d \d\d:\d\d")
    if w: break
    sh("shell", "input", "swipe", "900", "900", "150", "900", "250"); time.sleep(2)
if not w: shot("FAIL"); sys.exit("виджет не найден на рабочем столе")
shot("06_widget"); print("time label", w)
sh("shell", "input", "tap", str(w[0] + 150), str(w[1] - 60))
for i in (1, 2): time.sleep(5); shot(f"07_popup_{i}")
sh("shell", "input", "tap", str(w[0] + 150), str(w[1] - 60)); time.sleep(2); shot("08_expanded")
sh("shell", "input", "tap", "540", "2200"); time.sleep(3); shot("09_home_after")
# кнопка обновления: кадр берётся без открытия окна
def md5(): return sh("shell", "run-as", "kz.camwidget", "md5sum", "files/frame.jpg").decode()
before = md5(); r = need("Обновить кадр"); tap(r); time.sleep(0.6); shot("10_refreshing"); time.sleep(9); shot("11_refreshed")
after = md5(); print("REFRESH", "OK" if before != after else "FAIL", before, after)
# обрыв: сервер недоступен
subprocess.run(["pkill", "mediamtx"]); time.sleep(1)
sh("shell", "input", "tap", str(w[0] + 150), str(w[1] - 60)); time.sleep(14); shot("12_offline")
sh("shell", "input", "keyevent", "4"); time.sleep(2); tap(r); time.sleep(16); shot("13_refresh_offline")
