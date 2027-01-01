"""Installs the Steam Deck (Linux) version from the package inside this program, and adds it to Steam with its pictures.
Saves, settings and artwork are in another folder (data_folder) and are never touched."""
import os
import re
import shlex
import shutil
import struct
import subprocess
import sys
import tarfile
import time
from pathlib import Path

HERE = Path(getattr(sys, "_MEIPASS", Path(__file__).resolve().parent)) / "deck"
PACKAGE = HERE / "package.tar.gz"
START = "exiled-kingdoms.sh"
NAME = "Exiled Kingdoms Recompiled"
ENTRY = Path.home() / ".local/share/applications/exiled-kingdoms-recompiled.desktop"


def available():
    return sys.platform.startswith("linux") and PACKAGE.is_file()


def data_folder():
    return Path(os.environ.get("XDG_DATA_HOME") or Path.home() / ".local/share") / "exiled-kingdoms-recompiled"


def ours(folder):
    return (folder / START).is_file() and (folder / "port.jar").is_file()


def installed():
    """Where it was installed before, or None."""
    try:
        m = re.search(r'^Exec="?(.+?)/exiled-kingdoms\.sh"?\s*$', ENTRY.read_text(), re.M)
    except OSError:
        return None
    return Path(m[1]) if m and ours(Path(m[1])) else None


def default_folder():
    return installed() or Path.home() / "Games/exiled-kingdoms-recompiled"


def install(folder, game=None):
    """Puts the program into folder, in place of an older version of it. Returns the file that starts it.
    game: the copy of the game, only when it is not the one that the program finds by itself."""
    folder = Path(folder).expanduser().absolute()
    if folder.exists() and not ours(folder) and (not folder.is_dir() or any(folder.iterdir())):
        raise ValueError(f"{folder} holds something else. Please choose an empty or a new folder.")
    folder.parent.mkdir(parents=True, exist_ok=True)
    new, old = folder.with_name(folder.name + ".new"), folder.with_name(folder.name + ".old")
    for f in (new, old):
        if f.exists():
            if not ours(f) and any(f.iterdir()):
                raise ValueError(f"{f} is in the way. Please rename it and try again.")
            shutil.rmtree(f)
    new.mkdir()
    try:
        with tarfile.open(PACKAGE) as t:
            members = []
            for m in t.getmembers():             # without the package's own top folder
                m.name = m.name.partition("/")[2]
                if m.name:
                    members.append(m)
            t.extractall(new, members, filter="data")
        if not ours(new) or not os.access(new / "java/bin/java", os.X_OK):
            raise OSError("The program could not be unpacked completely.")
        if game:
            first, rest = (new / START).read_text().split("\n", 1)
            (new / START).write_text(f"{first}\nexport EK_GAME=${{EK_GAME:-{shlex.quote(str(game))}}}\n{rest}")
        if folder.exists():
            folder.rename(old)
        new.rename(folder)
    except BaseException:
        if old.exists() and not folder.exists():
            old.rename(folder)
        shutil.rmtree(new, ignore_errors=True)
        raise
    shutil.rmtree(old, ignore_errors=True)
    ENTRY.parent.mkdir(parents=True, exist_ok=True)
    ENTRY.write_text(f'[Desktop Entry]\nType=Application\nName={NAME}\nExec="{folder / START}"\nPath={folder}\nIcon={folder / "icon0.png"}\nCategories=Game;\nTerminal=false\n')
    ENTRY.chmod(0o755)
    return folder / START


def users():
    """The settings folders of the Steam accounts on this PC."""
    found = {}
    for s in (".local/share/Steam", ".steam/steam", ".var/app/com.valvesoftware.Steam/.local/share/Steam"):
        for c in (Path.home() / s / "userdata").glob("[1-9]*/config"):
            found[c.resolve()] = None
    return list(found)


def shortcut(config, start):
    """Steam's number of the entry that starts this file, or None."""
    try:
        b = (config / "shortcuts.vdf").read_bytes()
    except OSError:
        return None
    for m in re.finditer(rb"\x02appid\x00(.{4})\x01appname\x00[^\x00]*\x00\x01exe\x00([^\x00]*)\x00", b, re.S | re.I):
        if str(start).encode() in m[2]:
            return struct.unpack("<I", m[1])[0]
    return None


def clean():
    """The environment without what this program added for itself."""
    e = {k: v for k, v in os.environ.items() if k not in ("LD_LIBRARY_PATH", "QT_PLUGIN_PATH", "QT_QPA_PLATFORM_PLUGIN_PATH", "APPDIR", "APPIMAGE", "ARGV0")}
    if e.get("LD_LIBRARY_PATH_ORIG"):
        e["LD_LIBRARY_PATH"] = e.pop("LD_LIBRARY_PATH_ORIG")
    return e


def add_to_steam(start, wait=30):
    """Adds the entry when it is not there yet, and its pictures. Returns what the player still has to do, or ''."""
    where = lambda: [(c, n) for c in users() if (n := shortcut(c, start))]
    there = where()
    if not there and shutil.which("steamos-add-to-steam"):
        try:
            subprocess.run(["steamos-add-to-steam", str(start)], env=clean(), timeout=60, stdin=subprocess.DEVNULL,
                           stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        except (OSError, subprocess.TimeoutExpired):
            pass
        end = time.time() + wait
        while time.time() < end and not (there := where()):
            time.sleep(1)
    if not there:
        return f"In Steam, choose Games, Add a Non-Steam Game, Browse, and pick {start}"
    for config, number in there:
        grid = config / "grid"
        grid.mkdir(exist_ok=True)
        for name, end in (("cover", "p"), ("wide", ""), ("hero", "_hero"), ("logo", "_logo")):
            to = grid / f"{number}{end}.png"
            if not to.exists():                  # pictures that the player chose stay
                shutil.copyfile(HERE / f"{name}.png", to)
    return ""
