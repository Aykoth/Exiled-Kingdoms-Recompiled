#!/usr/bin/env bash
# usage: quickload.sh <scratch dir>; loads the save in <scratch dir>/user, quick loads it and prints where the time went
X=$1; cd "$(dirname "$0")/.."; [ -f $X/s.txt ] && echo quit >> $X/s.txt && sleep 4
: > $X/s.txt; (nohup setsid host-test/run.sh $X/user $X/s.txt > $X/run.log 2>&1 </dev/null &)
for i in $(seq 60); do sleep 1; grep -q '> net.fdgames.a.f' $X/run.log && break; done; sleep 2
printf '%s\n' "wait 60" "press 12 3" "wait 15" "press 0 4" "wait 70" "press 0 4" "wait 300" "loadprof" "press 8 45" "wait 300" "shot $X/q1.ppm" >> $X/s.txt
for i in $(seq 70); do sleep 1; grep -q 'LP DONE' $X/run.log && break; done; grep '^LP' $X/run.log
