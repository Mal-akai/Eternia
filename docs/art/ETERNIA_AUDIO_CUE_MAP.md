# Eternia original audio palette — first playtest bank

Art-only contribution for Noxys and Claude. 29 registered resource-pack sound names, 32 original synthesized mono 48 kHz Ogg Vorbis assets. No sampled audio, existing game audio, melodies or third-party licenses. The assets are ready to be called; **gameplay trigger integration is not included**. Do not claim the automatic cues already play.

## Direction
- White Room: an almost silent, timeless space; periodic low harmonic breath, small watery impacts, distant chimes. The One need not speak aloud in alpha. Preserve subtitle dialogue.
- Systemus: clear, tactile, short bronze/glass notes, restrained progression cues. Confirmation resolves upward; switching off/denied is distinct, not loud or punitive.
- Physical: dry movement, weight and impact, never magical chimes just because a move is powerful.
- Magika: brighter structured charge and release, with a specific effect sound when relevant.
- Tao: deep pressure and controlled low-frequency release. No generic spell sound for all Tao actions. Nth, Word authority and character-specific major powers will need distinct later authored audio.
- Avoid playing a generic cast, a theme sound, an impact and a UI ding all at once. One primary cue per meaningful stage; capped secondary layers.

## Hook contract

All IDs below are namespaced under `eternia:`. Volume values are **initial tuning suggestions**, not final balance. Use the ordinary game sliders/sound categories and subtitles. Mono positional ability/world sounds should be heard at the real origin; local-only feedback must not broadcast to other players. Play one cue on the *accepted* action, not every tick, particle, packet or failed attempt.

| Event | Trigger | Suggested source / start volume |
|---|---|---|
| white_room.ambience | Client enters the White Room; repeat one 16s loop; stop on exit, disconnect, world change, or mute. The asset is periodic; the caller owns looping. | Ambient, local, 0.45–0.7 |
| white_room.ripple | Meaningful footstep/water ripple, three same-event variants; separate jump/landing strength in volume. No per-tick spam. | Ambient / blocks, 0.25–0.55 |
| white_room.approach | First approach to the figure in a visit, not every UI reopen. | Ambient, local, 0.6 |
| white_room.wish_select | Accepted choice, not hover. | UI, local, 0.65 |
| white_room.wish_confirm | Actual successful confirmation. | UI, local, 0.75 |
| white_room.wish_reroll | Server accepts the reroll. | UI, local, 0.65 |
| codex.open | Open the Codex once. | UI, local, 0.55 |
| codex.select | Deliberate tab/choice navigation, no hover sounds. | UI, local, 0.45 |
| codex.denied | Invalid attempt or insufficient resources; throttled. | UI, local, 0.5 |
| progress.point_spend | A successful point allocation. | UI, local, 0.7 |
| progress.skill_unlock | A skill actually becomes available. | UI, local, 0.75 |
| progress.skill_mastery | A mastery threshold/new tier, distinct from ordinary skill use. | UI, local, 0.75 |
| ability.toggle_on / ability.toggle_off | Confirmed server toggle state changes (not repeated maintenance or reconnect). | UI, local, 0.65 |
| ability.physical_cast | Real physical action (two equivalent variants). | Players, positional, 0.6–0.9 |
| ability.physical_impact | Impact at confirmed hit point, if not already covered by cast. | Players, positional, 0.65–0.9 |
| ability.magika_charge / ability.magika_cast | Actual charge stage / committed Magika cast; charge cue only for charge-capable moves. | Players, positional, 0.65–0.85 |
| ability.tao_charge / ability.tao_cast | Actual Tao buildup / release; not automatic every tick. | Players, positional, 0.65–0.9 |
| effect.barrier | Barrier forms, no recurring sound from passive mitigation. | Players, positional, 0.7 |
| effect.heal | Successful healing event, not every regeneration tick. | Players, positional, 0.6 |
| effect.fire / effect.frost / effect.lightning | Corresponding effect begins or impacts; avoid duplicate generic cast layers. | Players, positional, 0.6–0.85 |
| effect.resonance | Actual vibration/sonic/resonance operation, not every nearby entity. | Players, positional, 0.65 |
| effect.absorb | Actual absorption or capture; not an arbitrary resistance or damage negation. | Players, positional, 0.65 |
| ascension.begin / ascension.complete | Real ascension begins / succeeds. Distinct start and completion, never normal leveling or ordinary death. | Ambient, local or event participants, 0.7–0.9 |

For multiplayer authoritative actions, choose either the server's broadcast or a locally confirmed cue, never both to the same client. Respect separate audio settings, prevent duplicate cues, cap simultaneous combat impacts, and suppress sustained loop audio when the player leaves the relevant realm. Prefer consistent pitch (approximately 0.95–1.05 for repeated impacts) to randomizing semantic cues. A cooldown refusal can use codex.denied until a dedicated refusal hook is appropriate. Progression cues should not imply a new power was granted until the server confirms this.

## Test in Minecraft
Rebuild the mod branch, reload assets, and use commands as an operator:
```
/playsound eternia:white_room.ambience ambient @s ~ ~ ~ 1 1
/playsound eternia:white_room.ripple ambient @s ~ ~ ~ 1 1
/playsound eternia:progress.skill_unlock player @s ~ ~ ~ 1 1
/playsound eternia:ability.magika_cast player @s ~ ~ ~ 1 1
/playsound eternia:ability.tao_cast player @s ~ ~ ~ 1 1
/playsound eternia:effect.resonance player @s ~ ~ ~ 1 1
/playsound eternia:ascension.complete ambient @s ~ ~ ~ 1 1
/stopsound @s ambient eternia:white_room.ambience
```

Confirm sound categories, subtitles, audible cues and spatial attenuation. Test ambience with the actual looping client sound implementation (repeat delay zero, no overlap) and movement at two render distances. Review on headphones and ordinary speakers at default Minecraft settings. Asset validation checks decoded peaks, RMS, format and loop boundary, not subjective in-game loudness. No voice recordings, music tracks or copyrighted source audio were used.

Regenerate from repository root: `python tools/generate_eternia_sounds.py` (requires numpy/scipy and ffmpeg with libvorbis).
