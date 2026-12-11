#!/bin/sh
# Regenerates the 1.12.2 entity sources from the 1.20.1 ones (except the hand-written bases). Run from the repo root.
set -e
SRC=../exofall-1201/src/main/java/com/bromax/exofall/entity
DST=src/main/java/com/bromax/exofall/entity
SOUNDS=${SOUNDS:-/tmp/claude-1000/s/657891297656/scratchpad/sounds1122.txt}
for f in $(cd $SRC && find . -name "*.java"); do
  case $f in *SelfTest.java|*PetJobTest.java|*Boat*.java|./mob/Bug.java|./mob/FlyingBug.java|./mob/BugSounds.java|./mob/Hideable.java) continue;; esac
  python3 tools/entity_1122.py $SRC/$f $DST/$f $SOUNDS
  python3 tools/switch_1122.py $DST/$f > /dev/null
  python3 tools/patterns_1122.py $DST/$f > /dev/null
  python3 tools/fixups_1122.py $DST/$f
done
