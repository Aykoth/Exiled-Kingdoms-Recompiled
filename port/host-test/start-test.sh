#!/usr/bin/env bash
# Builds host-test/start-test.cpp with zlib's minizip into the folder given.
set -euo pipefail
cd "$(dirname "$0")"; . ../../config.sh; M=$ZLIB_SOURCE/contrib/minizip; O=$1; mkdir -p $O
for f in unzip ioapi;do cc -O2 -w -I$M -c $M/$f.c -o $O/$f.o;done
c++ -std=c++20 -O1 -Wall -DUNZIP="\"$M/unzip.h\"" $(pkg-config --cflags sdl2) start-test.cpp $O/unzip.o $O/ioapi.o -lz -lGL $(pkg-config --libs sdl2) -o $O/start-test
