#!/usr/bin/env bash
# usage: interface-order.sh SOURCE_DIR WORK_DIR(with Ord.class); prints an order for JekScale.CLASSES in which no class is loaded before its change
S=$1; O=$2; . "$(dirname "$0")/../../config.sh"; J=$JDK17/bin
G=$EK_GAME; L=$(sed -n 's/.*String CLASSES="\(.*\)";/\1/p' $S/JekScale.java)
for i in $(seq 300); do
  r=$($J/java -Xint --add-opens java.base/java.lang=ALL-UNNAMED -cp "$O:$S/adapter-classes:$S/classes:$G" Ord "$L" 2>&1 | grep -E '^(MOVE|OK)|Caused' | tail -1)
  case "$r" in OK) echo "$L"; exit;; MOVE*) set -- $r
    [ "$2" = "$prev3" ] && [ "$3" = "$prev2" ] && { echo "cycle $2 $3" >&2; exit 1; }; prev2=$2; prev3=$3
    L=$(python3 -Ic 'import sys;l=sys.argv[1].split();a,b=sys.argv[2:];l.remove(a);l.insert(l.index(b),a);print(*l)' "$L" $2 $3);; *) echo "stopped: $r" >&2; exit 1;; esac
done; echo "no order found" >&2; exit 1
