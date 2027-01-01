#!/usr/bin/env bash
# Rebuild HelloLts and the adapter jar against the user's own game archive (used only as a compile classpath).
set -euo pipefail
cd "$(dirname "$0")"
. ../config.sh
J=$JDK17
JAR=$EK_GAME
rm -rf classes adapter-classes; mkdir classes adapter-classes
"$J/bin/javac" -nowarn --release 17 -d classes HelloLts.java
"$J/bin/javac" -nowarn --release 17 -cp "classes:$JAR" -d adapter-classes gdx/com/badlogic/gdx/graphics/g2d/*.java OriginalGameBootHost.java GdxGlDispatch.java JekGl.java JekGlBridge.java GdxCoreShaderBootstrap.java JekInput.java JekFocus.java JekAmount.java JekHud.java JekPick.java JekScale.java JekGdx.java JekLevel.java JekPad.java JekDesk.java JekControllers.java JekCheats.java JekTrophies.java JekMenu.java JekDisplay.java JekArtShader.java JekHints.java JekPadFont.java JekAudio.java JekModes.java JekQuests.java
# JekSorrow is compiled against the game classes as JekSorrowPatch changes them in memory; only our own classes are kept.
X="--add-exports java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED"; T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
"$J/bin/javac" $X -nowarn -d adapter-classes JekSorrowPatch.java JekQuestPatch.java
"$J/bin/java" $X -cp adapter-classes JekSorrowPatch "$JAR" "$T"
"$J/bin/javac" -nowarn --release 17 -cp "$T:$JAR" -d adapter-classes JekSorrow.java
"$J/bin/jar" --create --file jek-game-boot-086.jar -C adapter-classes .
