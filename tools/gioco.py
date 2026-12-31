"""The game itself, for the tests (phase 33): started on a desktop of its own that nobody sees, and told what to do while it is on.

    python tools/gioco.py avvia [--mondo <save>] [--parti City,Town] [--processori 6] [--memoria 4] [--ferma-se "<command>"]
    python tools/gioco.py fai "vai -500 ~ 200 90 0; pronto; foto corso"      (or: fai -f file)
    python tools/gioco.py fine

With --rilascio before the word (python tools/gioco.py --rilascio avvia ...) it is the mod as who downloads it has it: the official client, Fabric Loader, the arguments of the launcher, and in
the folder «mods» two files, the jar in build/libs and Fabric API; --con <jar> adds another. It lives in run/prova-jar.

«avvia» stays until the game closes; it needs the classes (gradlew clientClasses) and the file that «gradlew runAutotestCity» leaves in build/loom-cache/argFiles. Without --parti the whole
scenario runs, then the game waits for lines; with --parti "" it only waits. --ferma-se: a command asked every fifteen seconds; when it fails the game is told to close.
«fai» adds lines and waits until they are done; it prints what the game has said meanwhile. The lines are done by Regia.java:

    vai x y z [yaw pitch]     y: a number, ~ on foot on the ground, ~20 in the air above it       guarda x y z x2 y2 z2    the eyes there, looking there
    vista <id>                where a photograph was taken (data/trapani_mafia/viste)              cmd <command>            as the player, without the bar
    pronto [seconds]          until the city around is there and drawn                             attendi <ticks>          foto <name>     hud si|no
    fps <seconds>             frames, ticks, memory          chi <blocks> [how many]    who is near          dove     blocco x y z
    schermo                   the screen that is open and its buttons      premi <words>      clic x y [button]      scrivi <words>      batti <key>      chiudi
    tasto <key.name> [ticks]  distanza <chunks>              parte <Name>               the steps of a part of the scenario                fine
    presso <regex> [far] [high]   before the nearest creature of that kind or name, with nothing in between      cosa <regex> [far] [high]   the same for what is put up in the streets
"""
import argparse
import ctypes
import json
import os
import re
import shutil
import subprocess
import sys
import time
from ctypes import wintypes
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RUN = ROOT / "run" / "autotest-city"
LINES, LOG = RUN / "regia.txt", RUN / "logs" / "latest.log"
DESKTOP = "trapani_prova"
OPTIONS = """onboardAccessibility:false
tutorialStep:none
renderDistance:10
simulationDistance:6
guiScale:2
maxFps:30
enableVsync:false
inactivityFpsLimit:"minimized"
pauseOnLostFocus:false
fullscreen:false
lang:it_it
soundCategory_master:0.0
"""


class Startup(ctypes.Structure):
    _fields_ = [("cb", wintypes.DWORD), ("r1", wintypes.LPWSTR), ("desktop", wintypes.LPWSTR), ("title", wintypes.LPWSTR)] + [(f"n{k}", wintypes.DWORD) for k in range(8)] + [
        ("show", wintypes.WORD), ("cb2", wintypes.WORD), ("r2", ctypes.c_void_p), ("i", wintypes.HANDLE), ("o", wintypes.HANDLE), ("e", wintypes.HANDLE)]


class Process(ctypes.Structure):
    _fields_ = [("process", wintypes.HANDLE), ("thread", wintypes.HANDLE), ("pid", wintypes.DWORD), ("tid", wintypes.DWORD)]


def java():
    """The Java of the project: the one Gradle has downloaded, or the one of JAVA_HOME."""
    found = sorted((Path.home() / ".gradle" / "jdks").glob("*25*/bin/java.exe"))
    return found[-1] if found else Path(os.environ["JAVA_HOME"]) / "bin" / "java.exe"


def command(a):
    args = ROOT / "build" / "loom-cache" / "argFiles" / "runAutotestCity"
    cache = str(ROOT / ".gradle" / "loom-cache" / "launch.cfg").replace(" ", "@@0020")
    line = [java(), f"-Xmx{a.memoria}G", f"-XX:ActiveProcessorCount={a.processori}", f"-Dfabric.dli.config={cache}", "-Dfabric.dli.env=client",
            "-Dfabric.dli.main=net.fabricmc.loader.impl.launch.knot.KnotClient", "-Dtrapani.autotest=city", f"-Dtrapani.autotest.regia={LINES}", "-Xlog:gc:file=logs/gc.txt:time,uptime"]
    if a.parti is not None:
        line.append(f"-Dtrapani.autotest.parti={a.parti}")
    if a.mondo:
        line.append(f"-Dtrapani.autotest.mondo={a.mondo}")
    line += [f"-D{d}" for d in a.d]
    line += [f"@{args}", "-XX:StackShadowPages=32", "--sun-misc-unsafe-memory-access=allow", "--enable-native-access=ALL-UNNAMED", "-Dfile.encoding=UTF-8", "-Duser.country=IT", "-Duser.language=it",
             f"-Dorg.lwjgl.system.SharedLibraryExtractPath={ROOT / '.gradle' / 'natives-city'}", "net.fabricmc.devlaunchinjector.Main", "--width", str(a.largo), "--height", str(a.alto), "--username", "TrapaniQA"]
    return subprocess.list2cmdline([str(x) for x in line])


def rilascio(a):
    """The command of the launcher, with what a player has: nothing of the project is on the class path."""
    loom = Path.home() / ".gradle" / "caches" / "fabric-loom"
    version = re.search(r"^minecraft_version\s*=\s*(\S+)", (ROOT / "gradle.properties").read_text(encoding="utf-8"), re.M)[1]
    ours = re.search(r"^mod_version\s*=\s*(\S+)", (ROOT / "gradle.properties").read_text(encoding="utf-8"), re.M)[1]
    dev = (ROOT / "build" / "loom-cache" / "argFiles" / "runAutotestCity").read_text(encoding="utf-8").split("\n", 1)[1].replace('"', "").strip().split(";")
    api = next(p for p in dev if re.search(r"[\\/]fabric-api-[^\\/]*\.jar$", p))
    not_there = re.compile(r"net\.fabricmc\.fabric-api|[\\/](dev-launch-injector|fabric-log4j-util|mixinextras-fabric|minecraft-clientOnly|minecraft-common)-[^\\/]*$")
    libraries = [p for p in dev if p.endswith(".jar") and not p.startswith(str(ROOT)) and not not_there.search(p)] + [str(loom / version / "minecraft-client.jar")]
    mods = RUN / "mods"
    shutil.rmtree(mods, ignore_errors=True)
    mods.mkdir(parents=True)
    for jar in [ROOT / "build" / "libs" / f"trapani-mafia-{ours}.jar", Path(api)] + [Path(x) for x in a.con]:
        shutil.copy2(jar, mods / jar.name)
    arguments = json.loads((loom / version / "mojang_minecraft_info.json").read_text(encoding="utf-8"))["arguments"]
    line = [java()]
    for part in arguments["jvm"] + arguments["default-user-jvm"]:
        rules = part.get("rules", []) if isinstance(part, dict) else []
        if any(r["os"].get("arch") == "x86" or "max" in r["os"].get("versionRange", {}) for r in rules) or rules and all(r["os"].get("name") != "windows" for r in rules):
            continue
        value = part if isinstance(part, str) else part["value"]
        line += [value] if isinstance(value, str) else value
    if a.memoria != 4:  # another machine: the launcher gives a quarter of the memory, and four gigabytes at the most
        line = [x for x in line if not str(x).startswith(("-XX:ErgoHeapSizeLimit", "-XX:MaxRAMPercentage"))] + [f"-Xmx{a.memoria}G"]
    said = {"natives_directory": str(RUN / "natives"), "launcher_name": "prova", "launcher_version": "1", "classpath": ";".join(libraries)}
    line = [re.sub(r"\$\{(\w+)\}", lambda m: said[m[1]], str(x)) for x in line]
    config = (ROOT / ".gradle" / "loom-cache" / "launch.cfg").read_text(encoding="utf-8")
    index, assets = (re.search(rf"^\t--{k}\n\t(.*)$", config, re.M)[1] for k in ("assetIndex", "assetsDir"))
    line += [f"-XX:ActiveProcessorCount={a.processori}", "-Dtrapani.autotest=city", f"-Dtrapani.autotest.regia={LINES}", f"-Dtrapani.autotest.parti={a.parti or ''}"]
    if a.mondo:
        line.append(f"-Dtrapani.autotest.mondo={a.mondo}")
    line += ["net.fabricmc.loader.impl.launch.knot.KnotClient", "--version", version, "--accessToken", "0", "--assetIndex", index, "--assetsDir", assets, "--gameDir", str(RUN), "--width", str(a.largo),
             "--height", str(a.alto), "--username", "TrapaniQA"]
    (RUN / "comando.txt").write_text("\n".join(line[1:]), encoding="utf-8")
    # too long for a command line of Windows: Java reads it from a file
    (RUN / "java.args").write_text("\n".join('"' + x.replace("\\", "\\\\") + '"' for x in line[1:]), encoding="utf-8")
    return subprocess.list2cmdline([str(line[0]), f"@{RUN / 'java.args'}"])


def avvia(a):
    user32, kernel32 = ctypes.WinDLL("user32", use_last_error=True), ctypes.WinDLL("kernel32", use_last_error=True)
    user32.CreateDesktopW.restype = wintypes.HANDLE
    user32.CreateDesktopW.argtypes = [wintypes.LPCWSTR, wintypes.LPCWSTR, ctypes.c_void_p, wintypes.DWORD, wintypes.DWORD, ctypes.c_void_p]
    user32.CloseDesktop.argtypes = kernel32.CloseHandle.argtypes = [wintypes.HANDLE]
    kernel32.WaitForSingleObject.argtypes = [wintypes.HANDLE, wintypes.DWORD]
    kernel32.GetExitCodeProcess.argtypes = [wintypes.HANDLE, ctypes.POINTER(wintypes.DWORD)]
    RUN.mkdir(parents=True, exist_ok=True)
    (RUN / "options.txt").write_text(OPTIONS, encoding="utf-8")
    LINES.write_text("", encoding="utf-8")
    LOG.unlink(missing_ok=True)
    if not a.tieni:  # the options of the mod as they are for who starts today
        for f in (RUN / "config").glob("trapani*"):
            f.unlink()
    desk = user32.CreateDesktopW(DESKTOP, None, None, 0, 0x10000000, None)  # GENERIC_ALL
    if not desk:
        sys.exit("no hidden desktop: the game is not started on the one in use")
    start, made = Startup(desktop=DESKTOP), Process()
    start.cb = ctypes.sizeof(start)
    if not kernel32.CreateProcessW(None, ctypes.create_unicode_buffer(rilascio(a) if a.rilascio else command(a)), None, None, False, 0x08000000, None, str(RUN), ctypes.byref(start), ctypes.byref(made)):
        sys.exit(f"the game did not start: error {ctypes.get_last_error()}")
    print("game", made.pid, flush=True)
    asked = time.time()
    while kernel32.WaitForSingleObject(made.process, 500) != 0:
        if a.ferma_se and time.time() - asked > 15:
            asked = time.time()
            if subprocess.run(a.ferma_se, shell=True, capture_output=True).returncode == 1:
                print("told to close: the computer is needed", flush=True)
                with LINES.open("a", encoding="utf-8") as f:
                    f.write("fine\n")
    code = wintypes.DWORD()
    kernel32.GetExitCodeProcess(made.process, ctypes.byref(code))
    user32.CloseDesktop(desk)
    print("closed", code.value)


SAID = re.compile(r"\[REGIA\]|\[TRAPANI-AUTOTEST\]|/ERROR\]|/WARN\]|\[CHAT\]|Exception|^\s+at it\.trapanimafia")


def fai(a):
    text = Path(a.file).read_text(encoding="utf-8") if a.file else a.righe.replace("; ", "\n")
    sign = f"{time.time_ns() // 1000000:x}"
    said = len(LOG.read_text(encoding="utf-8", errors="replace").splitlines()) if LOG.exists() else 0
    with LINES.open("a", encoding="utf-8") as f:
        f.write(text.strip() + f"\nsegno {sign}\n")
    end, over = time.time() + a.attesa, False
    while time.time() < end and not over:
        time.sleep(0.5)
        new = LOG.read_text(encoding="utf-8", errors="replace").splitlines()[said:] if LOG.exists() else []
        over = any(f"segno {sign}" in line for line in new) or any("Stopping!" in line for line in new)
    for line in new:
        if SAID.search(line) and "segno " + sign not in line:
            print(re.sub(r"^\[[\d:]+\] \[[^\]]*/(\w+)\] (\([^)]*\) )?", lambda m: "" if m[1] == "INFO" else m[1] + " ", line)[:a.largo])
    if not over:
        print(f"... not finished in {a.attesa} s")


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--rilascio", action="store_true", help="the jar in build/libs as who downloads it has it, in run/prova-jar")
    sub = p.add_subparsers(dest="what", required=True)
    s = sub.add_parser("avvia")
    s.add_argument("--mondo")
    s.add_argument("--parti")
    s.add_argument("--processori", type=int, default=6)
    s.add_argument("--memoria", type=int, default=4)
    s.add_argument("--largo", type=int, default=1280)
    s.add_argument("--alto", type=int, default=720)
    s.add_argument("--ferma-se")
    s.add_argument("--con", action="append", default=[], help="with --rilascio: another jar for the folder «mods» (Sodium, Iris)")
    s.add_argument("--tieni", action="store_true", help="with the options of the mod left by the run before")
    s.add_argument("-d", action="append", default=[], help="a property for Java, name=value")
    s = sub.add_parser("fai")
    s.add_argument("righe", nargs="?")
    s.add_argument("-f", "--file")
    s.add_argument("--attesa", type=int, default=45)
    s.add_argument("--largo", type=int, default=400)
    sub.add_parser("fine")
    a = p.parse_args()
    if a.rilascio:
        global RUN, LINES, LOG
        RUN = ROOT / "run" / "prova-jar"
        LINES, LOG = RUN / "regia.txt", RUN / "logs" / "latest.log"
    if a.what == "fine":
        with LINES.open("a", encoding="utf-8") as f:
            f.write("fine\n")
    else:
        {"avvia": avvia, "fai": fai}[a.what](a)


if __name__ == "__main__":
    main()
