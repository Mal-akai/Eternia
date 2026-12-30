# How Noxys, Aristotle (ChatGPT) and Claude work on Eternia

This repository is the single source of truth. Anything not here doesn't exist yet.

## Creator naming preference

Address and refer to the creator as **GOD** or **Noxys** only. Both Aristotle (ChatGPT) and Claude must follow this in chat, project documents, changelogs, issues, pull requests, and handoffs. Do not use the creator's personal name. This is a communication preference, not a change to any fictional character or the repository's commit history.

## Roles

- **Noxys**: creator and final authority on lore, design and balance. Approves every pull request.
- **Aristotle (ChatGPT)**: visual design, original 3D models and textures, art previews and asset validation; also lore, Word definitions and canon review. Preserve existing GUI icons unless Noxys requests a redesign.
- **Claude**: lead gameplay and engine coding, renderer/rig and animation contracts, registration, integrating approved art, builds, tests and technical review. Do not block gameplay work waiting for art; use clearly marked developmental assets until art is approved.

## Rules

1. **Never commit straight to `main`.** Every task gets its own branch, named `who/task`, e.g. `claude/dragon-combat` or `aristotle/word-batch-1`.
2. **One task, one pull request.** The description says what changed, why, how it was tested, and what is still provisional.
3. **Noxys approves, then it merges.** Claude reviews any code change before Noxys merges it.
4. **Don't edit the same files in parallel.** Before starting, check open pull requests. If your task touches files in someone else's open PR, wait or coordinate in that PR.
5. **Every merged change adds a `docs/CHANGELOG.md` entry**: date, author, files changed, tests run, open questions.
6. **Lore lives in `Eternia_Foundations.md`** and changes only with Noxys's explicit approval. Proposals go in `docs/Decision_Register.md`, labelled PROPOSAL.
7. **The automatic build must pass.** GitHub Actions compiles the mod and runs `taoTest` and `modelTest` on every push. A red build is not merged.
8. **No third-party art, sounds, models or code** without written permission. Edited or recoloured third-party art still counts as third-party. See the provenance audit in `docs/CHANGELOG.md`.
9. **No game binaries, world saves, player data or secrets** in the repository.
10. **Adding a new section of the mod? Raise the number in `version.txt`** and name the section there. For fixes and small changes leave it alone. See [VERSIONS.md](VERSIONS.md).

## Getting a test build

Finished versions are on **Releases**, the newest marked **Latest**. Every other branch that passes has its newest jar on the [Test builds](https://github.com/Mal-akai/Eternia/releases/tag/test-builds) page.

If the launch tests failed or are still running: open the repository's **Actions** tab, click the newest green run, and download **Eternia-jar** under *Artifacts*.
