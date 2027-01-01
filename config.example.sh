# Copy to config.sh (never committed) and fill in.
JDK17=/usr/lib/jvm/java-17-openjdk-amd64          # a Java 17 JDK for the PC
EK_GAME="$HOME/Exiled Kingdoms/exiledkingdoms.exe" # your own copy of the game, from Steam
EK_GAME_GOG="$HOME/GOG/exiledkingdoms.exe"      # and from GOG; both are only read, to compile against
# Only for the PS5 program; see docs/BUILD.md
LLVM_HOME=/usr/lib/llvm-21
PS5_WORK=      # the folder port/get-ps5-parts.sh filled
ZLIB_SOURCE=   # PS5_WORK/third_party/zlib-1.3.2
PS5_GRAPHICS=  # the graphics SDK package (ps5-opengl and SDL2)
JDK17_DECK= # for deck/build.sh: Temurin 17 JDK for Linux
