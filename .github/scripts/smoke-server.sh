#!/usr/bin/env bash
# Start the dev server on a fresh world, wait for spawn generation, and fail on mixin/runtime errors or a hang.
# Usage: smoke-server.sh <log file> [extra JVM -D options...]
set -u
log="$1"; shift
rm -rf run/world
mkdir -p run
echo "eula=true" > run/eula.txt
printf 'online-mode=false\nlevel-seed=circumnavigate\n' > run/server.properties

JAVA_TOOL_OPTIONS="${*:-}" ./gradlew runServer --args=nogui > "$log" 2>&1 &
errors='Mixin apply failed|InvalidInjectionException|InvalidMixinException|InjectionError|Exception in server tick loop|Encountered an unexpected exception|Requested chunk unavailable|BUILD FAILED'
for i in $(seq 1 240); do
  if grep -q 'Done (' "$log"; then echo "Server started ($log)"; break; fi
  if grep -qE "$errors" "$log"; then echo "Server failed ($log)"; break; fi
  sleep 2
done
# Let a few more chunks generate around spawn after start-up.
sleep 10
pkill -f java || true
sleep 3
! grep -qE "$errors" "$log" && grep -q 'Done (' "$log"
