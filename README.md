# Exiled Kingdoms Recompiled

An **unofficial** port that plays **your own Steam copy** of Exiled Kingdoms on a PS5 that can run homebrew, and on the Steam Deck. It is the original game, on Java 17, with native graphics and sound and full controller support.

**No file of the game is included.** You need Exiled Kingdoms for PC from Steam, version 1.3.1210. This project is not affiliated with or endorsed by the game's developer, Valve or Sony.

> **v0.9.0 is a beta.** It was made and tested with one PS5 and one Steam Deck. Keep a copy of saves you care about, and please report problems in Issues.

## What it adds
- Controller play everywhere, with the button names on screen
- 1080p, or 4K as a choice (PS5)
- A larger HUD and larger windows for the TV
- Quick save and quick load
- Trophies kept on the console (PS5; not PSN trophies)
- Optional cheats, always off when the game starts

## PS5
1. Install `PPSA99879` from the release with your usual homebrew method (folder `/data/homebrew/PPSA99879`).
2. Start an FTP server on the PS5 and run **Setup** on your PC. It finds your Steam copy, checks it and sends it to the console. Or copy `exiledkingdoms.exe` yourself to `/data/ek-java/exiledkingdoms.exe`.
3. Start the game. If the file is missing, not complete or another version, the TV says so, and the game starts by itself once the right file is there.

**4K:** Options, Display, Resolution; used from the next start. The console does not tell the game which TV is connected, so set it back to 1080p for a 1080p TV.

Tested on firmware 13.60 only. Saves are in `/data/ek-java/user`; logs are `/data/JEK004-*.log`.

## Steam Deck
1. Install Exiled Kingdoms in Steam.
2. In desktop mode, unpack the Deck package, for example into your home folder.
3. In Steam: Games, Add a Non-Steam Game, Browse, `exiled-kingdoms.sh`. Then play in game mode.

Saves are in `~/.local/share/exiled-kingdoms-recompiled`.

## Controls
| PS5 | Steam Deck | |
| --- | --- | --- |
| Cross | A | Attack, select |
| Circle | B | Back |
| Square, Triangle, L1, R1 | X, Y, L1, R1 | Skills 1 to 4 |
| L2 with the same | L2 with the same | Skills 5 to 8 |
| D-pad | D-pad | Quick items |
| L2 + Cross | L2 + A | Heal |
| R2 | R2 | Interact, Take All, main button of a window |
| L2 (tap) | L2 (tap) | Character |
| L2 + D-pad left, right | L2 + D-pad left, right | Companion, journal |
| Touchpad | View | Map |
| Options | Menu | Menu |
| Hold L3, hold R3 | Hold L3, hold R3 | Quick save, quick load |

## Source
- `port/`: the port. `Jek*.java` and `OriginalGameBootHost.java` run beside the game; `startup.cpp`, `dispatch.cpp` and the `.inc` files are the native part.
- `port/art-hd/`: makes enlarged pictures from your own copy. Do not share the result.
- `setup/`: Setup for PC (`python3 setup/setup.py`, needs PyQt6).
- `deck/`: the Steam Deck version. It uses none of the PS5 code.
- `patches/`: changes to the Java for the console.
- `docs/BUILD.md`: how to build everything.

## Credits
This port stands on the work of others:
- **BlackBear** ([ps5-opengl](https://github.com/BlackBearRevived/ps5-opengl), [ps5-native-app-boilerplate](https://github.com/BlackBearRevived/ps5-native-app-boilerplate)), with mpereiraesaa and mihawk-99
- **mateo-cogeanu** ([ps5-java25-homebrew](https://github.com/mateo-cogeanu/ps5-java25-homebrew))
- **John Törnblom** and contributors ([PS5 payload SDK](https://github.com/ps5-payload-dev/sdk))
- OpenJDK, Eclipse Temurin, libGDX, SDL, Mesa, minimp3, stb, zlib and the Cinzel font

The code was written with the help of AI (Claude), and the background artwork was made with AI.

## Licence
The source written for this port is GPL-3.0-or-later with an additional permission. Each part keeps its own licence; the list is in [licenses/NOTICES.md](licenses/NOTICES.md).
