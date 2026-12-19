#!/usr/bin/env bash
# Launches Minecraft with Eternia and fails if it crashes or never reaches the expected point.
#   server: boots a dedicated server; Eternia's smoke hook summons the Rig Test creature.
#   client: makes a world with the server, opens it in a client on a virtual screen, and requires
#           the model renderer to report that it drew the creature.
# Usage: smoke.sh server|client <seconds>
set -u
side=$1; limit=$2
mkdir -p run
echo "eula=true" > run/eula.txt   # CI-only test environment; the developer owns Minecraft.
printf 'online-mode=false\nlevel-seed=eternia\nspawn-protection=0\n' > run/server.properties

show() { grep -E "Mod List|Eternia [0-9]|Done \(|Eternia smoke|FATAL|ERROR|Exception|Caused by|crash report|blocks.png-atlas|Using graphics backend|integrated|quick|Quick|ignored arguments|Setting user|Loading|Preparing|joined|logged in|Saving|Stopping|Screen" "$1" | grep -v DEBUG | cut -c1-220 | head -60; }
fail() { echo "SMOKE $side FAILED: $1"; grep -v "ALSA lib" "$2" | tail -80 | cut -c1-220; exit 1; }
check_crash() {
  if [ -n "$(ls run/crash-reports 2>/dev/null)" ]; then echo "CRASH REPORT:"; cat run/crash-reports/* | head -150; exit 1; fi
  if grep -q "FATAL\|ModLoadingException\|Failed to start the minecraft server\|Exception in thread \"main\"" "$1"; then fail "fatal error in log" "$1"; fi
}

timeout --signal=TERM 240 ./gradlew runServer -Psmoke --no-daemon > smoke-server.log 2>&1
echo "--- server (exit $?; 124 = still running at the deadline, as intended)"; show smoke-server.log
check_crash smoke-server.log
grep -q "Done (" smoke-server.log || fail "server did not finish starting" smoke-server.log
grep -q "Eternia smoke: summoned rig_test" smoke-server.log || fail "Rig Test was not summoned" smoke-server.log
[ "$side" = server ] && { echo "SMOKE server OK"; exit 0; }

mkdir -p run/saves && rm -rf run/saves/smoke && cp -r run/world run/saves/smoke
# Skip first-launch screens that would wait for a click (accessibility onboarding, narrator, tutorials).
printf 'onboardAccessibility:false\nnarrator:0\ntutorialStep:none\nskipMultiplayerWarning:true\njoinedFirstServer:true\nsoundDevice:""\nrenderDistance:4\nsimulationDistance:5\nmaxFps:30\n' > run/options.txt
echo "--- client run files"; for f in $(find build/moddev -maxdepth 2 -type f -iname "*client*" 2>/dev/null | head -8); do echo "# $f"; grep -i "quickplay\|smoke" "$f" | head -5; done
LIBGL_ALWAYS_SOFTWARE=1 timeout --signal=TERM "$limit" xvfb-run -a -s "-screen 0 1280x720x24 +extension GLX +render -noreset" ./gradlew runClient -Psmoke --no-daemon > smoke-client.log 2>&1
code=$?
echo "--- client (exit $code)"; show smoke-client.log
check_crash smoke-client.log
grep -q "\-atlas" smoke-client.log || fail "client never loaded textures (graphics did not start)" smoke-client.log
grep -q "Eternia smoke: drew" smoke-client.log || fail "model renderer never drew the Rig Test creature" smoke-client.log
[ "$code" -eq 124 ] || fail "client exited early" smoke-client.log
echo "SMOKE client OK"
