#!/usr/bin/env bash
# Rebuild HelloLts and the adapter jar against the user's own game archive (used only as a compile classpath).
set -euo pipefail
cd "$(dirname "$0")"
. ../config.sh
J=$JDK17
JAR=$EK_GAME
rm -rf classes adapter-classes; mkdir classes adapter-classes
"$J/bin/javac" -nowarn --release 17 -d classes HelloLts.java
OURS="gdx/com/badlogic/gdx/graphics/g2d/JekSprites.java OriginalGameBootHost.java GdxGlDispatch.java JekGl.java JekGlBridge.java GdxCoreShaderBootstrap.java JekInput.java JekFocus.java JekAmount.java JekHud.java JekPick.java JekScale.java JekGdx.java JekLevel.java JekPad.java JekDesk.java JekControllers.java JekCheats.java JekTrophies.java JekMenu.java JekDisplay.java JekArtShader.java JekHints.java JekPadFont.java JekAudio.java JekModes.java JekQuests.java"
X="--add-exports java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED"; T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
# usage: build EDITION GAME OUT. The same source for both copies of the game; only edition/ differs.
build() {
  mkdir -p "$3" "$T/$1"
  "$J/bin/javac" -nowarn --release 17 -cp "classes:$2" -d "$3" $OURS edition/$1/JekEdition.java
  # JekSorrow is compiled against the game classes as JekSorrowPatch changes them in memory; only our own classes are kept.
  "$J/bin/javac" $X -nowarn -d "$3" JekSorrowPatch.java JekQuestPatch.java
  "$J/bin/java" $X -cp "$3" JekSorrowPatch "$2" "$T/$1"
  "$J/bin/javac" -nowarn --release 17 -cp "$T/$1:$2" -d "$3" JekSorrow.java
}
build steam "$JAR" adapter-classes
build gog "$EK_GAME_GOG" adapter-classes/gog
rm adapter-classes/gog/{JekModes,'JekModes$Classes',JekGlBridge}.class # these are shared, see JekModes
"$J/bin/jar" --create --file jek-game-boot-087.jar -C adapter-classes .
