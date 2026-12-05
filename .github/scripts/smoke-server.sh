#!/usr/bin/env bash
# Start the dev server on a fresh world, wait for start-up, and fail on mixin/runtime errors or a hang.
# Usage: smoke-server.sh <log file> <timeout seconds> [extra JVM -D options...]
# On a hang, a thread dump is written to <log file>.threads.
set -u
log="$1"; timeout="$2"; shift 2
rm -rf run/world
mkdir -p run
echo "eula=true" > run/eula.txt
printf 'online-mode=false\nlevel-seed=circumnavigate\n' > run/server.properties

JAVA_TOOL_OPTIONS="${*:-}" ./gradlew runServer --args=nogui > "$log" 2>&1 &
errors='Caught exception in thread|NoSuchMethodError|AbstractMethodError|Mixin apply failed|InvalidInjectionException|InvalidMixinException|InjectionError|Exception in server tick loop|Encountered an unexpected exception|Exception generating new chunk|Requested chunk unavailable|BUILD FAILED'
status=hang
for i in $(seq 1 $((timeout / 2))); do
  if grep -q 'Done (' "$log"; then status=ok; break; fi
  if grep -qE "$errors" "$log"; then status=error; break; fi
  sleep 2
done
if [ "$status" = ok ]; then sleep 10; fi  # let a few more chunks generate around spawn
if [ "$status" = hang ]; then
  pid=$(pgrep -f 'devlaunchinjector|KnotServer' | head -1)
  [ -n "$pid" ] && jcmd "$pid" Thread.print > "$log.threads" 2>&1
fi
pkill -f java || true
sleep 3
echo "$status"
! grep -qE "$errors" "$log" && [ "$status" = ok ]
