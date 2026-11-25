#!/usr/bin/env python3
"""Real-process test: restart, uninstall and reinstall the mod on one world.

Runs the built jar on a real Fabric server, then the same world on an unmodified
vanilla server, then on Fabric again. Also compares block state ids with vanilla's.

  ./gradlew build runGameTest && python3 scripts/world_test.py [--client]

--client also runs the real client, including on the vanilla server (needs a display or xvfb-run).

Downloads the server files into build/world-test. Running it accepts the Minecraft EULA.
"""
import glob, json, os, re, shutil, socket, struct, subprocess, sys, threading, time, urllib.request, zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DIR = ROOT / "build/world-test"
PROPS = dict(re.findall(r"^(\w+)=(.*)$", (ROOT / "gradle.properties").read_text(), re.M))
MC, LOADER, API = PROPS["minecraft_version"], PROPS["loader_version"], PROPS["fabric_api_version"]
failures = []


def fetch(url, path):
    if not path.exists():
        path.parent.mkdir(parents=True, exist_ok=True)
        request = urllib.request.Request(url, headers={"User-Agent": "world-test"})
        path.write_bytes(urllib.request.urlopen(request).read())
    return path


def version_protocol(jar):
    import zipfile
    return json.loads(zipfile.ZipFile(jar).read("version.json"))["protocol_version"]


def check(ok, what):
    print(("  ok    " if ok else "  FAIL  ") + what, flush=True)
    if not ok:
        failures.append(what)


class Server:
    def __init__(self, jar, name):
        print(f"== {name}", flush=True)
        self.lines = []
        self.process = subprocess.Popen(["java", "-Xmx2G", "-jar", str(jar), "nogui"], cwd=DIR / "server", text=True,
                                        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        threading.Thread(target=self._read, daemon=True).start()
        self.wait("Done (", 180)

    def _read(self):
        for line in self.process.stdout:
            self.lines.append(line.rstrip())

    def wait(self, text, timeout=30):
        end = time.time() + timeout
        while time.time() < end:
            if any(text in l for l in self.lines):
                return True
            if self.process.poll() is not None:
                break
            time.sleep(0.1)
        raise SystemExit(f"never saw {text!r}:\n" + "\n".join(self.lines[-40:]))

    def run(self, *commands):
        for c in commands:
            self.process.stdin.write(c + "\n")
        self.process.stdin.flush()

    def test(self, condition):
        token = f"tok{time.time_ns()}"
        self.run(f"execute if block {condition} run say {token}yes", f"say {token}end")
        self.wait(token + "end")
        return any(token + "yes" in l for l in self.lines)

    def stop(self):
        self.run("stop")
        self.process.wait(60)
        time.sleep(0.5)
        bad = [l for l in self.lines if re.search(r"ERROR|FATAL|Exception|Unknown property|Skipping|Recoverable", l)
               and "No key layers" not in l]  # vanilla prints that one for every new flat world
        check(not bad, "clean log" + "".join("\n          " + l for l in bad[:5]))


def join_without_mods(port, protocol):
    """Joins like a vanilla client and returns the reason the server gives for a disconnect, if any."""
    def varint(n):
        out = b""
        while True:
            out += bytes([n & 127 | (128 if n > 127 else 0)])
            n >>= 7
            if not n:
                return out

    def string(t):
        return varint(len(t.encode())) + t.encode()

    sock = socket.create_connection(("localhost", port), timeout=10)
    stream = sock.makefile("rb")
    compressed = False

    def read_varint(f):
        n = shift = 0
        while True:
            b = f.read(1)
            if not b:
                raise EOFError
            n |= (b[0] & 127) << shift
            shift += 7
            if b[0] < 128:
                return n

    def send(packet, data=b""):
        body = varint(packet) + data
        if compressed:
            body = varint(0) + body
        sock.sendall(varint(len(body)) + body)

    def receive():
        import io
        body = io.BytesIO(stream.read(read_varint(stream)))
        if compressed and read_varint(body):
            body = io.BytesIO(zlib.decompress(body.read()))
        return read_varint(body), body

    send(0, varint(protocol) + string("localhost") + struct.pack(">H", port) + varint(2))
    send(0, string("Vanilla") + b"\1" * 16)
    configuring = False
    try:
        while True:
            packet, data = receive()
            if not configuring and packet == 3:
                read_varint(data)
                compressed = True
            elif not configuring and packet == 2:
                send(3)
                configuring = True
                send(2, string("minecraft:brand") + string("vanilla"))
            elif not configuring:
                return None if packet == 4 else data.read().decode("utf8", "replace")
            elif packet == 5:  # ping
                send(5, data.read(4))
            elif packet == 2:
                return data.read().decode("utf8", "replace")
            elif packet == 15:
                return None  # vanilla configuration started: we were let in
    except (EOFError, TimeoutError, OSError) as e:
        return f"(connection lost: {e!r})"


# Where each test block is, how it's created, and how to recognise it without the mod.
PLANTS = [
    ("0 -60 0", "poppy[offset=false]", "poppy"),
    ("1 -60 0", "poppy[offset=true]", "poppy"),
    ("2 -60 0", "lilac[half=lower,offset=false]", "lilac[half=lower]"),
    ("2 -59 0", "lilac[half=upper,offset=false]", "lilac[half=upper]"),
    ("3 -60 0", "bamboo[age=1,leaves=small,stage=1,offset=false]", "bamboo[age=1,leaves=small,stage=1]"),
    ("4 -60 0", "pointed_dripstone[vertical_direction=up,offset=false]", "pointed_dripstone[vertical_direction=up]"),
    ("5 -60 0", "short_grass[offset=false]", "short_grass"),
    ("6 -60 0", "small_dripleaf[half=lower,facing=east,offset=false]", "small_dripleaf[half=lower,facing=east]"),
    ("7 -60 0", "mangrove_propagule[age=4,offset=false]", "mangrove_propagule[age=4]"),
]
FAR = ("1000 -60 1000", "dandelion[offset=false]", "dandelion")
OTHERS = [(f"{x} -60 5", b) for x, b in enumerate(["oak_stairs[facing=east]", "chest[facing=west]", "sulfur_block", "bamboo_planks"])]


def client_test(vanilla):
    """The real client with the mod, on a vanilla server among others."""
    shutil.rmtree(DIR / "server/world")
    s = Server(vanilla, "client tests")
    s.run("forceload add -16 -16 15 15")
    time.sleep(3)
    s.run("fill -3 99 -3 3 99 5 grass_block", "setworldspawn 0 100 0",
          "gamerule respawn_radius 0", "defaultgamemode creative")
    for x, block in enumerate(["chest", "bamboo_planks", "dripstone_block", "spruce_stairs"]):
        s.run(f"setblock {x - 2} 100 5 {block}")
    stopped = threading.Event()

    def equip():
        while not stopped.wait(1):
            s.run("item replace entity @a weapon.mainhand with poppy 64", "tp @a 0.5 100 0.5")
    threading.Thread(target=equip, daemon=True).start()
    command = ["./gradlew", "runClientGameTest", "--console=plain", "-PvanillaServer=localhost:25599"]
    if not os.environ.get("DISPLAY"):
        command = ["xvfb-run", "-a"] + command
    result = subprocess.run(command, cwd=ROOT, text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    stopped.set()
    (DIR / "client.log").write_text(result.stdout)
    for l in result.stdout.splitlines():
        if "[client test]" in l or "AssertionError" in l:
            print("  " + l)
    check(result.returncode == 0, "client test (log: build/world-test/client.log)")
    s.run("stop")
    s.process.wait(60)


def main():
    fabric = fetch(f"https://meta.fabricmc.net/v2/versions/loader/{MC}/{LOADER}/1.1.1/server/jar", DIR / "fabric-server.jar")
    api = fetch(f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{API}/fabric-api-{API}.jar", DIR / f"fabric-api-{API}.jar")
    manifest = json.loads(urllib.request.urlopen("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").read())
    version = json.loads(urllib.request.urlopen(next(v["url"] for v in manifest["versions"] if v["id"] == MC)).read())
    vanilla = fetch(version["downloads"]["server"]["url"], DIR / "vanilla-server.jar")
    mod = next(Path(p) for p in glob.glob(str(ROOT / "build/libs/*.jar")) if "sources" not in p)

    server = DIR / "server"
    shutil.rmtree(server, ignore_errors=True)
    (server / "mods").mkdir(parents=True)
    shutil.copy(api, server / "mods")
    shutil.copy(mod, server / "mods")
    (server / "eula.txt").write_text("eula=true\n")
    (server / "server.properties").write_text(
        "online-mode=false\nwhite-list=false\nenforce-whitelist=false\nlevel-type=flat\nserver-port=25599\nspawn-monsters=false\nview-distance=4\ngenerate-structures=false\n")

    s = Server(fabric, "with mod: place plants")
    s.run("forceload add 0 0", "forceload add 1000 1000", "gamerule random_tick_speed 0")
    time.sleep(2)
    s.run("setblock 2 -61 0 grass_block", "setblock 4 -61 0 stone", "setblock 6 -61 0 clay")
    for pos, state, _ in PLANTS + [FAR]:
        s.run(f"setblock {pos} {state} strict")
    s.run("setblock 6 -59 0 small_dripleaf[half=upper,facing=east,offset=false] strict")
    for pos, state in OTHERS:
        s.run(f"setblock {pos} {state}")
    for pos, state, _ in PLANTS + [FAR]:
        check(s.test(f"{pos} {state}"), f"placed {state}")
    s.run("forceload remove 1000 1000")
    time.sleep(1)
    s.stop()

    s = Server(fabric, "with mod: after a restart")
    s.run("forceload add 1000 1000")
    time.sleep(2)
    for pos, state, _ in PLANTS + [FAR]:
        check(s.test(f"{pos} {state}"), f"still {state}")
    reason = join_without_mods(25599, version_protocol(vanilla))
    check(reason and "Centered Plants" in reason, f"client without the mod gets a readable reason: {reason!r}")
    s.run("forceload remove 1000 1000")
    time.sleep(1)
    s.stop()

    s = Server(vanilla, "mod removed: plain vanilla server")
    time.sleep(2)
    for pos, _, plain in PLANTS:
        check(s.test(f"{pos} {plain}"), f"plant still there: {plain}")
    for pos, state in OTHERS:
        check(s.test(f"{pos} {state}"), f"unrelated block untouched: {state}")
    s.run("setblock 9 -60 9 stone")  # makes vanilla rewrite this chunk
    time.sleep(1)
    s.stop()

    s = Server(fabric, "mod added back")
    s.run("forceload add 1000 1000")
    time.sleep(2)
    for pos, state, plain in PLANTS:
        check(s.test(f"{pos} {plain}"), f"plant still there: {plain}")
    check(s.test("0 -60 0 poppy[offset=true]"), "chunk rewritten without the mod: back to vanilla offset")
    check(s.test(f"{FAR[0]} {FAR[1]}"), "chunk never loaded without the mod: still centered")
    s.stop()

    if "--client" in sys.argv:
        client_test(vanilla)

    print("== block state ids vs vanilla data report")
    subprocess.run(["java", "-DbundlerMainClass=net.minecraft.data.Main", "-jar", str(vanilla), "--reports", "--output", str(DIR / "v")],
                   cwd=DIR, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=True)
    ids = ROOT / "build/centeredplants-ids.txt"
    if not ids.exists():
        print("  skipped: run ./gradlew runGameTest first")
    else:
        ours = {}
        for line in ids.read_text().splitlines():
            number, state = line.split(" ", 1)
            ours[state] = int(number)
        wrong = total = 0
        for block, data in json.loads((DIR / "v/reports/blocks.json").read_text()).items():
            for st in data["states"]:
                total += 1
                props = ",".join(f"{k}={v}" for k, v in sorted(st.get("properties", {}).items()))
                wrong += ours.get(f"{block}[{props}]") != st["id"]
        check(wrong == 0, f"{total - wrong} of {total} vanilla ids identical")
    print("FAILED: " + ", ".join(failures) if failures else "ALL GOOD")
    sys.exit(bool(failures))


main()
