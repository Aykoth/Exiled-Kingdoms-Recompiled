"""Makes one file for a Steam Deck on any PC: the program, the player's own copy of the game and, when wanted, the artwork."""
import io
import os
import shutil
import tarfile
import time
from pathlib import Path

import artwork
import console
import deck_install

NAME = "Exiled-Kingdoms-for-my-Steam-Deck.tar"
TOP = "Exiled-Kingdoms-Recompiled"
GAME = "exiledkingdoms.exe"
START = '''export EK_GAME="${EK_GAME:-$PWD/%s}"
own="${XDG_DATA_HOME:-$HOME/.local/share}/exiled-kingdoms-recompiled"
if [ -f %s ]; then mkdir -p "$own" && mv -f %s "$own/moving.part" && mv -f "$own/moving.part" "$own/%s"; fi
''' % (GAME, *[artwork.NAME] * 3)
READ_ME = """Exiled Kingdoms Recompiled for your Steam Deck, made from your own copy of the game. Please do not share this folder: the game belongs to its makers.
1. Keep this folder on the Deck itself, for example in the home folder. A memory card with exFAT does not work.
2. In desktop mode, right click exiled-kingdoms.sh and choose Add to Steam. (Or in Steam: Games, Add a Non-Steam Game, Browse.)
3. Play it in game mode. The first start can take a little longer.
Saves and log: ~/.local/share/exiled-kingdoms-recompiled
"""


class Reader:
    """A file that tells how far it was read."""
    def __init__(self, f, step):
        self.f, self.step = f, step

    def read(self, n=-1):
        b = self.f.read(n)
        self.step(len(b))
        return b


def make(game, art, folder, progress=lambda text, done, total: None, stopped=lambda: False):
    """Returns the finished file in folder. art: the artwork file, or None."""
    folder = Path(folder)
    folder.mkdir(parents=True, exist_ok=True)
    files = [(Path(game), GAME)] + ([(Path(art), artwork.NAME)] if art else [])
    total = sum(f.stat().st_size for f, _ in files)
    if shutil.disk_usage(folder).free < total + (1 << 28):
        raise ValueError(f"There is not enough room in {folder}: the file takes {total / 1e9 + .2:.1f} GB.")
    out, part, done = folder / NAME, folder / (NAME + ".part"), 0

    def step(n):
        nonlocal done
        done += n
        if stopped():
            raise console.Stopped()
        progress("Writing the file for the Steam Deck", done, total)

    def entry(name, size):
        i = tarfile.TarInfo(f"{TOP}/{name}")
        i.size, i.mode, i.mtime = size, 0o644, int(time.time())
        return i
    try:
        with tarfile.open(deck_install.PACKAGE) as source, tarfile.open(part, "w", format=tarfile.GNU_FORMAT, copybufsize=1 << 20) as t:
            for m in source:
                name = m.name.partition("/")[2]
                if not name or name == "README.txt":
                    continue
                m.name = f"{TOP}/{name}"
                m.uid = m.gid = 0
                m.uname = m.gname = ""
                m.pax_headers = {}
                f = source.extractfile(m) if m.isfile() else None
                if name == deck_install.START:
                    text = f.read().decode()
                    before, last = text.split("\nexec ", 1)
                    b = f"{before}\n{START}exec {last}".encode()
                    m.size, f = len(b), io.BytesIO(b)
                t.addfile(m, f)
            b = READ_ME.encode()
            t.addfile(entry("README.txt", len(b)), io.BytesIO(b))
            for path, name in files:
                with path.open("rb") as f:
                    t.addfile(entry(name, path.stat().st_size), Reader(f, step))
        os.replace(part, out)
    finally:
        part.unlink(missing_ok=True)
    return out
