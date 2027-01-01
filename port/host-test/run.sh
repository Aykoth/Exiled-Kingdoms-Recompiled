#!/usr/bin/env bash
# usage: run.sh <user dir> <script file>; runs the original game offscreen with a scripted pad
cd "$(dirname "$0")/.."
. ../config.sh; J=$JDK17/bin
SDL_VIDEODRIVER=offscreen exec $J/java -Xcheck:jni --add-opens=java.base/jdk.internal.loader=ALL-UNNAMED --add-exports=java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED -Xint -Xmx${MX:-128m} ${JEK_ART:+-Djek.art=$JEK_ART} ${JEK_HUD:+-Djek.hud=$JEK_HUD} ${JEK_OPTS:-} -Djek.script="$2" -Djava.library.path=$PWD/host-native -cp "$PWD/host-stub:$PWD/jek-game-boot-086.jar:$EK_GAME" JekModes "$1"
