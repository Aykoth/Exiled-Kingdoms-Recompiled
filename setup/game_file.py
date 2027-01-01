"""Finds and checks the player's own copy of the game. The file is only read, never changed."""
import os
import re
import sys
import zipfile
import zlib
from pathlib import Path

NAME = "exiledkingdoms.exe"
NAMES = (NAME, "exiledkingdoms.jar")    # Steam for Windows, and for Linux: the game inside is the same
VERSION = "1.3.1210"
# The same classes that the port checks when it starts (port/start_screen.hpp).
EDITION = {"net/fdgames/ek/ExiledKingdoms.class": (0xd425b8e9, 10018), "net/fdgames/UI/P.class": (0x646f05a0, 34549),
           "net/fdgames/UI/x.class": (0x785f0df9, 13495), "net/fdgames/Render/GameLevelRenderer.class": (0x16762f3e, 23557)}


def steam_folders():
    found = []
    if sys.platform == "win32":
        import winreg
        for root, key, value in ((winreg.HKEY_CURRENT_USER, r"Software\Valve\Steam", "SteamPath"),
                                 (winreg.HKEY_LOCAL_MACHINE, r"SOFTWARE\WOW6432Node\Valve\Steam", "InstallPath")):
            try:
                with winreg.OpenKey(root, key) as k:
                    found.append(Path(winreg.QueryValueEx(k, value)[0]))
            except OSError:
                pass
        found.append(Path(os.environ.get("ProgramFiles(x86)", r"C:\Program Files (x86)")) / "Steam")
    else:
        home = Path.home()
        found += [home / ".local/share/Steam", home / ".steam/steam", home / ".var/app/com.valvesoftware.Steam/.local/share/Steam"]
    return found


def libraries(steam):
    """The Steam folder itself and the library folders on other drives."""
    result = [Path(steam)]
    try:
        text = (Path(steam) / "steamapps/libraryfolders.vdf").read_text(encoding="utf-8", errors="replace")
    except OSError:
        return result
    return result + [Path(p.replace("\\\\", "\\")) for p in re.findall(r'"path"\s+"([^"]+)"', text)]


def find(folders=None):
    """The game file of a Steam installation on this PC, or None."""
    for steam in steam_folders() if folders is None else folders:
        for library in libraries(steam):
            common = library / "steamapps/common"
            try:
                games = sorted(p for p in common.iterdir() if "exiled kingdoms" in p.name.lower())
            except OSError:
                continue
            for game in games:
                for name in NAMES:
                    if (game / name).is_file():
                        return game / name
    return None


def locate(chosen):
    """Accepts the file itself or the folder that holds it."""
    path = Path(chosen).expanduser()
    if path.is_dir():
        path = next((path / n for n in NAMES if (path / n).is_file()), path / NAME)
    if not path.is_file():
        raise ValueError(f"{NAME} is not there. Choose the folder where Steam installed Exiled Kingdoms.")
    return path


def check(path, progress=lambda done, total: None):
    """Raises ValueError with a message for the player unless this is a whole file of the supported version."""
    try:
        with zipfile.ZipFile(path) as archive:
            for name, (crc, size) in EDITION.items():
                try:
                    info = archive.getinfo(name)
                except KeyError:
                    raise ValueError("This is not the Steam version of Exiled Kingdoms.") from None
                if (info.CRC, info.file_size) != (crc, size):
                    raise ValueError(f"This is a different version of the game. The port needs version {VERSION}: "
                                     "let Steam update the game, or verify its files in Steam.")
            entries = archive.infolist()
            for i, info in enumerate(entries):
                with archive.open(info) as f:          # reading to the end compares the checksum
                    while f.read(1 << 20):
                        pass
                if i % 100 == 0:
                    progress(i, len(entries))
    except (zipfile.BadZipFile, zlib.error, EOFError, NotImplementedError) as e:
        raise ValueError("The game file is damaged or not complete. In Steam, use Verify integrity of game files.") from e
