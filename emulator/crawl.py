#!/usr/bin/env python3
"""Exhaustive UI crawl of com.kinecut.app on an emulator.

- DFS over every clickable element (uiautomator dump), one full-screen
  screenshot per DISTINCT screen (dedupe by activity + visible-text hash).
- Scrollable screens: scroll down and capture continuations as
  <screen>-scroll-2, -scroll-3, ... (same screen, not new screens).
- Never taps purchase / delete-account / sign-out / uninstall controls.
- Detects Play Store redirect / license error and stops with a failure flag.
- Writes results/ : screen-*.png, crawl.mp4, inventory.json, inventory.md,
  summary.json. Runs on the GitHub Actions runner (adb on PATH).
"""
import hashlib
import json
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.kinecut.app"
MAIN = "com.kinecut.app/.MainActivity"
OUT = "results"
MAX_DEPTH = 4
MAX_STEPS = 600
TIME_BUDGET = 100 * 60
START = time.time()
SCREEN_W, SCREEN_H = 1080, 2400  # refined from `wm size` at runtime

DENY = re.compile(r"purchas|buy|delete account|sign out|log ?out|uninstall|remove account|subscribe|upgrade", re.I)
MODE_ORDER = ["Kinetic Typography", "Auto Captions", "Script to Video",
              "Text to Voice", "Viral Effects"]
LICENSE_RE = re.compile(r"not licensed|license check|update from play store|update the app", re.I)

steps = 0
relaunches = 0
visited = {}   # signature -> inventory entry
tried = set()  # (signature, clickable key)
inventory = []
summary = {"play_store_redirect": False, "license_error": False,
           "stopped_reason": "", "screens": 0, "screenshots": 0,
           "taps": 0, "relaunches": 0, "max_depth_reached": 0}


def log(*a):
    print("[crawl]", *a, flush=True)


def sh(cmd, timeout=60):
    r = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
    return r.stdout


def adb(*args, timeout=60):
    return sh(["adb"] + list(args), timeout=timeout)


def adb_bytes(*args, timeout=60):
    r = subprocess.run(["adb"] + list(args), capture_output=True, timeout=timeout)
    return r.stdout


# ---------- device helpers ----------

def wm_size():
    global SCREEN_W, SCREEN_H
    o = adb("shell", "wm", "size")
    m = re.search(r"(\d+)x(\d+)", o)
    if m:
        SCREEN_W, SCREEN_H = int(m.group(1)), int(m.group(2))
    log("screen size:", SCREEN_W, "x", SCREEN_H)


def current_package():
    o = adb("shell", "dumpsys", "window", "windows")
    m = re.search(r"mCurrentFocus=Window\{[^}]*\s+u0\s+([\w.]+)/", o)
    if m:
        return m.group(1)
    m = re.search(r"mFocusedApp=.*?([\w.]+)/", o)
    return m.group(1) if m else ""


def current_activity():
    o = adb("shell", "dumpsys", "activity", "activities")
    m = re.search(r"mResumedActivity:\s+ActivityRecord\{[^}]*\s+([\w.]+)/([\w.$]+)", o)
    return m.group(2) if m else "unknown"


def dump():
    for attempt in range(2):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = adb_bytes("exec-out", "cat", "/sdcard/ui.xml").decode("utf-8", "replace")
        i = xml.find("<?xml")
        if i >= 0:
            try:
                return ET.fromstring(xml[i:])
            except ET.ParseError:
                pass
        time.sleep(1)
    raise RuntimeError("uiautomator dump failed")


def nodes(root):
    return [n.attrib for n in root.iter("node")]


def texts_of(root):
    ts = sorted({(n.get("text") or "") for n in nodes(root) if n.get("text")})
    ds = sorted({(n.get("content-desc") or "") for n in nodes(root) if n.get("content-desc")})
    return ts + ds


def signature(root):
    act = current_activity()
    return hashlib.md5(f"{act}::{'|'.join(texts_of(root))}".encode()).hexdigest()[:12], act


def parse_bounds(b):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b or "")
    if not m:
        return None
    x1, y1, x2, y2 = map(int, m.groups())
    return x1, y1, x2, y2


def clickables(root):
    out = []
    for n in nodes(root):
        if n.get("clickable") != "true":
            continue
        b = parse_bounds(n.get("bounds"))
        if not b:
            continue
        x1, y1, x2, y2 = b
        if (x2 - x1) < 12 or (y2 - y1) < 12:
            continue
        txt = (n.get("text") or "") + "|" + (n.get("content-desc") or "")
        key = f"{n.get('resource-id','')}|{txt}|{b}"
        out.append({"key": key, "text": txt, "bounds": b,
                    "cx": (x1 + x2) // 2, "cy": (y1 + y2) // 2})
    # The 5 home modes first, then the rest in dump order.
    def rank(c):
        for i, mode in enumerate(MODE_ORDER):
            if mode.lower() in c["text"].lower():
                return i
        return 10
    out.sort(key=rank)
    return out


def tap(c):
    adb("shell", "input", "tap", str(c["cx"]), str(c["cy"]))
    summary["taps"] += 1


def back():
    adb("shell", "input", "keyevent", "4")


def swipe_up():
    adb("shell", "input", "swipe",
        str(SCREEN_W // 2), str(int(SCREEN_H * 0.75)),
        str(SCREEN_W // 2), str(int(SCREEN_H * 0.25)), "300")


def swipe_down():
    adb("shell", "input", "swipe",
        str(SCREEN_W // 2), str(int(SCREEN_H * 0.25)),
        str(SCREEN_W // 2), str(int(SCREEN_H * 0.75)), "300")


def screenshot(path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    adb("shell", "screencap", "-p", "/sdcard/shot.png")
    subprocess.run(["adb", "pull", "/sdcard/shot.png", path],
                   capture_output=True, timeout=60)
    summary["screenshots"] += 1


def slug(root):
    # A short human name: biggest text node, else the activity.
    best, best_h = "", 0
    for n in nodes(root):
        t = (n.get("text") or "").strip()
        b = parse_bounds(n.get("bounds"))
        if t and b and (b[3] - b[1]) > best_h and len(t) <= 40:
            best, best_h = t, b[3] - b[1]
    if not best:
        best = current_activity().split(".")[-1]
    s = re.sub(r"[^a-z0-9]+", "-", best.lower()).strip("-")[:32]
    return s or "screen"


def is_scrollable(root):
    return any(n.get("scrollable") == "true" for n in nodes(root))


def capture_screen(root, sig, act, depth):
    """Screenshot this screen once + scroll continuations. Returns entry."""
    n = len(inventory) + 1
    name = f"screen-{n:03d}-{slug(root)}"
    entry = {"id": n, "name": name, "file": f"{name}.png",
             "activity": act, "signature": sig, "depth": depth,
             "scroll_of": None, "title": (texts_of(root)[:3])}
    screenshot(os.path.join(OUT, entry["file"]))
    inventory.append(entry)
    visited[sig] = entry
    summary["screens"] += 1
    log(f"captured {entry['file']} (activity={act}, depth={depth})")
    # Scroll continuations of the SAME screen.
    if is_scrollable(root):
        scrolls = 0
        prev = sig
        while scrolls < 6:
            swipe_up()
            time.sleep(0.9)
            try:
                r2 = dump()
            except RuntimeError:
                break
            sig2, _ = signature(r2)
            if sig2 == prev:
                break
            scrolls += 1
            prev = sig2
            cont = {"id": len(inventory) + 1, "name": f"{name}-scroll-{scrolls + 1}",
                    "file": f"{name}-scroll-{scrolls + 1}.png",
                    "activity": act, "signature": sig2, "depth": depth,
                    "scroll_of": n, "title": texts_of(r2)[:3]}
            screenshot(os.path.join(OUT, cont["file"]))
            inventory.append(cont)
            log(f"  scroll continuation {cont['file']}")
        for _ in range(scrolls):
            swipe_down()
            time.sleep(0.6)
    return entry


def failure_check(root):
    pkg = current_package()
    if pkg and pkg not in (PKG, "com.android.permissioncontroller",
                          "com.google.android.permissioncontroller",
                          "com.android.systemui", ""):
        if "vending" in pkg or "play" in pkg.lower():
            summary["play_store_redirect"] = True
            summary["stopped_reason"] = f"Play Store opened ({pkg})"
            return True
    joined = " ".join(texts_of(root))
    if LICENSE_RE.search(joined):
        summary["license_error"] = True
        summary["stopped_reason"] = "license / update dialog text seen"
        return True
    return False


def handle_permission_dialog(root):
    """System permission popup: screenshot once, tap Allow, return True if handled."""
    pkg = current_package()
    if "permissioncontroller" not in pkg:
        return False
    texts = " ".join(texts_of(root)).lower()
    if "allow" not in texts:
        return False
    screenshot(os.path.join(OUT, "system-permission-dialog.png"))
    for n in nodes(root):
        t = (n.get("text") or "")
        if t.lower().startswith("allow") and n.get("clickable") == "true":
            b = parse_bounds(n.get("bounds"))
            if b:
                adb("shell", "input", "tap",
                    str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2))
                time.sleep(1)
                return True
    return False


def relaunch():
    global relaunches
    relaunches += 1
    summary["relaunches"] = relaunches
    adb("shell", "am", "force-stop", PKG)
    time.sleep(1)
    adb("shell", "am", "start", "-W", "-n", MAIN)
    time.sleep(3)


# ---------- main crawl ----------

def main():
    os.makedirs(OUT, exist_ok=True)
    wm_size()

    # Screenrecord the first ~170s (home + first flows) for animations.
    rec = subprocess.Popen(["adb", "shell", "screenrecord", "--time-limit", "170",
                            "/sdcard/crawl.mp4"],
                           stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    log("screenrecord started (170s max)")

    adb("shell", "am", "start", "-W", "-n", MAIN)
    time.sleep(4)

    try:
        root = dump()
    except RuntimeError:
        log("first dump failed, relaunching once")
        relaunch()
        root = dump()
    if handle_permission_dialog(root):
        root = dump()
    if failure_check(root):
        screenshot(os.path.join(OUT, "failure-launch.png"))
        finish()
        return

    sig, act = signature(root)
    capture_screen(root, sig, act, 0)

    # Iterative DFS. Each frame: (signature, clickables, next index, depth).
    stack = [(sig, clickables(root), 0, 0)]
    while stack:
        if steps >= MAX_STEPS or time.time() - START > TIME_BUDGET:
            summary["stopped_reason"] = "limits reached (steps/time)"
            break
        sig, clicks, idx, depth = stack[-1]
        if idx >= len(clicks):
            stack.pop()
            if stack:
                back()
                time.sleep(1)
            continue
        stack[-1] = (sig, clicks, idx + 1, depth)
        c = clicks[idx]
        if (sig, c["key"]) in tried:
            continue
        if DENY.search(c["text"]):
            log("skipping denied control:", c["text"][:60])
            continue
        tried.add((sig, c["key"]))
        steps += 1
        tap(c)
        time.sleep(1.4)
        try:
            root = dump()
        except RuntimeError:
            log("dump failed after tap, backing out")
            back()
            time.sleep(1)
            continue
        if handle_permission_dialog(root):
            try:
                root = dump()
            except RuntimeError:
                continue
        if failure_check(root):
            screenshot(os.path.join(OUT, "failure-screen.png"))
            summary["stopped_reason"] += " (failure screen captured)"
            break
        sig2, act2 = signature(root)
        if sig2 in visited:
            # Already captured: do not re-screenshot, just go back.
            back()
            time.sleep(1)
            continue
        if depth + 1 > MAX_DEPTH:
            back()
            time.sleep(1)
            continue
        capture_screen(root, sig2, act2, depth + 1)
        summary["max_depth_reached"] = max(summary["max_depth_reached"], depth + 1)
        stack.append((sig2, clickables(root), 0, depth + 1))

    # Stop screenrecord and pull it.
    try:
        pid = adb("shell", "pidof", "screenrecord").strip()
        if pid:
            adb("shell", "kill", "-2", pid)
            time.sleep(3)
    except Exception as e:
        log("screenrecord stop:", e)
    subprocess.run(["adb", "pull", "/sdcard/crawl.mp4", os.path.join(OUT, "crawl.mp4")],
                   capture_output=True, timeout=120)
    finish()


def finish():
    # Write inventory + summary.
    with open(os.path.join(OUT, "inventory.json"), "w") as f:
        json.dump(inventory, f, indent=1)
    lines = ["# KineCut mod — screen inventory", "",
             f"Screens: {summary['screens']}  |  Screenshots: {summary['screenshots']}  |  "
             f"Taps: {summary['taps']}  |  Relaunches: {summary['relaunches']}",
             f"Play Store redirect: {summary['play_store_redirect']}  |  "
             f"License error: {summary['license_error']}",
             ""]
    for e in inventory:
        cont = f" (scroll continuation of screen {e['scroll_of']})" if e["scroll_of"] else ""
        lines.append(f"{e['id']}. `{e['file']}` — {e['activity']}{cont}")
    with open(os.path.join(OUT, "inventory.md"), "w") as f:
        f.write("\n".join(lines) + "\n")
    with open(os.path.join(OUT, "summary.json"), "w") as f:
        json.dump(summary, f, indent=1)
    log("DONE:", json.dumps(summary))
    if summary["play_store_redirect"] or summary["license_error"]:
        sys.exit(2)


if __name__ == "__main__":
    main()
