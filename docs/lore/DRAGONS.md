# Dragons of Eternia

Facts marked **CANON** come from GOD/Noxys. Everything marked **PROPOSAL** was written by Claude on GOD/Noxys's instruction ("you can invent their culture", 24 Dec 2026). It describes the culture that grew up after the Dragon Wars, and GOD/Noxys or Aristotle can change any of it. The old world's culture is kept in `docs/Claude_Handoff.md` §4 and the archived issues. Tensura's dragon intrinsics are the design reference for physiology (CANON direction). The wording and numbers here are Eternia's own.

## The two above all (CANON)
- **The Mother** is the source of all dragons, and she is their **High Queen**, the highest rank there is. Her whole ability and purpose is to make dragons. She can give birth to any dragon she wants, including a dragon designed only to kill a particular enemy.
- **Ragnar, Dragon King of Destruction, Ruler of Dragons**, is the strongest dragon alive. He could kill The Mother if he wanted to, but she could create a dragon designed to kill him. Ragnar respects her. He took the title **King**, not High King, because he knows she still stands above them all.
- The balance between them is deterrence, not hierarchy by force. That is the spine of dragon politics.
- **Light and Darkness** (from earlier canon) are the first dragons and the ancestors of every lineage. *PROPOSAL:* they were The Mother's first children, made as opposites so that every later dragon would sit somewhere between growth and consumption.

## Player dragons and demons are half-bloods (CANON)
- A player who chooses Dragonkind or Demonkind is a **half-blood**: they have the race's powers while looking, so to speak, human.
- **Half-dragons show horns, wings, a tail and scales (CANON direction: GOD/Noxys, 24 Dec 2026, "force them to have dragon characteristics like wings and a tail and maybe scales"; horns added the same day).** *PROPOSAL (how much):* the face and build stay human. The horns, the tail and patches of scales (cheekbones, shoulders, spine, forearms, shins) always show. The wings hang folded down the back like a cloak until Dragon Wings unfolds them. Their colour follows the Tao affinity of the player's Word, and fire is the default.
- *PROPOSAL (demons):* a half-demon keeps a human face and build, with marks on the skin that spread with every tier. See [DEMONKIND.md](../DEMONKIND.md#marks).
- Art: `tools/generate_half_dragon.py` draws every texture; the model is `eternia.race.client.HalfDragonModel`. `-Deternia.dragonlook=true` takes test pictures in a singleplayer world.

## Dragon Physiology: the half-blood's intrinsic package
*Direction is CANON (Dragon Eye, Dragon Claw, Dragon Wings, Dragon Breath and more, modelled on Tensura's dragon intrinsics). The breakdown below is a PROPOSAL.*

| Skill | Kind | What it does |
|---|---|---|
| **Dragon Scales** | passive | Armour that grows with Tao rank, and resistance to the dragon's own element. |
| **Dragon Body** | passive | A larger, denser frame: more health and strength, slightly bigger than a human. |
| **Dragon Eye** | toggle | Sees in the dark and spots living things through walls nearby. Range grows with rank. Costs nothing to hold, but bright light dazzles for a moment. |
| **Dragon Claw** | active | The hands harden into claws. Unarmed strikes rend for a short time, and a raking swipe hits everything in front. |
| **Dragon Wings** | active | Wings unfold from the back for real flight: a controllable glide with flaps, and a slow hover. Drains stamina while flapping. |
| **Dragon Breath** | active | A cone of the dragon's element (fire, frost, lightning and so on) from the mouth. Costs Tao, with a long cooldown. |
| **Dragon's Presence** | active | Dragon aura. Creatures weaker than you falter, slow down and may flee. Stronger ones notice you. |
| **Dragonification** | ultimate | Full transformation into a dragon of their own element for a short time. It unlocks with rank and growth, not at the start. |

### Dragonification
*Built 30 Dec 2026. All of it is a PROPOSAL, with first playtest numbers.*
- **How to get it:** **True Flight**, and **40 trained ranks** or a free soul. Then unlock it in Codex > Racial.
- **For 30 seconds** (40 once mastered) you are a real dragon, and everyone sees it. **80 Mana, 3 minutes recharge.** Cast again to change back early.
- **Stronger:** +30% health, +20% melee damage, +10% speed, +4 armour, free flight without Stamina, 1 block more reach. Dragon Breath reaches **13 blocks** (9) for 12 damage (10), Tail Sweep **5 blocks** (3). Your own element does **half damage** to you. Whatever you hold adds to your bite as usual.
- **Weaker:** the body is **2 blocks wide**, so it is easy to hit and does not fit through doors. It needs open space to begin. Afterwards you are **worn out for 10 seconds** (Weakness and Slowness).
- **The look** is a wild dragon's, smaller, in your element. The build shows what you trained most: guard is a **Tank**, speed a **Blitzer**, strength a **Reaver**, and a free soul is a **Powerhouse**. The numbers are the same for all.
- Code: `eternia.race.DragonForm`, drawn by `eternia.race.client.DragonFormClient`. `-Deternia.dragonform=true` takes test pictures. The playtest menu has a button under Races.

Limits: half-bloods feel hunger more (a dragon body runs hot), and Dragon's Presence makes stealth around animals harder while it is active.

## Demon Physiology (direction CANON; skill names PROPOSAL)
Tiers, Virtues, Sins and the common births: [DEMONKIND.md](../DEMONKIND.md).
- **Energy Body:** demons are made of energy. They have a much larger mana pool, regenerate it fast, and control it finely.
- **Mana Is Life (CANON):** at 0 mana a demon loses health very fast, then dies. Respawn is on, so managing energy is up to the player.
- **Dematerialize (CANON):** ghost form. Physical damage passes through you; only magical damage harms you, and it hits **twice as hard**. It drains mana while held.
- **Materialize:** stepping back into the body. *PROPOSAL:* a short shimmer during which you can't attack.
- **Mana Sense:** feels nearby mana and Tao as pressure.

## Humankind (direction CANON; details PROPOSAL)
- **Mastery,** modelled on Tensura's skill proficiency: every skill gains mastery as you use it. Humans gain mastery twice as fast as any other race, and unlock their ability's skills twice as fast. Skills level up to 100 and get stronger, faster and cheaper, with big buffs at 1, 10, 25, 50, 75 and 100. Abilities evolve at 100; only a rare few skills do.
- **The Wish (CANON):** every human gets one extra random skill or ability, of random rarity and category, that benefits them. Because of Dark's wish for a fun world, some are goofy.

## The new dragon culture after the Dragon Wars (PROPOSAL)
- **The Accord of Ash.** The Dragon Wars ended without a winner. The Accord split the world:
  - dragons keep the high places, the deep wilds and the storm coasts;
  - humanity keeps its walled lands and the roads between them.
  
  Breaking the Accord is a matter for the King, not for whichever dragon is hungry. Most dragons keep it, and young ones test it.
- **Ragnar's Throne.** Ragnar rules from the Throne of Cinders, a mountain the war burned hollow. He governs by strength, keeps the Accord because he chose to, and settles disputes by letting dragons fight each other under his watch rather than starting wars.
- **The Cradle.** The Mother lives in the Cradle, a place no living dragon will map. Every dragon is, in a way, her child. Hatchlings are brought there once, or at least promised to her, and harming a clutch of eggs is the one crime every dragon punishes, whatever its lineage.
- **Aeries.** Dragons live in family territories called aeries. An aerie is ranked by its eldest dragon's Tao and by the size of its **hoard**, which is mostly Tao-rich crystals and ores, not coins. A hoard is a dragon's reputation made visible.
- **Rank by challenge.** A dragon rises in rank by the Rite of Ascension: a witnessed duel against a stronger dragon that ends at yielding, not at death. Killing in a Rite brings shame on the killer. Rank is also earned by growth: by eating, by time, and by deeds.
- **Names.** A dragon has a hatching name, an aerie name, and a **deed-name** that others give it (Ragnar's is "of Destruction"). Using a dragon's deed-name before you have earned the right is an insult.
- **Half-bloods.** Half-bloods are a product of the Accord: treaty marriages, old bargains, and the occasional curiosity of The Mother herself. Full dragons call them **Emberkin**, and the word is half affection and half contempt. Humans aren't sure they trust them either. In the Chaos era half-bloods are the bridge, the ones who can walk into an aerie and a city alike.
- **Draconic.** Dragons speak Draconic, a language of vowels that rumble below what human ears can hear. Emberkin understand it by instinct, but they speak it with a human accent that full dragons find funny.

## Ranks (from the old tabletop design, kept as benchmarks)
The ranks run Wyrmling, Youngling, Adept, Prime, Alpha, Elder, Noble, Warlord and Titan, up to King/Queen. See `docs/Claude_Handoff.md` §4 for Tao thresholds and signature skills. Ranks are benchmarks, not caps. The High Queen sits above the whole ladder.
