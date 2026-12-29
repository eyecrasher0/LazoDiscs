#!/usr/bin/env python3
"""Run the integration fixture on a disposable, loopback-only Paper server."""

import argparse
import hashlib
import http.server
import io
import json
import math
import os
from pathlib import Path
import shutil
import socket
import struct
import subprocess
import tempfile
import threading
import time
import urllib.request
import wave

MODULE = Path(__file__).resolve().parents[1]
TARGETS = json.loads((MODULE.parent / 'targets.json').read_text())
TEST_SIGNED_TOKEN = b"lazodiscs-fixture-signed-token"
VOICE_BETA_263 = (
    "https://cdn.modrinth.com/data/1bZhdhsH/versions/IYnBidxv/PlasmoVoice-Paper-2.2.0-beta.4.jar",
    "6c61d3a96c63db6bb889a87086d7d9bb9bbe11c02e9091e5546160009f717d0d54dfcaf3de36ffbcc14bfdb0642178c56af9dc502817192a86023f334410fcb6",
)


def download(url, destination, algorithm, digest):
    if destination.exists() and hashlib.new(algorithm, destination.read_bytes()).hexdigest() == digest:
        return
    request = urllib.request.Request(url, headers={"User-Agent": "LazoDiscs-integration/1.0 (https://github.com/eyecrasher0/LazoDiscs)"})
    with urllib.request.urlopen(request, timeout=90) as response:
        data = response.read()
    if hashlib.new(algorithm, data).hexdigest() != digest:
        raise RuntimeError(f"Checksum mismatch for {url}")
    destination.parent.mkdir(parents=True, exist_ok=True)
    # A digest-named cache can be shared by simultaneous server targets.
    with tempfile.NamedTemporaryFile(dir=destination.parent, prefix=destination.name + ".", delete=False) as stream:
        temporary = Path(stream.name)
        stream.write(data)
    try:
        temporary.replace(destination)
    finally:
        temporary.unlink(missing_ok=True)


def wav_fixture(seconds=3):
    stream = io.BytesIO()
    with wave.open(stream, "wb") as audio:
        audio.setnchannels(2)
        audio.setsampwidth(2)
        audio.setframerate(48000)
        audio.writeframes(b"".join(struct.pack("<hh", sample, sample) for sample in
                                  (int(math.sin(i * 2 * math.pi * 440 / 48000) * 2000) for i in range(48000 * seconds))))
    return stream.getvalue()


class AudioFixture(http.server.BaseHTTPRequestHandler):
    audio = wav_fixture()
    long_audio = wav_fixture(15)
    shutdown_request = None
    controls = None

    def do_GET(self):
        if self.path == "/slow.wav?phase=shutdown" and self.shutdown_request is not None:
            self.shutdown_request.touch()
        self.path = self.path.split("?", 1)[0]
        phase = {"/held-cancel.wav": "cancel", "/held-shutdown.wav": "shutdown"}.get(self.path)
        if phase is not None and self.controls is not None:
            (self.controls / (phase + "-started")).touch()
            deadline = time.monotonic() + 30
            while not (self.controls / (phase + "-release")).exists():
                if time.monotonic() >= deadline:
                    self.send_error(504)
                    return
                time.sleep(.01)
        if self.path == "/missing.wav":
            # Keep the loading state observable even when a local 404 is extremely fast.
            time.sleep(0.5)
        if self.path == "/slow.wav":
            time.sleep(4)
        if self.path == "/stall.wav":
            time.sleep(20)
        if self.path not in ("/test.wav", "/long.wav", "/slow.wav", "/stall.wav", "/held-cancel.wav", "/held-shutdown.wav"):
            self.send_error(404)
            return
        data = self.long_audio if self.path == "/long.wav" else self.audio
        try:
            self.send_response(200)
            self.send_header("Content-Type", "audio/wav")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)
        except (BrokenPipeError, ConnectionResetError):
            # A retired/disabled client's connection may already be closed.
            pass
        finally:
            if phase is not None and self.controls is not None:
                (self.controls / (phase + "-returned")).touch()

    def log_message(self, *_):
        pass


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--minecraft", choices=TARGETS, default="26.3")
    parser.add_argument("--java", default=str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java")
    parser.add_argument("--work-dir", type=Path, default=None)
    parser.add_argument("--output-root", type=Path, help="External build-matrix output root")
    parser.add_argument("--plasmo", choices=("stable", "beta"), default="stable")
    parser.add_argument("--server-jar", type=Path, help="Test a Paper fork such as Purpur instead of the pinned Paper build")
    args = parser.parse_args()
    if args.plasmo == "beta" and args.minecraft != "26.3":
        parser.error("--plasmo beta supports only Minecraft 26.3")
    harness_hash = hashlib.sha256(Path(__file__).read_bytes()).hexdigest()
    target = TARGETS[args.minecraft]
    cache = (args.work_dir or MODULE / "build" / args.minecraft / "integration").resolve()
    cache.mkdir(parents=True, exist_ok=True)
    if args.server_jar:
        server_digest = hashlib.sha256(args.server_jar.read_bytes()).hexdigest()
        shutil.copy2(args.server_jar, cache / "paper.jar")
    else:
        server_digest = target["download"]["checksums"]["sha256"]
        download(target["download"]["url"], cache / "paper.jar", "sha256", server_digest)
    if args.plasmo == "beta":
        url, digest = VOICE_BETA_263
    else:
        voice = next(row["voice"] for row in json.loads((MODULE.parents[1] / "compatibility.json").read_text())["entries"]
                     if row["platform"] == "paper" and row["minecraft"] == args.minecraft)
        url, digest = voice["url"], voice["sha512"]
    download(url, cache / f"pv-{args.plasmo}.jar", "sha512", digest)
    directory = args.output_root.resolve() / "paper" / args.minecraft if args.output_root else MODULE / "build" / args.minecraft
    release = directory / f"libs/lazodiscs-paper-1.0.11+{args.minecraft}.jar"
    fixture = directory / "libs/lazodiscs-paper-integration.jar"
    if not release.is_file() or not fixture.is_file():
        raise RuntimeError("Run ./gradlew build integrationPlugin first")
    run = Path(tempfile.mkdtemp(prefix=f"run-{args.plasmo}-", dir=cache))
    plugins = run / "plugins"
    (plugins / "LazoDiscs").mkdir(parents=True)
    (plugins / "PlasmoVoice").mkdir()
    for source, name in ((release, "LazoDiscs.jar"), (fixture, "LazoDiscsIntegration.jar"), (cache / f"pv-{args.plasmo}.jar", "PlasmoVoice.jar")):
        shutil.copy2(source, plugins / name)
    tested_hash = hashlib.sha256((plugins / "LazoDiscs.jar").read_bytes()).hexdigest()
    fixture_hash = hashlib.sha256((plugins / "LazoDiscsIntegration.jar").read_bytes()).hexdigest()
    voice_hash = hashlib.sha512((plugins / "PlasmoVoice.jar").read_bytes()).hexdigest()
    shutil.copy2(cache / "paper.jar", run / "paper.jar")
    server_hash = hashlib.sha256((run / "paper.jar").read_bytes()).hexdigest()
    if server_hash != server_digest or voice_hash != digest:
        raise RuntimeError("Staged runtime JAR failed its pinned checksum")
    # Reuse Paper's downloaded vanilla server and libraries, never its worlds/configuration.
    for name in ("cache", "libraries", "versions"):
        if (cache / name).exists():
            (run / name).symlink_to(cache / name, target_is_directory=True)
    with socket.socket() as available:
        available.bind(("127.0.0.1", 0))
        port = available.getsockname()[1]
    (run / "eula.txt").write_text("eula=true\n")
    generator = json.dumps({"layers": [{"block": "minecraft:bedrock", "height": 1}, {"block": "minecraft:dirt", "height": 2},
                                       {"block": "minecraft:grass_block", "height": 1}], "biome": "minecraft:plains"}, separators=(",", ":"))
    (run / "server.properties").write_text(
        f"server-ip=127.0.0.1\nserver-port={port}\nonline-mode=false\nenforce-secure-profile=false\n"
        f"level-type=minecraft:flat\ngenerator-settings={generator}\ngenerate-structures=false\nview-distance=3\nsimulation-distance=3\n"
        "spawn-protection=0\nmax-players=4\npause-when-empty-seconds=-1\n"
    )
    config = (MODULE / "src/main/resources/config.yml").read_text().replace("allowHttp: false", "allowHttp: true")
    staged_config = plugins / "LazoDiscs/config.yml"
    staged_config.write_text(config)
    config_hash = hashlib.sha256(staged_config.read_bytes()).hexdigest()
    (plugins / "PlasmoVoice/config.toml").write_text('[host]\nip = "127.0.0.1"\nport = 0\n')
    AudioFixture.shutdown_request = run / "shutdown-requested"
    http_server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), AudioFixture)
    threading.Thread(target=http_server.serve_forever, daemon=True).start()
    result = run / "result.json"
    command = [args.java, "-Xms512M", "-Xmx1536M", "-Dterminal.jline=false", "-Dterminal.ansi=false",
               f"-Dlazodiscs.testAudioUrl=http://127.0.0.1:{http_server.server_port}/test.wav",
               f"-Dlazodiscs.testResult={result}", f"-Dlazodiscs.testShutdownRequest={AudioFixture.shutdown_request}", "-jar", "paper.jar", "--nogui"]
    print(f"Running Paper {args.minecraft} + Plasmo {args.plasmo}; log: {run / 'console.log'}", flush=True)
    try:
        with (run / "console.log").open("w") as log:
            server = subprocess.Popen(command, cwd=run, stdout=log, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL)
            try:
                code = server.wait(timeout=240)
            except subprocess.TimeoutExpired:
                server.terminate()
                try:
                    server.wait(timeout=20)
                except subprocess.TimeoutExpired:
                    server.kill()
                    server.wait()
                raise RuntimeError(f"Integration timed out; inspect {run / 'console.log'}")
        for name in ("cache", "libraries", "versions"):
            if not (cache / name).exists() and (run / name).is_dir() and not (run / name).is_symlink():
                shutil.copytree(run / name, cache / name)
        if code != 0 or not result.exists():
            raise RuntimeError(f"Paper exited {code} without a test result; inspect {run / 'console.log'}")
        report = json.loads(result.read_text())
        console = (run / "console.log").read_bytes()
        if TEST_SIGNED_TOKEN in console:
            raise AssertionError("Playback disclosed the fixture's signed URL token to the console")
        if hashlib.sha256(release.read_bytes()).hexdigest() != tested_hash:
            raise RuntimeError("Release JAR changed while its copied test instance was running")
        if hashlib.sha256(fixture.read_bytes()).hexdigest() != fixture_hash or hashlib.sha256(Path(__file__).read_bytes()).hexdigest() != harness_hash:
            raise RuntimeError("Fixture/verifier changed during integration; rerun")
        report.update(fixture_sha256=fixture_hash, harness_sha256=harness_hash, server_sha256=server_hash, config_sha256=config_hash,
                      voice_sha512=voice_hash, console_sha256=hashlib.sha256(console).hexdigest(), paper=args.server_jar.name if args.server_jar else f"{args.minecraft}-{target['build']}", plasmo=args.plasmo, log=str(run / "console.log"), jar_sha256=tested_hash)
        (cache / f"result-{args.plasmo}.json").write_text(json.dumps(report, indent=2) + "\n")
        print(json.dumps(report, indent=2))
        if report["failure"] is not None:
            raise SystemExit(1)
    finally:
        http_server.shutdown()
        http_server.server_close()


if __name__ == "__main__":
    main()
