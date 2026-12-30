# Version numbers

Requested by GOD/Noxys, 30 Dec 2026: the middle number goes up when a section is added to the mod.

| What gets merged into `main` | Version | What you do in your branch |
| --- | --- | --- |
| **A new section** (death system, city, demonkind) | 0.12.4 becomes **0.13.0** | **Change the line in [`version.txt`](../version.txt)**: next number, then the section's name, e.g. `0.13 City and decorations` |
| **A fix or a small change** | 0.12.4 becomes **0.12.5** | **Nothing** |
| **Not merged yet** (test build) | no number | Nothing |

- **What counts as a section?** Something a player would call a new part of the mod. More items, spells or fixes for a part that exists already are a small change.
- **Never write the last number yourself.** It counts the merges since the section began.
- **If `version.txt` conflicts,** someone else's section got in first. Keep their number, and give yours the next one up.
- **Several finished sections merged as one pull request** are one step up. Name the biggest.
- A version whose launch tests fail is not published, so a number can be missing from the list.

## Where the jars are

- **The mod:** the release marked **Latest**, <https://github.com/Mal-akai/Eternia/releases/latest>.
- **Unmerged work:** one page, <https://github.com/Mal-akai/Eternia/releases/tag/test-builds>, with one jar per branch, named after the branch. A branch's next build replaces its jar. In the game its version reads like `0.12-test.0a00fbf` (the commit).

Releases named `build-…` (V0.11.301 to V0.11.7xx) are from before this rule. `tools/version.sh` works the number out and `.github/workflows/build.yml` publishes it.
