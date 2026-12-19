#!/usr/bin/env bash
# Launches Minecraft with Eternia and fails if it crashes before the deadline.
# Usage: smoke.sh server|client <seconds>
set -u
side=$1; limit=$2
mkdir -p run && cd run
# CI-only test environment; the developer owns Minecraft.
echo "eula=true" > eula.txt
printf 'online-mode=false\nlevel-seed=eternia\nspawn-protection=0\n' > server.properties
cd ..
log=smoke-$side.log
if [ "$side" = client ]; then
  LIBGL_ALWAYS_SOFTWARE=1 timeout --signal=TERM "$limit" xvfb-run -a -s "-screen 0 1280x720x24 +extension GLX +render -noreset" ./gradlew runClient --no-daemon > "$log" 2>&1
else
  timeout --signal=TERM "$limit" ./gradlew runServer --no-daemon > "$log" 2>&1
fi
code=$?
echo "exit code $code (124 = still running at the deadline, which is what we want)"
grep -E "Mod List|Done \(|Eternia|Glory|FATAL|ERROR|Exception|Caused by|Crash|crash report|Created: .* atlas|Sound engine|Reloading ResourceManager" "$log" | grep -v "DEBUG" | head -80
reports=$(ls run/crash-reports 2>/dev/null | wc -l)
if [ "$reports" -gt 0 ]; then echo "CRASH REPORT FOUND"; cat run/crash-reports/* | head -120; exit 1; fi
if grep -q "FATAL\|Exception in thread \"main\"\|Failed to start the minecraft server\|ModLoadingException\|No working graphics backend\|Could not create any graphics" "$log"; then echo "FATAL ERROR IN LOG"; exit 1; fi
if [ "$side" = server ] && ! grep -q "Done (" "$log"; then echo "SERVER DID NOT FINISH STARTING"; tail -60 "$log"; exit 1; fi
if [ "$side" = client ] && ! grep -q "Created: .*atlas" "$log"; then echo "CLIENT NEVER LOADED TEXTURES (graphics did not start)"; grep -E "backend|GLX|Vulkan|OpenGL" "$log" | head; exit 1; fi
if [ "$code" -ne 124 ]; then echo "GAME EXITED EARLY"; tail -60 "$log"; exit 1; fi
echo "SMOKE $side OK"
