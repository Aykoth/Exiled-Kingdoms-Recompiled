"""Exiled Kingdoms Recompiled - Setup for PC. Without a window: setup.py --send ADDRESS [--port 2121] [--game FILE]"""
import argparse
import sys

import console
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


def window():
    from PyQt6.QtCore import QSettings, Qt, QThread, pyqtSignal
    from PyQt6.QtWidgets import (QApplication, QFileDialog, QHBoxLayout, QLabel, QLineEdit, QMessageBox, QProgressBar,
                                 QPushButton, QSpinBox, QVBoxLayout, QWidget)

    class Work(QThread):
        step = pyqtSignal(str, int)
        end = pyqtSignal(bool, str)

        def __init__(self, game, host, port):
            super().__init__()
            self.game, self.host, self.port, self.stop = game, host, port, False
            self.last = None

        def tell(self, text, done, total):
            now = (text, 100 * done // max(total, 1))
            if now != self.last:
                self.last = now
                self.step.emit(*now)

        def run(self):
            try:
                def reading(done, total):
                    if self.stop:
                        raise console.Stopped()
                    self.tell("Checking your copy of the game", done, total)
                path = game_file.locate(self.game)
                game_file.check(path, reading)
                self.tell("Connecting to the PS5", 0, 1)
                with console.connect(self.host, self.port) as ftp:
                    result = console.send(ftp, path, self.tell, lambda: self.stop)
                self.end.emit(True, "Done. You can start the game on the PS5." if result == "sent"
                              else "The PS5 already has this file. You can start the game.")
            except console.Stopped:
                self.end.emit(False, "Stopped. Nothing was changed on the PS5.")
            except Exception as e:
                self.end.emit(False, console.explain(e))

    class Setup(QWidget):
        def __init__(self):
            super().__init__()
            self.setWindowTitle(TITLE)
            self.resize(680, 520)
            self.setStyleSheet("""
                QWidget { background: #1b1d2c; color: #e8edf5; font-size: 14px; }
                QLineEdit, QSpinBox { background: #12131e; border: 1px solid #45485f; border-radius: 8px; padding: 10px; }
                QPushButton { background: #262940; border: 1px solid #45485f; border-radius: 8px; padding: 11px 16px; }
                QPushButton:hover { border-color: #e27c4e; }
                QPushButton:disabled { color: #788393; }
                QPushButton#go { background: #b5552f; border: 0; color: white; font-weight: bold; }
                QPushButton#go:disabled { background: #4a4d60; }
                QProgressBar { border: 1px solid #45485f; border-radius: 5px; text-align: center; }
                QProgressBar::chunk { background: #b5552f; border-radius: 4px; }""")
            self.memory = QSettings("ek-recompiled", "setup")
            self.work = None
            box = QVBoxLayout(self)
            box.setContentsMargins(24, 22, 24, 22)
            box.setSpacing(12)

            def text(t):
                w = QLabel(t)
                w.setWordWrap(True)
                box.addWidget(w)
                return w
            text("<b style='font-size:21px'>Exiled Kingdoms <span style='color:#e27c4e'>Recompiled</span></b><br>"
                 "Sends your own copy of the game to the PS5. Install the port on the PS5 first.")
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
            box.addStretch()
            self.status = text("Your files on the PC are only read. Your saves on the PS5 are kept.")
            self.bar = QProgressBar()
            self.bar.setValue(0)
            box.addWidget(self.bar)
            self.go = QPushButton("Send the game to the PS5")
            self.go.setObjectName("go")
            self.go.clicked.connect(self.start)
            box.addWidget(self.go)
            note = text("An unofficial port, not made or supported by the makers of Exiled Kingdoms.")
            note.setStyleSheet("color:#8c94a8;font-size:12px")
            path = game_file.find()
            if path:
                self.game.setText(str(path))
            self.found.setText("Found in Steam." if path else "Not found in Steam on this PC; please choose the folder.")

        def choose(self):
            path = QFileDialog.getExistingDirectory(self, "Folder of Exiled Kingdoms", self.game.text())
            if path:
                self.game.setText(path)
                self.found.setText("")

        def start(self):
            if self.work:
                self.work.stop = True
                self.go.setEnabled(False)
                return
            game, host = self.game.text().strip(), self.host.text().strip()
            if not game or not host:
                QMessageBox.warning(self, TITLE, "Choose your copy of the game and enter the address of the PS5.")
                return
            self.memory.setValue("host", host)
            self.memory.setValue("port", self.port.value())
            self.busy(True)
            self.work = Work(game, host, self.port.value())
            self.work.step.connect(lambda t, p: (self.status.setText(t + "…"), self.bar.setValue(p)))
            self.work.end.connect(self.end)
            self.work.start()

        def busy(self, value):
            for w in (self.game, self.browse, self.host, self.port):
                w.setEnabled(not value)
            self.go.setText("Stop" if value else "Send the game to the PS5")
            self.go.setEnabled(True)

        def end(self, good, message):
            self.work.wait()
            self.work = None
            self.busy(False)
            self.bar.setValue(100 if good else 0)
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
    a = p.parse_args()
    if a.send:
        try:
            command_line(a)
        except (ValueError, *console.all_errors) as e:
            sys.exit("Failed: " + console.explain(e))
        return
    app, _window = window()
    sys.exit(app.exec())


if __name__ == "__main__":
    main()
