"""Sends the game file or the enhanced artwork to the PS5 over FTP (ftpsrv). Nothing else on the console is touched: saves stay."""
import hashlib
from ftplib import FTP, all_errors, error_perm, error_reply

FOLDER = "/data/ek-java"
GAME = "exiledkingdoms.exe"
ART = "enhanced-art.pak"


class Stopped(Exception):
    pass


def connect(host, port=2121):
    ftp = FTP()
    ftp.connect(host, port, timeout=30)
    ftp.login()
    try:                         # ftpsrv decrypts programs when they are read; ask for the stored bytes instead
        if "enabled" in ftp.sendcmd("SELF"):
            ftp.sendcmd("SELF")
    except error_perm:
        pass
    ftp.cwd("/data")
    return ftp


def entries(ftp, folder):
    """Names in a folder with their type and size."""
    lines, result = [], {}
    ftp.retrlines("LIST " + folder, lines.append)
    for line in lines:
        f = line.split(None, 8)
        if len(f) == 9 and f[0][0] in "-dl":
            result[f[8]] = (f[0][0], int(f[4]) if f[4].isdigit() else -1)
    return result


def delete(ftp, path):
    try:
        ftp.delete(path)
    except error_reply as e:     # ftpsrv answers 226 instead of 250
        if not str(e).startswith("226"):
            raise


def digest(ftp, path, step):
    h = hashlib.sha256()

    def take(chunk):
        h.update(chunk)
        step(len(chunk))
    ftp.retrbinary("RETR " + path, take, 1 << 18)
    return h.hexdigest()


def send(ftp, local, progress=lambda text, done, total: None, stopped=lambda: False, name=GAME):
    """Returns 'sent' or 'present'."""
    target = FOLDER + "/" + name
    part = target + ".part"      # renamed only when it is whole and compared
    size = local.stat().st_size

    def counter(text):
        done = 0

        def step(n):
            nonlocal done
            done += n
            if stopped():
                raise Stopped()
            progress(text, done, size)
        return step
    h = hashlib.sha256()
    with local.open("rb") as f:
        while chunk := f.read(1 << 20):
            h.update(chunk)
    want = h.hexdigest()
    if entries(ftp, "/data").get("ek-java", ("", 0))[0] != "d":
        ftp.mkd(FOLDER)
    there = entries(ftp, FOLDER)
    if there.get(name) == ("-", size) and digest(ftp, target, counter("Comparing the file on the PS5")) == want:
        return "present"
    try:
        step = counter("Sending")
        with local.open("rb") as f:
            ftp.storbinary("STOR " + part, f, 1 << 18, lambda chunk: step(len(chunk)))
        if digest(ftp, part, counter("Checking what arrived")) != want:
            raise OSError("The file on the PS5 is not the same as the one on this PC. Please try again.")
        if name in there:
            delete(ftp, target)
        ftp.rename(part, target)
    except BaseException:
        try:                     # the connection may be in the middle of a transfer, so use a new one
            with connect(ftp.host, ftp.port) as again:
                delete(again, part)
        except all_errors:
            pass
        raise
    return "sent"


def explain(error):
    if isinstance(error, (ConnectionRefusedError, TimeoutError)):
        return "The PS5 does not answer. Is it on, is ftpsrv running, and are the address and port right?"
    if isinstance(error, error_perm):
        return f"The PS5 refused: {error}"
    return str(error) or type(error).__name__
