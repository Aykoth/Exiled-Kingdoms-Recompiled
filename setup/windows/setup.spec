# PyInstaller recipe of Setup for Windows: one file, no console. Used by build.ps1.
import pathlib
S = pathlib.Path(SPECPATH).parent
a = Analysis([str(S / "setup.py")], pathex=[str(S)], hiddenimports=["console", "game_file"], excludes=["tkinter"])
exe = EXE(PYZ(a.pure), a.scripts, a.binaries, a.datas, [], name="Exiled-Kingdoms-Recompiled-Setup", icon=str(S / "windows/icon.ico"), console=False, upx=False)
