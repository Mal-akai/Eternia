# Eternia

**An original fantasy RPG and world simulation mod for Minecraft.**

Eternia brings the world of Noxys's original fantasy setting into Minecraft: a primordial world where souls, Tao, hidden Words, magic, martial arts, dragons and player-driven history shape how civilizations grow.

> **Early development / experimental builds.** Features are being integrated and tested. Expect incomplete systems, balance changes, visual placeholders and breaking changes. Use a disposable test world, not a valued survival save.

## What Eternia is building

- **Soul and Word progression:** a hidden verb defines a soul's potential; an ability is a coherent group of related skills. Systemus helps mortals learn and develop their powers without granting full divine authority.
- **Character creation:** a first-join experience in the White Room, with starting choices, related abilities and a background.
- **Magika and martial arts:** distinct resource pools, bodily training, mana circuits, learned techniques and spells.
- **Dragonkind and artifacts:** original creatures, dragon equipment, crafting, crystals, relics and other native content.
- **A living world:** a primordial world with evolving civilizations, realms, ecology, local weather and a history shaped by the players. These larger simulation systems are long-term goals.

These are design pillars, not a list of features guaranteed to work in the latest download. The [development backlog](https://github.com/Mal-akai/Eternia/issues/1) and [open issues](https://github.com/Mal-akai/Eternia/issues) track ongoing work.

## Try a development build

| Requirement | Target |
| --- | --- |
| Minecraft | 26.3 |
| Mod loader | NeoForge 26.3.0.119 (check the selected build) |
| Java | 25 |
| Dependencies | Standalone Eternia; no Tensura dependency |

The integration branch is [`claude/progression`](https://github.com/Mal-akai/Eternia/tree/claude/progression). The default branch may be behind that work.

1. Open [Actions](https://github.com/Mal-akai/Eternia/actions) and select a successful **Build Eternia** run from the integration branch.
2. If the run has an **Eternia-jar** artifact, download and extract it (GitHub sign-in may be required).
3. Install the matching NeoForge/Minecraft version and put the Eternia JAR in the mods folder. Client and server must use the same build.
4. Create a fresh test world. Record the exact build number when reporting problems.

Development artifacts are temporary and may contain unfinished or failing gameplay. A passing build does not guarantee every feature works. Published releases, when available, are listed in [Releases](https://github.com/Mal-akai/Eternia/releases).

## Help build Eternia

You do not need to be a programmer. Playtesting, bug reports, original art, audio, lore and balancing feedback are welcome.

- [Report a bug or suggest content](https://github.com/Mal-akai/Eternia/issues/new/choose).
- [Follow development](https://github.com/Mal-akai/Eternia/issues).
- [Read the contribution guide](CONTRIBUTING.md).

### Build from source

Use a JDK 25 installation. From the repository root on the intended development branch:

```bash
./gradlew build
```

On Windows, use `gradlew.bat build`. The JAR is produced under `build/libs/`. The [CI workflow](https://github.com/Mal-akai/Eternia/blob/claude/progression/.github/workflows/build.yml) defines the current automated tests.

[Historical V0.10 technical notes](https://github.com/Mal-akai/Eternia/blob/98ead58b0b3a2ceaf288ab5ef0314436bba69d13/README.md) are preserved as a versioned reference; they describe an older prototype and are not the current gameplay guide.

## About the project

Eternia is created and directed by **Noxys**. Development uses AI-assisted coding, content creation and review alongside human playtesting and feedback. The project is experimental; reported bugs and constructive suggestions help us make it better.

Eternia is an independent Minecraft mod and is not affiliated with Mojang or Microsoft. A public repository allows people to follow development; do not assume a redistribution or reuse license until the project owner publishes one.
