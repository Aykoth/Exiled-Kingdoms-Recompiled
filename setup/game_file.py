"""Finds and checks the player's own copy of the game. The file is only read, never changed."""
import os
import re
import sys
import zipfile
import zlib
from pathlib import Path

NAME = "exiledkingdoms.exe"
NAMES = (NAME, "exiledkingdoms.jar")    # for Windows, and for Linux: the game inside is the same
# The same classes that the port checks when it starts (port/start_screen.hpp).
SAME = {"net/fdgames/UI/P.class": (0x646f05a0, 34549), "net/fdgames/UI/x.class": (0x785f0df9, 13495)}
EDITIONS = {"Steam 1.3.1210": {"net/fdgames/ek/ExiledKingdoms.class": (0xd425b8e9, 10018), "net/fdgames/Render/GameLevelRenderer.class": (0x16762f3e, 23557), **SAME},
            "GOG 1.3.1175": {"net/fdgames/ek/ExiledKingdoms.class": (0x116bab20, 9957), "net/fdgames/Render/GameLevelRenderer.class": (0xc9077218, 23445), **SAME}}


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


def gog_folders():
    """Where GOG's installer, GOG Galaxy and Heroic put the game."""
    if sys.platform == "win32":
        import winreg
        found = [Path(r"C:\GOG Games\Exiled Kingdoms"),
                 Path(os.environ.get("ProgramFiles(x86)", r"C:\Program Files (x86)")) / r"GOG Galaxy\Games\Exiled Kingdoms"]
        try:
            with winreg.OpenKey(winreg.HKEY_LOCAL_MACHINE, r"SOFTWARE\WOW6432Node\GOG.com\Games\1091791464") as k:
                found.insert(0, Path(winreg.QueryValueEx(k, "path")[0]))
        except OSError:
            pass
        return found
    return [Path.home() / top / "Exiled Kingdoms" / sub for top in ("GOG Games", "Games/Heroic") for sub in ("", "game")]


def find(folders=None, gog=None):
    """The game file of a Steam or GOG installation on this PC, or None."""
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
    for game in gog_folders() if gog is None and folders is None else gog or ():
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
        raise ValueError(f"{NAME} is not there. Choose the folder where Exiled Kingdoms is installed.")
    return path


def check(path, progress=lambda done, total: None):
    """Which copy this is. Raises ValueError with a message for the player unless it is a whole file of a supported version."""
    try:
        with zipfile.ZipFile(path) as archive:
            try:
                inside = {name: (archive.getinfo(name).CRC, archive.getinfo(name).file_size) for name in EDITIONS["Steam 1.3.1210"]}
            except KeyError:
                raise ValueError("This is not the PC version of Exiled Kingdoms from Steam or GOG.") from None
            if inside not in EDITIONS.values():
                raise ValueError(f"This is a different version of the game. The port needs {' or '.join(EDITIONS)}: "
                                 "let Steam or GOG Galaxy update the game, or repair its files there.")
            entries = archive.infolist()
            for i, info in enumerate(entries):
                with archive.open(info) as f:          # reading to the end compares the checksum
                    while f.read(1 << 20):
                        pass
                if i % 100 == 0:
                    progress(i, len(entries))
            return next(n for n, e in EDITIONS.items() if e == inside)
    except (zipfile.BadZipFile, zlib.error, EOFError, NotImplementedError) as e:
        raise ValueError("The game file is damaged or not complete. Repair it in Steam or GOG Galaxy, or install it again.") from e
