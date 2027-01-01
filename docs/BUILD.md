# Building

Copy `config.example.sh` to `config.sh` and fill it in. The game file is only used as a compile classpath and is never copied.

- `port/build-java.sh`: the Java part. Works from this repository alone (plus JDK 17 and your game).
- `port/build-host-native.sh`: the native part for a Linux PC, for testing (needs SDL2, and the libGDX source that `get-ps5-parts.sh` fetches into `PS5_WORK`). `port/host-test/run.sh` then runs the game with a scripted controller.
- `port/get-ps5-parts.sh NEW_FOLDER`: fetches and builds what the PS5 program needs: Java 17 for the console, the payload SDK, libGDX's and zlib's sources. Every download has a fixed version.
  Needs git, curl, unzip, Python 3.12, autoconf, GNU make (also as `gmake`), clang and LLVM 21. Then put the folder into `config.sh`.
- `port/build-ps5.sh`: the PS5 program (`port/ps5-build/eboot.bin`). The first time it runs `prepare-ps5.py`, which makes Java and the libraries linkable (`port/ps5-prepared`). The graphics SDK
  (`PS5_GRAPHICS`: ps5-opengl with SDL2 built on it, folders `gl`, `sdl2` and `licences`) has to be there already.
- `port/package.py OUTPUT_DIR`: the install package, with licences and this source. Load the settings first: `set -a; . ./config.sh; set +a`. For a new version raise the number in `param.json`,
  `HelloLts.java`, `startup.cpp`, `build-java.sh` and `host-test/run.sh`.
- `port/art/start-screens.py start-screens.zip`: the messages of the first start (`package.py` runs it). `port/art/make-art.py` makes the home screen pictures. Both need Python with numpy and Pillow.
- `port/host-test/start-test.sh DIR` builds a Linux test of the first-start screen.

## Setup
The enlarger is `realesrgan-ncnn-vulkan` from release v0.2.5.0 of xinntao/Real-ESRGAN (Windows and Linux packages); `AI` is its folder.
- Windows: `setup/windows/make-bc7.sh` (on Linux, with clang and lld) makes `setup/bc7.dll`; then on Windows `setup/windows/build.ps1 -Work DIR -Python python.exe -Ai AI`.
- Steam Deck: `setup/linux/build.sh PYTHON AI APPIMAGETOOL Exiled-Kingdoms-Recompiled-Deck.tar.gz OUT.AppImage`, after `deck/build.sh`. The released one uses Python 3.14.11 of python-build-standalone 20261215.
