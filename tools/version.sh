#!/usr/bin/env bash
# Prints the version of the commit you are on. The rules are in docs/VERSIONS.md.
#   tools/version.sh main   ->  0.12.3            (3 merges since the section in version.txt began)
#   tools/version.sh test   ->  0.12-test.0a00fbf (a branch that is not in main yet: uses up no number)
set -euo pipefail
cd "$(dirname "$0")/.."
section() { git show "$1:version.txt" 2>/dev/null | head -1 | cut -d' ' -f1; }   # empty where the file does not exist yet
now=$(section HEAD)
[[ $now =~ ^[0-9]+\.[0-9]+$ ]] || { echo "version.txt must start with a number like 0.12, then the section's name" >&2; exit 1; }
if [ "${1:-}" != main ]; then echo "$now-test.$(git rev-parse --short=7 HEAD)"; exit; fi
[ "$(git rev-parse --is-shallow-repository)" = false ] || { echo "needs the full history (fetch-depth: 0)" >&2; exit 1; }
# Main's own steps only (--first-parent): one merged pull request is one step. The section began at the
# oldest step in a row that has this number, so correcting the section's name does not start again.
start=
for step in $(git log --first-parent --diff-merges=first-parent --format=%H HEAD -- version.txt); do
  [ "$(section "$step")" = "$now" ] || break
  start=$step
done
echo "$now.$(git rev-list --first-parent --count "$start..HEAD")"
