# PyInstaller recipe of Setup: one file without console on Windows (build.ps1), a folder on Linux (linux/build.sh). They set EK_AI to the folder of
# realesrgan-ncnn-vulkan (release v0.2.5.0 of xinntao/Real-ESRGAN).
import importlib.metadata as md, os, pathlib, sys
S = pathlib.Path(SPECPATH).parent; ai = pathlib.Path(os.environ["EK_AI"])
KNOWN = {"realesrgan-x4plus.bin": 33424520, "realesrgan-x4plus.param": 116029}
for n, size in KNOWN.items():
    assert (ai / "models" / n).stat().st_size == size, n
data = [(str(S / "licences"), "licences")] + [(str(ai / "models" / n), "ai/models") for n in KNOWN]
data += [(str(ai / n), "ai") for n in (("realesrgan-ncnn-vulkan.exe", "vcomp140.dll") if sys.platform == "win32" else ("realesrgan-ncnn-vulkan",))]   # as data: to be left exactly as they are
data.append((str(S / "deck"), "deck"))         # the Steam Deck package; on Linux also the pictures for Steam
WIN = sys.platform == "win32"; P = S / "windows/python-licences"; P.mkdir(exist_ok=True)
for name in ("numpy", "pillow", "PyQt6", "PyQt6-Qt6", "PyQt6-sip", "pyinstaller"):
    d = md.distribution(name)
    for f in d.files or []:
        if ".dist-info" in str(f) and any(w in f.name.upper() for w in ("LICEN", "COPYING")) and f.locate().is_file():
            q = str(f).replace("\\", "/").split(".dist-info/", 1)[1].replace("licenses/", "").replace("/", "_")
            (P / f"{name}-{d.version}-{q}").write_bytes(f.locate().read_bytes())
(P / "Python.txt").write_bytes(next(f for f in (pathlib.Path(sys.base_prefix) / "LICENSE.txt", pathlib.Path(os.__file__).parent / "LICENSE.txt") if f.is_file()).read_bytes())
data.append((str(P), "licences/python"))
a = Analysis([str(S / "setup.py")], pathex=[str(S)], hiddenimports=["console", "game_file", "artwork", "deck_install", "deck_file"], datas=data, binaries=[(str(S / ("bc7.dll" if WIN else "bc7.so")), ".")],
    excludes=["tkinter", "PyQt6.QtNetwork", "PyQt6.QtQml", "PyQt6.QtQuick", "numpy.f2py", "PIL.ImageTk", "PIL.ImageQt"])
if not WIN:                       # every desktop has the other system libraries; its own ones fit better
    a.binaries = [b for b in a.binaries if "gtk3" not in b[0] and (not b[1].startswith(("/usr/lib", "/lib")) or b[0].startswith(("libxcb-", "libxkbcommon")))]
one = [a.binaries, a.datas] if WIN else []
exe = EXE(PYZ(a.pure), a.scripts, *one, [], exclude_binaries=not WIN, name="Exiled-Kingdoms-Recompiled-Setup", icon=str(S / "windows/icon.ico") if WIN else None, console=False, upx=False)
if not WIN: COLLECT(exe, a.binaries, a.datas, name="Exiled-Kingdoms-Recompiled-Setup", upx=False)
