# The buffs every ability always gives

Asked for by GOD/Noxys, 30 Dec 2026: "abilities should give some passive buffs aswell". **Every number, and which Word has which buff, is a first draft by Claude.** Code: `eternia.progress.Buffs` (numbers), `ability_buffs.json` (which Word has what), `BuffTest` (launch check).

| When | What an ability gives, with no key and no cost |
|---|---|
| **Level 1** | Its **first buff** |
| **Level 25** | A **second buff** |
| **Every level** | Both grow |
| **Level 100** | An ability that **can't evolve** also gains the special passive of its theme, such as "Fire no longer burns you". The others get theirs by evolving, as before |

- **Rarity counts for half of the growth, level for the other half.** A new Rare ability gives the least, a Transcendent one at level 100 the most.
- **Evolving never makes a buff smaller:** an evolved ability keeps both buffs whole although its level starts again at 1.
- They are **percentages, added** to what else raises the same stat ([SCALING.md](SCALING.md)). Two buffs against one blow are added too.
- A **null field** switches them off, except health.
- Every ability has them, old characters too. Players are told once in chat, and see them on the ability cards and under **Codex > Skills > Always on**.

| Buff | Least | Most | | Buff | Least | Most |
|---|---|---|---|---|---|---|
| Health | 10% | 40% | | Movement speed | 5% | 15% |
| Less damage taken | 4% | 12% | | Jump strength | 10% | 30% |
| Strikes hit harder | 6% | 25% | | Dodge chance | 2% | 8% |
| Attack speed | 5% | 20% | | Pushed back less | 15% | 60% |
| Critical chance | 3% | 12% | | Noticed from less far | 15% | 50% |
| Accuracy | 5% | 20% | | Healing on you | 15% | 50% |
| Arrows and thrown weapons | 8% | 30% | | Less from fire, or from cold | 20% | 60% |
| Strikes given back | 5% | 20% | | Less from magic and elements | 6% | 20% |
| Skills hit harder | 4% | 15% | | Less from poison and withering | 20% | 60% |
| Skills recharge faster | 4% | 15% | | Less from falling | 25% | 80% |
| Skills cost less | 5% | 20% | | Moving in water / breath | 20% / 50% | 80% / 300% |
| Mining speed | 10% | 40% | | | | |

## Beyond the fight

Asked for by GOD/Noxys, 30 Dec 2026: "abilitys should tie into other systems we make ... being better at forging or enchanting like everything should work together". Every ability also gives **one of these from level 1**, chosen by its Word (`"craft"` in the same file). They grow like the buffs. Code: `eternia.progress.Crafts`. **First draft by Claude, every number too.**

| Gives | Least | Most | Words |
|---|---|---|---|
| **Forging is easier**, as if your smith rank were higher | 1 rank | 4 ranks | Fortify, Heat, Kindle, Pierce, Push, Repel, Shape, Split, Temper |
| **Enchanting leaves the magic ink unused** | 10% | 40% | Echo, Emit, Focus, Guide, Mark, Radiate, Reflect, Seal, Silence, Thunder |
| **One more from ores and fallen stars** | 6% | 30% | Corrode, Dissolve, Gather, Pull, Quake, Resonate, Shrink, Uncover |
| **One more monster part** | 8% | 35% | Disrupt, Hide, Hunt, Lure, Propel, Reveal, Roar, Sense, Sever, Weaken |
| **One more from ripe crops and wild plants** | 10% | 50% | Absorb, Hasten, Mend, Nourish, Release, Surge |
| **Plants near you grow faster** | 40% | 200% | Bloom, Breathe, Grow, Purify, Restore |
| **Extreme heat and cold tire you slower** | 15% | 60% | Cool, Cushion, Disperse, Exhale, Freeze, Glide, Insulate, Lift, Shelter, Slow |
| **Gear you use grows its soul faster** | 15% | 75% | Balance, Bind, Endure, Guard, Pivot, Still, Ward |

An ore picked up whole with Silk Touch never gives a second one. A forged piece keeps the rank it was begun with.

A new Word needs a line in `ability_buffs.json`, or its abilities give nothing and the launch check fails.
