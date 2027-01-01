"""python3 -B -m unittest discover -s setup/tests    Uses made-up files and a small FTP server on this PC."""
import pathlib
import shutil
import socket
import sys
import tempfile
import threading
import unittest
import zipfile
import zlib

sys.path.insert(0, str(pathlib.Path(__file__).parents[1]))
import console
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
                say("150 go")
                d, _ = data.accept()
                try:
                    if cmd == "LIST":
                        for f in local(arg).iterdir():
                            d.sendall(f"{'d' if f.is_dir() else '-'}rwxrwxrwx 1 0 0 {f.stat().st_size} Dec 29 12:00 {f.name}\r\n".encode())
                    elif cmd == "RETR":
                        d.sendall(local(arg).read_bytes())
                    else:
                        b = bytearray()
                        while x := d.recv(1 << 16):
                            b += x
                        local(arg).write_bytes(b[:-1] if self.spoil else b)
                except OSError:
                    pass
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
        content = {n: n.encode() * 9 for n in game_file.EDITION}
        old = game_file.EDITION
        game_file.EDITION = {n: (zlib.crc32(b), len(b)) for n, b in content.items()}
        self.addCleanup(setattr, game_file, "EDITION", old)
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
        game_file.EDITION[n] = (1, 2)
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


if __name__ == "__main__":
    unittest.main()
