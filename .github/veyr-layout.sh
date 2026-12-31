#!/usr/bin/env bash
# CI only: uses a uniquely named generated world. Never /capital rebuild.
set -euo pipefail
mkdir -p run run/saves veyr-screens
test ! -e run/veyr-layout-ci
test ! -e run/veyr-layout-roster.txt
echo eula=true > run/eula.txt
printf 'online-mode=false\nlevel-name=veyr-layout-ci\nlevel-seed=eternia\nspawn-protection=0\npause-when-empty-seconds=-1\nview-distance=5\nsimulation-distance=5\n' > run/server.properties
launch_server() {
  local stage=$1 duration=$2
  if ! timeout --signal=TERM "$duration" ./gradlew runServer -PveyrLayoutCheck --no-daemon > "veyr-$stage.log" 2>&1; then
    tail -120 "veyr-$stage.log"; return 1
  fi
  grep -E 'Veyr layout|Done \(|Saving|Stopping' "veyr-$stage.log" | tail -40
}
launch_server fresh 1050
grep -q 'Veyr layout FRESH OK' veyr-fresh.log
test -s run/veyr-layout-roster.txt
launch_server restart 480
grep -q 'Veyr layout RESTART OK' veyr-restart.log
test ! -e run/saves/veyr-layout-ci
cp -r run/veyr-layout-ci run/saves/veyr-layout-ci
printf 'onboardAccessibility:false\nnarrator:0\ntutorialStep:none\nskipMultiplayerWarning:true\njoinedFirstServer:true\nsoundDevice:""\nrenderDistance:5\nsimulationDistance:5\nmaxFps:30\n' > run/options.txt
Xvfb :99 -screen 0 1280x720x24 +extension GLX +render -noreset >/dev/null 2>&1 &
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1
xvfb=$!
touch veyr-client.log
capture() {
  tail -n +1 -F veyr-client.log 2>/dev/null | while read -r line; do
    case "$line" in
      *"Eternia UI step "*)
        name=$(echo "$line" | sed -E 's/.*Eternia UI step ([^ ]+).*/\1/'); sleep 1
        import -display :99 -window root "veyr-screens/$name.png"
        ;;
    esac
  done
}
capture &
watcher=$!
# Capture a diagnostic image even if Quick Play stops on an unexpected screen.
( for i in $(seq 1 24); do sleep 25; import -display :99 -window root "veyr-screens/diagnostic.png" 2>/dev/null || true; done ) &
diagnostic=$!
trap 'kill "$watcher" "$diagnostic" "$xvfb" 2>/dev/null || true' EXIT
if ! timeout --signal=TERM 720 ./gradlew runClient -Pworld=veyr-layout-ci -PveyrLayoutTour --no-daemon > veyr-client.log 2>&1; then
  grep -i quickplay build/moddev/clientRunProgramArgs.txt || true; tail -100 veyr-client.log; exit 1
fi
grep -E 'Veyr layout|Eternia UI step' veyr-client.log
grep -q 'Veyr layout WALK OK' veyr-client.log
grep -q 'Veyr layout TOUR OK' veyr-client.log
for name in palace-throne palace-council palace-gallery palace-kitchen bastion-exterior bastion-watch bastion-training; do
  test -s "veyr-screens/$name.png"
done
