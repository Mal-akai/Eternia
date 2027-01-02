# Beastkind

GOD/Noxys, 2 Jan 2027: "anything animal should be beastkind which is the half animal half human so like pure born wearwolves merfolk stuff like that", and "make beastkind as a racial choice too". **The list, every number and every name here is Claude's, not confirmed.** Code: `eternia.race.BeastKind`, looks in `eternia.race.client.BeastParts`.

**Beastkind** is the fourth body to pick in the White Room. Everybody of Beastkind jumps a little higher and falls softer, and starts with the technique **Animal Instinct**. The race wheel lands on one of eight births, all equally likely:

| Birth | Always | Bad | First skill | Second skill |
| --- | --- | --- | --- | --- |
| **Werewolf** | Hits harder at night | Golden weapons hurt twice as much | **Beast Form**: 30 seconds bigger, faster, stronger | **Howl** |
| **Merfolk** | **Breathes water**, swims fast, water heals | Dries out after 5 minutes on land | **Siren Song**: enemies forget you | **Breaking Wave** |
| **Catfolk** | **Sees in the dark**, falls never hurt | 1 heart fewer, weaker hits while wet | **Pounce** | **Cat Scratch** |
| **Bearfolk** | **5 more hearts**, heavy paws | Slow, hungry | **Bear Hug** | **Short Hibernation**: heals 40% |
| **Hawkfolk** | **Flies from the first day** | 3 hearts fewer | **Hawk Wings** | **Talon Dive** |
| **Foxfolk** | Small and quick | 2 hearts fewer | **Fox Fire** | **Foxy Double**: enemies go for your copy |
| **Rabbitfolk** | **Fastest feet**, jumps 2 blocks, lucky | 3 hearts fewer | **Lucky Foot** | **Moon Hop** |
| **Minotaur** | **Hits 30% harder below half health** | Arrows hurt a quarter more | **Horn Charge** | **Earthshaker** |

- **The first skill comes with the birth.** The second is unlocked in Codex > Racial.
- **Higher form:** after slaying 150 monsters any of Beastkind becomes an **Alpha**: 2 hearts, stronger hits, 5% faster.
- **`/races off werewolf`** takes one off the wheel, **`/races on werewolf`** brings it back. Operators only.
- Zombies, dragon hearts and blood don't change Beastkind. Children inherit the birth of one parent.

## For developers

- The journal's `race` is `beast` for all of them; the birth is `beastBirth`, the roll waiting in the White Room `beastOffer`. Shown as `beast:0:werewolf`.
- The ears, tails, horns, hooves and wings are cut from Minecraft's own animal textures, so there is no new texture.
- Launch test: "beastkind OK, 8 births". Short run: `DEMON_ONLY=1 ./gradlew runServer -Psmoke`. Pictures: `-Deternia.dragonlook=true -Deternia.dragonbirths=true -Deternia.beasts=true` in a calm world (`-Pworld=NAME`).
- To remove one for good, delete its line in `BeastKind`, its parts in `BeastParts` and its two skills in `race_skills.json`.
