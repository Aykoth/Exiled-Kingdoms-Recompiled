"""python3 -B -m unittest discover -s setup/tests    Uses made-up files and a small FTP server on this PC."""
import pathlib
import io
import os
import shutil
import socket
import struct
import subprocess
import sys
import tarfile
import tempfile
import threading
import unittest
import zipfile
import zlib

sys.path.insert(0, str(pathlib.Path(__file__).parents[1]))
import console
import deck_file
import deck_install
import game_file


class Server(threading.Thread):
    """As much FTP as ftpsrv has, with its habits: 226 for DELE, and SELF."""
    def __init__(self, root, spoil=False):
        super().__init__(daemon=True)
        self.root, self.spoil, self.commands = root, spoil, []
        self.s = socket.create_server(("127.0.0.1", 0))
        self.port = self.s.getsockname()[1]
        self.start()

    def run(self):
        while True:
            try:
                c, _ = self.s.accept()
            except OSError:
                return
            threading.Thread(target=self.serve, args=(c,), daemon=True).start()

    def serve(self, c):
        say = lambda t: c.sendall((t + "\r\n").encode())
        local = lambda p: self.root / p.lstrip("/")
        say("220 hi")
        data = old = None
        for line in c.makefile("r"):
            cmd, _, arg = line.strip().partition(" ")
            self.commands.append(line.strip())
            if cmd in ("USER", "TYPE"):
                say("230 ok" if cmd == "USER" else "200 ok")
            elif cmd == "SELF":
                say("200 SELF disabled")
            elif cmd == "CWD":
                say("250 ok" if local(arg).is_dir() else "550 no")
            elif cmd in ("PASV", "EPSV"):
                data = socket.create_server(("127.0.0.1", 0))
                p = data.getsockname()[1]
                say(f"227 (127,0,0,1,{p >> 8},{p & 255})" if cmd == "PASV" else f"229 (|||{p}|)")
            elif cmd in ("LIST", "RETR", "STOR"):
                out = local(arg).open("wb") if cmd == "STOR" else None     # like the PS5: there at once, and can be deleted meanwhile
                say("150 go")
                d, _ = data.accept()
                try:
                    if cmd == "LIST":
                        for f in local(arg).iterdir():
                            d.sendall(f"{'d' if f.is_dir() else '-'}rwxrwxrwx 1 0 0 {f.stat().st_size} Dec 29 12:00 {f.name}\r\n".encode())
                    elif cmd == "RETR":
                        d.sendall(local(arg).read_bytes())
                    else:
                        while x := d.recv(1 << 16):
                            out.write(x)
                        if self.spoil:
                            out.truncate(out.tell() - 1)
                except OSError:
                    pass
                if out:
                    out.close()
                d.close()
                data.close()
                say("226 done")
            elif cmd == "MKD":
                local(arg).mkdir()
                say(f'257 "{arg}"')
            elif cmd == "RNFR":
                old = local(arg)
                say("350 ok")
            elif cmd == "RNTO":
                old.replace(local(arg))
                say("250 ok")
            elif cmd == "DELE":
                local(arg).unlink()
                say("226 File deleted")
            elif cmd == "QUIT":
                say("221 bye")
                return
            else:
                say("500 what")


class Tests(unittest.TestCase):
    def setUp(self):
        self.t = pathlib.Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.t)
        self.ps5 = self.t / "ps5"
        (self.ps5 / "data").mkdir(parents=True)
        self.game = self.t / "Exiled Kingdoms" / game_file.NAME
        self.game.parent.mkdir()
        content = {n: n.encode() * 9 for n in game_file.EDITIONS["Steam 1.3.1210"]}
        old = game_file.EDITIONS
        game_file.EDITIONS = {"Steam 1.3.1210": {n: (1, 1) for n in content}, "GOG 1.3.1175": {n: (zlib.crc32(b), len(b)) for n, b in content.items()}}
        self.addCleanup(setattr, game_file, "EDITIONS", old)
        with zipfile.ZipFile(self.game, "w") as z:
            for n, b in content.items():
                z.writestr(n, b)
            z.writestr("big", b"q" * 900000)

    def send(self, **k):
        server = Server(self.ps5, k.pop("spoil", False))
        self.addCleanup(server.s.close)
        with console.connect("127.0.0.1", server.port) as ftp:
            return server, console.send(ftp, self.game, **k)

    def test_check(self):
        game_file.check(game_file.locate(self.game.parent))
        b = self.game.read_bytes()
        for wrong in (b[:-30], b[:500000], b.replace(b"q" * 50, b"q" * 49 + b"x", 1), b"text"):
            self.game.write_bytes(wrong)
            with self.assertRaisesRegex(ValueError, "damaged"):
                game_file.check(self.game)
        with self.assertRaisesRegex(ValueError, "is not there"):
            game_file.locate(self.t)

    def test_other_version(self):
        n = "net/fdgames/UI/x.class"
        game_file.EDITIONS["GOG 1.3.1175"][n] = (1, 2)
        with self.assertRaisesRegex(ValueError, "different version"):
            game_file.check(self.game)

    def test_find_in_a_library_on_another_drive(self):
        steam, lib = self.t / "Steam", self.t / "lib"
        (steam / "steamapps").mkdir(parents=True)
        (steam / "steamapps/libraryfolders.vdf").write_text('"0" { "path"  "%s" }' % lib)
        self.assertIsNone(game_file.find([steam]))
        g = lib / "steamapps/common/Exiled Kingdoms"
        g.mkdir(parents=True)
        (g / game_file.NAME).write_text("x")
        self.assertEqual(game_file.find([steam]), g / game_file.NAME)
        (g / game_file.NAME).rename(g / "exiledkingdoms.jar")
        self.assertEqual(game_file.find([steam]), g / "exiledkingdoms.jar")
        self.assertEqual(game_file.locate(g), g / "exiledkingdoms.jar")

    def test_artwork_beside_the_game_and_replaced(self):
        self.send()
        self.game.write_bytes(b"first artwork")
        self.assertEqual(self.send(name=console.ART)[1], "sent")
        self.game.write_bytes(b"better artwork, longer")
        self.assertEqual(self.send(name=console.ART)[1], "sent")
        there = self.ps5 / "data/ek-java"
        self.assertEqual((there / console.ART).read_bytes(), b"better artwork, longer")
        self.assertEqual(sorted(p.name for p in there.iterdir()), sorted([console.ART, game_file.NAME]))

    def test_send_then_present(self):
        _, r = self.send()
        self.assertEqual(r, "sent")
        there = self.ps5 / "data/ek-java"
        self.assertEqual((there / game_file.NAME).read_bytes(), self.game.read_bytes())
        self.assertEqual([p.name for p in there.iterdir()], [game_file.NAME])
        s, r = self.send()
        self.assertEqual(r, "present")
        self.assertFalse([c for c in s.commands if c.startswith(("STOR", "DELE", "RN"))])

    def test_failure_keeps_the_old_file(self):
        there = self.ps5 / "data/ek-java"
        (there / "user").mkdir(parents=True)
        (there / "user/save").write_text("mine")
        (there / game_file.NAME).write_text("old")
        with self.assertRaisesRegex(OSError, "not the same"):
            self.send(spoil=True)
        with self.assertRaises(console.Stopped):
            self.send(stopped=lambda: True)
        self.assertEqual((there / game_file.NAME).read_text(), "old")
        self.assertEqual((there / "user/save").read_text(), "mine")
        self.assertEqual(sorted(p.name for p in there.iterdir()), [game_file.NAME, "user"])
        self.send()
        self.assertEqual((there / game_file.NAME).read_bytes(), self.game.read_bytes())

    def test_command_line_explains(self):
        import subprocess
        r = subprocess.run([sys.executable, "-B", str(pathlib.Path(console.__file__).with_name("setup.py")), "--send", "127.0.0.1", "--game", str(self.t)],
                           capture_output=True, text=True)
        self.assertEqual(r.returncode, 1)
        self.assertRegex(r.stderr, "^Failed: exiledkingdoms.exe is not there")


@unittest.skipUnless(sys.platform.startswith("linux"), "Linux only")
class DeckTests(unittest.TestCase):
    def setUp(self):
        self.t = pathlib.Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.t)
        home, here = self.t / "home", self.t / "here"
        home.mkdir()
        here.mkdir()
        for name, value in (("HERE", here), ("PACKAGE", here / "package.tar.gz"), ("ENTRY", home / "apps/x.desktop")):
            self.addCleanup(setattr, deck_install, name, getattr(deck_install, name))
            setattr(deck_install, name, value)
        for n in ("cover", "wide", "hero", "logo"):
            (here / f"{n}.png").write_bytes(n.encode())
        self.config = home / "config"
        self.config.mkdir()
        self.addCleanup(setattr, deck_install, "users", deck_install.users)
        deck_install.users = lambda: [self.config]
        self.package("one")

    def package(self, text):
        with tarfile.open(deck_install.PACKAGE, "w:gz") as t:
            for n in ("exiled-kingdoms.sh", "port.jar", "java/bin/java"):
                i = tarfile.TarInfo("Top/" + n)
                data = b"#!/bin/sh\n\nexec echo \"$EK_GAME\"\n" if n.endswith(".sh") else text.encode()
                i.size, i.mode = len(data), 0o755
                t.addfile(i, io.BytesIO(data))

    def test_install_then_update(self):
        f = self.t / "home/Games/ek"
        self.assertEqual(deck_install.install(f), f / "exiled-kingdoms.sh")
        self.assertEqual(deck_install.installed(), f)
        (f / "stale").write_text("x")
        self.package("two")
        deck_install.install(f)
        self.assertEqual((f / "port.jar").read_text(), "two")
        self.assertEqual(sorted(p.name for p in f.parent.iterdir()), ["ek"])
        self.assertFalse((f / "stale").exists())

    def test_game_outside_steam(self):
        game = "/some where/it's $HOME/exiledkingdoms.exe"
        start = deck_install.install(self.t / "ek", game)
        self.assertEqual(subprocess.run([start], capture_output=True, text=True, env={"PATH": os.environ["PATH"]}).stdout, game + "\n")

    def test_one_file_for_the_deck(self):
        import artwork
        game, art, usb = self.t / "game.exe", self.t / "art.pak", self.t / "usb"
        game.write_bytes(b"the game")
        art.write_bytes(b"the artwork")
        out = deck_file.make(game, art, usb)
        self.assertEqual([p.name for p in usb.iterdir()], [out.name])
        with tarfile.open(out) as t:
            self.assertEqual({m.uname for m in t}, {""})
            t.extractall(self.t / "deck", filter="data")
        d = self.t / "deck" / deck_file.TOP
        env = {"PATH": os.environ["PATH"], "HOME": str(self.t / "home")}
        own = self.t / "home/.local/share/exiled-kingdoms-recompiled"
        for _ in range(2):
            r = subprocess.run([d / "exiled-kingdoms.sh"], capture_output=True, text=True, env=env, cwd=d)
            self.assertEqual((r.stdout, r.stderr), (str(d / deck_file.GAME) + "\n", ""))
        self.assertEqual([(p.name, p.read_bytes()) for p in own.iterdir()], [(artwork.NAME, b"the artwork")])
        self.assertEqual((d / deck_file.GAME).read_bytes(), b"the game")
        self.assertTrue(os.access(d / "java/bin/java", os.X_OK))

    def test_artwork_from_another_pc(self):
        import artwork
        source, own = self.t / "usb" / artwork.NAME, self.t / "own"
        source.parent.mkdir()
        good = struct.pack("<8s5I4x", b"JEKHD001", 0, 0, 1, artwork.PAGE, 32) + bytes(artwork.ONE)
        source.write_bytes(good[:-1])
        with self.assertRaisesRegex(ValueError, "not a finished"):
            artwork.copy(source, own)
        source.write_bytes(good)
        for chosen in (source, source.parent):
            self.assertEqual(artwork.copy(chosen, own).read_bytes(), good)
        self.assertEqual([p.name for p in own.iterdir()], [artwork.NAME])

    def test_other_folders_are_left_alone(self):
        f = self.t / "photos"
        f.mkdir()
        (f / "a").write_text("x")
        with self.assertRaisesRegex(ValueError, "something else"):
            deck_install.install(f)
        self.assertEqual([p.name for p in f.iterdir()], ["a"])

    def test_broken_package_keeps_the_old_version(self):
        f = self.t / "ek"
        deck_install.install(f)
        deck_install.PACKAGE.write_bytes(deck_install.PACKAGE.read_bytes()[:-60])
        with self.assertRaises((OSError, EOFError, tarfile.TarError)):
            deck_install.install(f)
        self.assertEqual((f / "port.jar").read_text(), "one")

    def test_pictures_for_the_steam_entry(self):
        start = self.t / "ek/exiled-kingdoms.sh"
        entry = lambda n, exe: b"\x00\x30\x00\x02appid\x00" + struct.pack("<I", n) + b"\x01appname\x00Name\x00\x01exe\x00" + exe + b"\x00\x01StartDir\x00\x00"
        (self.config / "shortcuts.vdf").write_bytes(entry(5, b'"/other"') + entry(0xA4FF57D4, f'"{start}"'.encode()))
        (self.config / "grid").mkdir()
        (self.config / "grid/2768197588_hero.png").write_bytes(b"mine")
        self.assertEqual(deck_install.add_to_steam(start, 0), "")
        grid = {p.name: p.read_bytes() for p in (self.config / "grid").iterdir()}
        self.assertEqual(grid, {"2768197588p.png": b"cover", "2768197588.png": b"wide", "2768197588_hero.png": b"mine", "2768197588_logo.png": b"logo"})
        self.assertIn("Add a Non-Steam Game", deck_install.add_to_steam(self.t / "no", 0) if not shutil.which("steamos-add-to-steam") else "Add a Non-Steam Game")

if __name__ == "__main__":
    unittest.main()
