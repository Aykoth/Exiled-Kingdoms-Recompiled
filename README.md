# Exiled Kingdoms Recompiled

![Platform](https://img.shields.io/badge/Platform-PS5%20%7C%20Steam%20Deck-003791) ![Version](https://img.shields.io/badge/Version-0.9.2%20beta-238636) ![License](https://img.shields.io/badge/License-GPL--3.0-blue) ![Assets](https://img.shields.io/badge/Assets-BYOA-orange) ![Title ID](https://img.shields.io/badge/Title%20ID-PPSA99879-8957e5)

An **unofficial** port that plays **your own copy** of Exiled Kingdoms, from Steam or GOG, on a PS5 that can run homebrew, and on the Steam Deck. It is the original game, on Java 17, with native graphics and sound and full controller support.

**No file of the game is included.** You need Exiled Kingdoms for PC: version 1.3.1210 from Steam or 1.3.1175 from GOG. This project is not affiliated with or endorsed by the game's developer, Valve, GOG or Sony.

> **v0.9.2 is a beta.** It was made and tested with one PS5 and one Steam Deck. Keep a copy of saves you care about, and please report problems in Issues.

## What it adds
- Controller play everywhere, with the button names on screen
- 1080p, or 4K as a choice (PS5)
- A larger HUD and larger windows for the TV
- Quick save and quick load
- **Enhanced artwork** (optional): sharper pictures at four times the size, made on your own PC from your own copy
- Trophies kept on the console (PS5; not PSN trophies)
- Optional cheats, always off when the game starts
- **Quests that could get stuck for good are repaired:** [every quest, every fix and where to look](QUEST-FIXES.md)

## Steam or GOG
Both copies work, and the port sees by itself which one you have. GOG's version is older, but its quests, maps and pictures are the same, so the quest fixes and the enhanced artwork work with it too. In this port, saves of one copy also work with the other. The original GOG version on a PC may not open saves made with the Steam version.

## PS5
1. Install `PPSA99879` from the release with your usual homebrew method (folder `/data/homebrew/PPSA99879`).
2. Start an FTP server on the PS5 and run **Setup** on your PC. It finds your copy from Steam or GOG, checks it and sends it to the console. Or copy `exiledkingdoms.exe` yourself to `/data/ek-java/exiledkingdoms.exe`.
3. Start the game. If the file is missing, not complete or another version, the TV says so, and the game starts by itself once the right file is there.

**4K:** Options, Display, Resolution; used from the next start. The console does not tell the game which TV is connected, so set it back to 1080p for a 1080p TV.

Tested on firmware 13.60 only. Saves are in `/data/ek-java/user`; logs are `/data/JEK004-*.log`.

## Steam Deck
**With a Windows PC** (everything in one file, with the artwork): in Setup, open the page **Steam Deck** and press **Make the file for the Steam Deck**. Copy the file to the Deck, right click it there and choose Extract, then right click `exiled-kingdoms.sh` in the new folder and choose Add to Steam. Do not share that file: your copy of the game is in it.

**On the Deck alone:**
1. Install Exiled Kingdoms from Steam, or from GOG (for example with Heroic). Setup looks in the usual folders; if it does not find the game, choose the folder there.
2. In desktop mode, download `…-Setup-SteamDeck.AppImage`, allow it to run (right click, Properties, Permissions, "Is executable") and open it.
3. Press **Install**. It checks your copy, installs the game, and adds it to Steam with its pictures. Then play in game mode.

To update, run a newer Setup and press Install again: saves and artwork stay. Without Setup: unpack `…-SteamDeck.tar.gz` and add its `exiled-kingdoms.sh` to Steam as a non-Steam game.

Tested on a Steam Deck. It may or may not work on other Linux PCs.

Saves are in `~/.local/share/exiled-kingdoms-recompiled`.

## Enhanced artwork
The artwork is not in the download, because it is made from the game's own pictures. Setup makes it on a PC from your copy, with the AI enlarger Real-ESRGAN. You need a graphics card with Vulkan, 15 GB of free space while it works (2.2 GB afterwards) and time: about an hour with a good graphics card. You can stop and go on later.

- **PS5:** in Setup on your PC, press **Make the artwork**, then **Send the artwork to the PS5**.
- **Steam Deck:** the file that Setup on Windows makes for the Deck already holds it. Or copy the finished `enhanced-art.pak` to the Deck and choose it in Setup there. That Setup can also make it on the Deck itself; by our measurement that takes about 3 hours, so plug it in.

The game uses the artwork from its next start; switch it in Options, Display, Artwork. Please do not share the finished file.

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
| Right stick left, right | Right stick left, right | Choose between several people or things in reach |
| L2 (tap) | L2 (tap) | Character |
| L2 + D-pad left, right | L2 + D-pad left, right | Companion, journal |
| Touchpad, or L2 + D-pad up | View, or L2 + D-pad up | Map |
| Options | Menu | Menu |
| Hold L3, hold R3 | Hold L3, hold R3 | Quick save, quick load |

## Technical details
| | PS5 | Steam Deck |
| --- | --- | --- |
| Game | the original program of your copy, unchanged: 1.3.1210 (Steam) or 1.3.1175 (GOG) | the same |
| Java | OpenJDK 17 (HotSpot), built for the console, interpreter only | Eclipse Temurin 17, with its normal compiler |
| Java memory | up to 128 MB | up to 768 MB |
| Graphics | OpenGL through [ps5-opengl](https://github.com/BlackBearRevived/ps5-opengl), no emulation | the Deck's own OpenGL driver |
| Resolution | 1080p, or 4K as a choice | the screen's own |
| Frame rate measured | 60 fps, in 1080p and in 4K | about 115 fps in a test of 24 areas |
| Sound | game music and effects, decoded with minimp3 | the same |
| Tested on | one PS5, firmware 13.60 | one Steam Deck |

- **How it works:** Exiled Kingdoms is a Java game made with libGDX (1.9.12 in the Steam copy, 1.9.8 in the one from GOG; the port has a fitting set of its own classes for each). The port starts the game's own program from your file and replaces only what sits below it: window, graphics, sound, controller and files. Nothing in your copy is changed.
- **Speed:** without a compiler, Java is slow on the console, so the heavy drawing work was moved from Java to native code, and many small draws are joined into a few large ones.
- **Enhanced artwork:** the pictures are enlarged four times with Real-ESRGAN (model x4plus) and stored as 415 BC7 textures in one file of 2.2 GB. The game swaps them in while it draws.
- **The right file:** the game file is checked before it starts. Another version or a damaged file gives a message, not a crash.

## What is next
- Support for the **Sorrow Mod**, a large fan-made mod of Exiled Kingdoms. It is released as an Android app, so it must first be studied how it can run here. As with the game, you would bring your own copy of the mod.
- Fixes for what players report in [Issues](https://github.com/Aykoth/Exiled-Kingdoms-Recompiled/issues)

## Source
- `port/`: the port. `Jek*.java` and `OriginalGameBootHost.java` run beside the game; `startup.cpp`, `dispatch.cpp` and the `.inc` files are the native part.
- `setup/`: Setup for Windows and for the Steam Deck (`python3 setup/setup.py`, needs PyQt6, NumPy and Pillow). `artwork.py` makes the enhanced artwork.
- `deck/`: the Steam Deck version. It uses none of the PS5 code.
- `patches/`: changes to the Java for the console.
- `docs/BUILD.md`: how to build everything.

## Credits
This port stands on the work of others:
- **BlackBear** ([ps5-opengl](https://github.com/BlackBearRevived/ps5-opengl), [ps5-native-app-boilerplate](https://github.com/BlackBearRevived/ps5-native-app-boilerplate)), with mpereiraesaa and mihawk-99
- **mateo-cogeanu** ([ps5-java25-homebrew](https://github.com/mateo-cogeanu/ps5-java25-homebrew))
- **John Törnblom** and contributors ([PS5 payload SDK](https://github.com/ps5-payload-dev/sdk))
- **Xintao Wang** and contributors ([Real-ESRGAN](https://github.com/xinntao/Real-ESRGAN)), nihui and Tencent (ncnn), for the enhanced artwork
- OpenJDK, Eclipse Temurin, libGDX, SDL, Mesa, minimp3, stb, zlib and the Cinzel font

The code was written with the help of AI (Claude), and the background artwork was made with AI.

## Licence
The source written for this port is GPL-3.0-or-later with an additional permission. Each part keeps its own licence; the list is in [licenses/NOTICES.md](licenses/NOTICES.md).
