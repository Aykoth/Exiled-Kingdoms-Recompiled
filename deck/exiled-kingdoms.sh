#!/bin/sh
# Starts the game. Add this file to Steam as a non-Steam game.
cd "$(dirname "$(readlink -f "$0")")" || exit 1
unset LD_PRELOAD   # Steam's overlay library upsets Java's own start
exec java/bin/java -Xmx32m -cp start.jar Start
