"""Exiled Kingdoms Recompiled - Setup for PC. Without a window: setup.py --send ADDRESS [--port 2121] [--game FILE]
To make the enhanced artwork without a window: artwork.py"""
import argparse
import contextlib
import multiprocessing
import shutil
import subprocess
import sys
from pathlib import Path

import artwork
import console
import deck_file
import deck_install
import game_file

TITLE = "Exiled Kingdoms Recompiled Setup"


def command_line(a):
    path = game_file.locate(a.game) if a.game else game_file.find()
    if not path:
        raise ValueError("No Steam installation of the game was found. Give the file with --game.")
    print("Game:", path)
    game_file.check(path)
    print("Version", game_file.VERSION, "and complete")
    with console.connect(a.send, a.port) as ftp:
        print({"sent": "Sent and checked.", "present": "The PS5 already has this file."}[console.send(ftp, path)])


def install_here(game, folder, art):
    def job(tell, stopped):
        def reading(done, total):
            if stopped():
                raise console.Stopped()
            tell("Checking your copy of the game", done, total)
        path = game_file.locate(game)
        game_file.check(path, reading)
        tell("Installing", 0, 1)
        todo = deck_install.add_to_steam(deck_install.install(folder, None if game_file.find() else path.absolute()))
        own = deck_install.data_folder()
        if art:
            try:
                if art is not True:
                    artwork.copy(art, own, tell, stopped)
                elif not artwork.usable(own / artwork.NAME):
                    artwork.make(path, own, tell, stopped)
            except artwork.Stopped:
                return "The game is installed. The artwork is not finished: press Install again to go on with it. " + todo
            except Exception as e:
                raise ValueError("The game is installed and can be played, but without the enhanced artwork. " + console.explain(e)) from e
        return "Done. You can play. " + (todo or "It is in your Steam library, under Non-Steam.")
    return job


def deck_here(game, folder, art, artfolder):
    """Everything for a Steam Deck in one file."""
    def job(tell, stopped):
        def reading(done, total):
            if stopped():
                raise console.Stopped()
            tell("Checking your copy of the game", done, total)
        path = game_file.locate(game)
        game_file.check(path, reading)
        ready = Path(artfolder) / artwork.NAME if art else None
        if art and not artwork.usable(ready):
            artwork.make(path, artfolder, tell, stopped)
        out = deck_file.make(path, ready, folder, tell, stopped)
        return f"Done: {out}. Copy it to the Deck, right click it there and choose Extract, then right click exiled-kingdoms.sh and choose Add to Steam."
    return job


@contextlib.contextmanager
def awake():
    """The PC must not fall asleep meanwhile."""
    p = None
    if sys.platform == "win32":
        import ctypes
        ctypes.windll.kernel32.SetThreadExecutionState(0x80000001)
    elif shutil.which("systemd-inhibit"):
        try:
            p = subprocess.Popen(["systemd-inhibit", "--what=idle:sleep", "--who=" + TITLE, "--why=Work in progress", "cat"],
                                 env=deck_install.clean(), stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        except OSError:
            pass
    try:
        yield
    finally:
        if p:
            p.stdin.close()              # "cat" ends with it, also when this program is killed
            p.wait()


def install_line(a):
    path = game_file.locate(a.game) if a.game else game_file.find()
    if not path:
        raise ValueError("No Steam installation of the game was found. Give the file with --game.")
    last = [None]

    def tell(text, done, total):
        now = f"{100 * done // max(total, 1):3}%  {text}"
        if now != last[0]:
            last[0] = now
            print(now, flush=True)
    with awake():
        print(install_here(str(path), a.install, a.artwork or a.make_artwork)(tell, lambda: False))


def window():
    from PyQt6.QtCore import QSettings, Qt, QThread, pyqtSignal
    from PyQt6.QtWidgets import (QApplication, QCheckBox, QFileDialog, QHBoxLayout, QLabel, QLineEdit, QMessageBox, QProgressBar,
                                 QPushButton, QSpinBox, QTabWidget, QVBoxLayout, QWidget)

    class Work(QThread):
        """One task beside the window: job(tell, stopped) returns what to say at the end."""
        step = pyqtSignal(str, int)
        end = pyqtSignal(bool, str)

        def __init__(self, job):
            super().__init__()
            self.job, self.stop, self.last = job, False, None

        def tell(self, text, done, total):
            now = (text, 1000 * done // max(total, 1))
            if now != self.last:
                self.last = now
                self.step.emit(*now)

        def run(self):
            try:
                with awake():
                    result = self.job(self.tell, lambda: self.stop)
                self.end.emit(True, result)
            except (console.Stopped, artwork.Stopped):
                self.end.emit(False, "Stopped.")
            except Exception as e:
                self.end.emit(False, console.explain(e))

    def send_game(game, host, port):
        def job(tell, stopped):
            def reading(done, total):
                if stopped():
                    raise console.Stopped()
                tell("Checking your copy of the game", done, total)
            path = game_file.locate(game)
            game_file.check(path, reading)
            tell("Connecting to the PS5", 0, 1)
            with console.connect(host, port) as ftp:
                result = console.send(ftp, path, tell, stopped)
            return ("Done. You can start the game on the PS5." if result == "sent"
                    else "The PS5 already has this file. You can start the game.")
        return job

    def make_art(game, folder):
        def job(tell, stopped):
            def reading(done, total):
                if stopped():
                    raise console.Stopped()
                tell("Checking your copy of the game", done, total)
            path = game_file.locate(game)
            game_file.check(path, reading)
            artwork.make(path, folder, tell, stopped)
            return "Done. The artwork is ready: send it to the PS5, or play with it here."
        return job

    def send_art(folder, host, port):
        def job(tell, stopped):
            path = Path(folder) / artwork.NAME
            if not artwork.usable(path):
                raise ValueError("There is no finished artwork in this folder yet. Make it first.")
            tell("Connecting to the PS5", 0, 1)
            with console.connect(host, port) as ftp:
                result = console.send(ftp, path, tell, stopped, console.ART)
            return ("Done. The game uses the new artwork from its next start." if result == "sent"
                    else "The PS5 already has this artwork.")
        return job

    def roomy(game):
        """A folder for the artwork: at home, or on the drive of the game when there is no room at home."""
        home = Path.home() / "Exiled Kingdoms artwork"
        try:
            if shutil.disk_usage(Path.home()).free < artwork.NEED and game and shutil.disk_usage(game).free >= artwork.NEED:
                return Path(Path(game).anchor if sys.platform == "win32" else Path(game).parent) / "Exiled Kingdoms artwork"
        except OSError:
            pass
        return home

    class Setup(QWidget):
        def __init__(self):
            super().__init__()
            deck = deck_install.available()
            other = not deck and deck_install.PACKAGE.is_file()      # Windows: makes a file for the Deck
            self.extra = []
            self.setWindowTitle(TITLE)
            self.resize(700, 760)
            self.setStyleSheet("""
                QWidget { background: #1b1d2c; color: #e8edf5; font-size: 14px; }
                QLineEdit, QSpinBox { background: #12131e; border: 1px solid #45485f; border-radius: 8px; padding: 10px; }
                QPushButton { background: #262940; border: 1px solid #45485f; border-radius: 8px; padding: 11px 16px; }
                QPushButton:hover { border-color: #e27c4e; }
                QPushButton:disabled { color: #788393; }
                QPushButton#go, QPushButton#install { background: #b5552f; border: 0; color: white; font-weight: bold; }
                QPushButton#go:disabled, QPushButton#install:disabled { background: #4a4d60; }
                QProgressBar { border: 1px solid #45485f; border-radius: 5px; text-align: center; }
                QProgressBar::chunk { background: #b5552f; border-radius: 4px; }
                QTabWidget::pane { border: 1px solid #45485f; border-radius: 8px; }
                QTabBar::tab { background: #262940; padding: 10px 18px; margin-right: 4px; border-top-left-radius: 8px; border-top-right-radius: 8px; }
                QTabBar::tab:selected { background: #45485f; font-weight: bold; }""")
            self.memory = QSettings("ek-recompiled", "setup")
            self.work = None
            page = box = QVBoxLayout(self)
            box.setContentsMargins(24, 22, 24, 22)
            box.setSpacing(12)

            def text(t):
                w = QLabel(t)
                w.setWordWrap(True)
                box.addWidget(w)
                return w
            text("<b style='font-size:21px'>Exiled Kingdoms <span style='color:#e27c4e'>Recompiled</span></b><br>"
                 + ("Plays your own copy of the game on the Steam Deck, or sends it to a PS5." if deck else
                    ("Brings your own copy of the game to the PS5 or the Steam Deck." if other else "Sends your own copy of the game to the PS5. Install the port on the PS5 first.")))
            text("<b>1. Your copy of the game</b> (from Steam)")
            row = QHBoxLayout()
            self.game = QLineEdit()
            self.game.setPlaceholderText("The folder where Steam installed Exiled Kingdoms")
            self.browse = QPushButton("Browse…")
            self.browse.clicked.connect(self.choose)
            row.addWidget(self.game)
            row.addWidget(self.browse)
            box.addLayout(row)
            self.found = text("")
            if deck:
                tabs = QTabWidget()
                page.addWidget(tabs)
                for name in ("Steam Deck", "PS5"):
                    tab = QWidget()
                    box = QVBoxLayout(tab)
                    box.setSpacing(12)
                    tabs.addTab(tab, name)
                    if name == "PS5":
                        break
                    text("<b>2. Play here</b>, on this Steam Deck or Linux PC<br>Installs the game, adds it to Steam with its pictures, "
                         "and adds the enhanced artwork if you want it. Saves and artwork are kept when you install again.")
                    row = QHBoxLayout()
                    self.target = QLineEdit(str(deck_install.default_folder()))
                    self.where = QPushButton("Browse…")
                    self.where.clicked.connect(self.choose_target)
                    row.addWidget(self.target)
                    row.addWidget(self.where)
                    box.addLayout(row)
                    text("<b>Enhanced artwork</b> (optional): sharper pictures, made by AI from your own copy. A PC with a good graphics "
                         "card makes it faster, with Setup for Windows; then bring the file enhanced-art.pak here and choose it.")
                    row = QHBoxLayout()
                    self.ready = QLineEdit()
                    self.ready.setPlaceholderText("enhanced-art.pak from your PC; empty: no change")
                    self.find = QPushButton("Browse…")
                    self.find.clicked.connect(self.choose_ready)
                    row.addWidget(self.ready)
                    row.addWidget(self.find)
                    box.addLayout(row)
                    self.art = QCheckBox("Or make it here: about 3 hours on a Steam Deck, plugged in, with 15 GB free")
                    self.art.toggled.connect(lambda on: (self.ready.setEnabled(not on), self.find.setEnabled(not on)))
                    box.addWidget(self.art)
                    self.install = QPushButton("Install")
                    self.extra = [self.target, self.where, self.art, self.install, self.ready, self.find]
                    self.install.setObjectName("install")
                    self.install.clicked.connect(self.start_install)
                    box.addWidget(self.install)
                    box.addStretch()
            if other:
                tabs = QTabWidget()
                page.addWidget(tabs)
                tab, tab2 = QWidget(), QWidget()
                tabs.addTab(tab2, "PS5")
                tabs.addTab(tab, "Steam Deck")
                box = QVBoxLayout(tab)
                box.setSpacing(12)
                text("<b>2. One file for your Steam Deck</b><br>It holds everything: the program, your copy of the game and, if you want it, "
                     "the enhanced artwork. Steam does not need to have the game on the Deck.")
                row = QHBoxLayout()
                self.target = QLineEdit(self.memory.value("deck", "") or str(Path.home() / "Downloads"))
                self.where = QPushButton("Browse…")
                self.where.clicked.connect(self.choose_target)
                row.addWidget(self.target)
                row.addWidget(self.where)
                box.addLayout(row)
                self.art = QCheckBox("With the enhanced artwork")
                self.art.setChecked(True)
                box.addWidget(self.art)
                text("Sharper pictures, made by AI on this PC. Artwork that is already in the folder on the PS5 page is used; otherwise it is made "
                     "first, which takes about an hour and needs a graphics card with Vulkan and 15 GB of free space. You can stop and go on later.")
                self.install = QPushButton("Make the file for the Steam Deck")
                self.install.setObjectName("install")
                self.install.clicked.connect(self.start_deck)
                box.addWidget(self.install)
                text("<b>3. On the Deck</b>, in desktop mode: copy the file there, with a USB stick or over the network. Right click it and choose "
                     "Extract. In the new folder, right click exiled-kingdoms.sh and choose Add to Steam.")
                box.addStretch()
                self.extra = [self.target, self.where, self.art, self.install]
                box = QVBoxLayout(tab2)
                box.setSpacing(12)
            text("<b>2. Your PS5</b> (with ftpsrv running)")
            row = QHBoxLayout()
            self.host = QLineEdit(self.memory.value("host", ""))
            self.host.setPlaceholderText("Address of the PS5, for example 192.168.1.20")
            self.port = QSpinBox()
            self.port.setRange(1, 65535)
            self.port.setValue(int(self.memory.value("port", 2121)))
            row.addWidget(self.host, 3)
            row.addWidget(self.port, 1)
            box.addLayout(row)
            self.go = QPushButton("Send the game to the PS5")
            self.go.setObjectName("go")
            self.go.clicked.connect(self.start)
            box.addWidget(self.go)
            text("<b>3. Enhanced artwork</b> (optional)<br>Sharper pictures, made by AI on this PC from your own copy. It takes about "
                 "an hour, and needs a graphics card with Vulkan and 15 GB of free space. You can stop and go on later. "
                 "The PS5 and the Steam Deck use the same file.")
            row = QHBoxLayout()
            self.folder = QLineEdit()
            self.folder.setPlaceholderText("Folder for the artwork")
            self.pick = QPushButton("Browse…")
            self.pick.clicked.connect(self.choose_folder)
            row.addWidget(self.folder)
            row.addWidget(self.pick)
            box.addLayout(row)
            row = QHBoxLayout()
            self.make = QPushButton("Make the artwork")
            self.make.clicked.connect(self.start_art)
            self.send = QPushButton("Send the artwork to the PS5")
            self.send.clicked.connect(self.start_send)
            row.addWidget(self.make)
            row.addWidget(self.send)
            box.addLayout(row)
            box.addStretch()
            box = page
            self.status = text("Your files on the PC are only read. Your saves on the PS5 are kept.")
            self.bar = QProgressBar()
            self.bar.setRange(0, 1000)
            self.bar.setValue(0)
            self.halt = QPushButton("Stop")
            self.halt.setEnabled(False)
            self.halt.clicked.connect(self.stop)
            row = QHBoxLayout()
            row.addWidget(self.bar, 4)
            row.addWidget(self.halt, 1)
            box.addLayout(row)
            note = text("An unofficial port, not made or supported by the makers of Exiled Kingdoms.")
            note.setStyleSheet("color:#8c94a8;font-size:12px")
            path = game_file.find()
            if path:
                self.game.setText(str(path))
            self.found.setText("Found in Steam." if path else "Not found in Steam on this PC; please choose the folder.")
            self.folder.setText(self.memory.value("folder", "") or str(deck_install.data_folder() if deck else roomy(path)))

        def choose(self):
            path = QFileDialog.getExistingDirectory(self, "Folder of Exiled Kingdoms", self.game.text())
            if path:
                self.game.setText(path)
                self.found.setText("")

        def choose_folder(self):
            path = QFileDialog.getExistingDirectory(self, "Folder for the artwork", self.folder.text())
            if path:
                self.folder.setText(path)

        def choose_target(self):
            path = QFileDialog.getExistingDirectory(self, "Folder for the game", self.target.text())
            if path:
                path = Path(path)
                self.target.setText(str(path if not deck_install.available() or deck_install.ours(path) or not any(path.iterdir()) else path / "exiled-kingdoms-recompiled"))

        def choose_ready(self):
            path, _ = QFileDialog.getOpenFileName(self, "Enhanced artwork", self.ready.text() or str(Path.home()), "Enhanced artwork (*.pak)")
            if path:
                self.ready.setText(path)

        def start_deck(self):
            if self.need((self.game, "Choose your copy of the game."), (self.target, "Choose a folder for the file."),
                         *([(self.folder, "Choose a folder for the artwork, on the PS5 page.")] if self.art.isChecked() else [])):
                self.memory.setValue("deck", self.target.text().strip())
                self.begin(deck_here(self.game.text().strip(), self.target.text().strip(), self.art.isChecked(), self.folder.text().strip()))

        def start_install(self):
            if self.need((self.game, "Choose your copy of the game."), (self.target, "Choose a folder for the game.")):
                self.begin(install_here(self.game.text().strip(), self.target.text().strip(), self.art.isChecked() or self.ready.text().strip()))

        def begin(self, job):
            self.memory.setValue("host", self.host.text().strip())
            self.memory.setValue("port", self.port.value())
            self.memory.setValue("folder", self.folder.text().strip())
            self.busy(True)
            self.work = Work(job)
            self.work.step.connect(lambda t, p: (self.status.setText(t + "…"), self.bar.setValue(p)))
            self.work.end.connect(self.end)
            self.work.start()

        def need(self, *fields):
            for field, what in fields:
                if not field.text().strip():
                    QMessageBox.warning(self, TITLE, what)
                    return False
            return True

        def stop(self):
            if self.work:
                self.work.stop = True
                self.halt.setEnabled(False)

        def start(self):
            if self.need((self.game, "Choose your copy of the game."), (self.host, "Enter the address of the PS5.")):
                self.begin(send_game(self.game.text().strip(), self.host.text().strip(), self.port.value()))

        def start_art(self):
            if self.need((self.game, "Choose your copy of the game."), (self.folder, "Choose a folder for the artwork.")):
                self.begin(make_art(self.game.text().strip(), self.folder.text().strip()))

        def start_send(self):
            if self.need((self.folder, "Choose the folder of the artwork."), (self.host, "Enter the address of the PS5.")):
                self.begin(send_art(self.folder.text().strip(), self.host.text().strip(), self.port.value()))

        def busy(self, value):
            for w in (self.game, self.browse, self.host, self.port, self.folder, self.pick, self.make, self.send, self.go,
                      *self.extra):
                w.setEnabled(not value)
            self.halt.setEnabled(value)
            if deck_install.available() and self.art.isChecked():
                self.ready.setEnabled(False)
                self.find.setEnabled(False)

        def end(self, good, message):
            self.work.wait()
            self.work = None
            self.busy(False)
            self.bar.setValue(1000 if good else 0)
            self.status.setText(message)

        def closeEvent(self, event):
            if self.work:
                QMessageBox.information(self, TITLE, "Still working. Press Stop first, or wait until it has finished.")
                event.ignore()

    app = QApplication(sys.argv[:1])
    w = Setup()
    w.show()
    return app, w


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--send", metavar="ADDRESS", help="address of the PS5; works without the window")
    p.add_argument("--port", type=int, default=2121)
    p.add_argument("--game", help="exiledkingdoms.exe or its folder; found through Steam when left out")
    if deck_install.available():
        p.add_argument("--install", metavar="FOLDER", nargs="?", const=str(deck_install.default_folder()), help="install the game on this Steam Deck or Linux PC; works without the window")
        p.add_argument("--artwork", metavar="FILE", help="with --install: use this enhanced-art.pak, made on another PC")
        p.add_argument("--make-artwork", action="store_true", help="with --install: make the enhanced artwork here")
    a = p.parse_args()
    line = install_line if getattr(a, "install", None) else command_line if a.send else None
    if line:
        try:
            line(a)
        except (ValueError, artwork.Stopped, *console.all_errors) as e:
            sys.exit("Failed: " + console.explain(e))
        return
    app, _window = window()
    sys.exit(app.exec())


if __name__ == "__main__":
    multiprocessing.freeze_support()
    main()
