#!/usr/bin/env python3
"""Writes eternia/registry/word_kits.json and universal_skills.json (data powers, see eternia.word.SpecPowers).
PROVISIONAL BALANCE. Edit here, rerun, commit both outputs."""
import json, os

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'eternia', 'registry')

def A(name, desc, cost, cd, target, theme, steps, en='', stage=1, range=None, radius=None):
    a = {'name': name, 'desc': desc, 'cost': cost, 'cd': cd, 'target': target, 'theme': theme, 'do': steps, 'stage': stage}
    if en: a['en'] = en
    if range: a['range'] = range
    if radius: a['radius'] = radius
    return a

def cap(name, desc, cost, cd, target, theme, steps, **k):
    return A(name, desc, cost, cd, target, theme, steps, stage=2, **k)

S, W, B, R, D, P, J = 'minecraft:slowness', 'minecraft:weakness', 'minecraft:blindness', 'minecraft:resistance', 'minecraft:darkness', 'minecraft:speed', 'minecraft:jump_boost'
STR, REG, GLOW, LEV, POI, WIT, FAT = 'minecraft:strength', 'minecraft:regeneration', 'minecraft:glowing', 'minecraft:levitation', 'minecraft:poison', 'minecraft:wither', 'minecraft:mining_fatigue'
NV, INV, SF, HASTE, FR, WB, DG, NAU = 'minecraft:night_vision', 'minecraft:invisibility', 'minecraft:slow_falling', 'minecraft:haste', 'minecraft:fire_resistance', 'minecraft:water_breathing', 'minecraft:dolphins_grace', 'minecraft:nausea'
PAR, FEAR, BB, EXP, COR, LS, FORE, ABS, ECHO, STEAD, DOOM, SANC, IMB, SUP, PB, MB, STRN, SHR = [
    'eternia:' + x for x in 'paralysis fear black_burn exposed corroded last_stand foresight absorbing echoing steadfast doomed sanctuary imbued suppressed physical_barrier magic_barrier strengthen shrunk'.split()]

K = {}
def kit(word, *abilities, fuel='mana'):
    K[word] = {'fuel': fuel, 'abilities': list(abilities)}

# ---- Previously unrollable verbs (#50 B) ----
kit('BREATHE',
    A('Deep Breath', 'Draw a full breath: Stamina returns and you can breathe underwater.', 15, 20, 'self', 'WIND', [['stamina', 40], ['self', WB, 30]], 'Restores far more.'),
    A('Exhale', 'Breathe out a gale that throws back everything in front of you.', 20, 8, 'cone', 'WIND', [['damage', 3, 'WIND'], ['push', 1.6, 0.3]], 'Wider and harder.', radius=6),
    cap('Breath of Life', 'You and allies near you breathe new life: heal and Regeneration.', 50, 60, 'allies', 'NATURE', [['heal', 10], ['effect', REG, 8, 1]], radius=8))
kit('SHELTER',
    A('Lean-to', 'Raise a shelter of Tao over yourself: damage reduced.', 20, 20, 'self', 'EARTH', [['self', R, 8, 0], ['shield', 6]], 'Stronger shelter.'),
    A('Harbor', 'Shelter allies near you.', 30, 30, 'allies', 'LIGHT', [['effect', R, 8, 0], ['effect', MB, 8, 0]], 'Wider.', radius=8),
    cap('Sanctuary', 'A sanctuary nothing hostile can comfortably stand in.', 70, 90, 'area', 'LIGHT', [['effect', S, 6, 2], ['effect', W, 6, 1], ['self', SANC, 10, 0], ['push', 1.2, 0.2]], radius=7))
kit('PROPEL',
    A('Launch', 'Propel yourself forward through the air.', 15, 5, 'self', 'WIND', [['dash', 2.4, 0.6]], 'Further.'),
    A('Propel', 'Fling what you look at away from you.', 20, 6, 'aimed', 'WIND', [['push', 2.6, 0.6], ['damage', 3, 'WIND']], 'Much further.'),
    cap('Skybreak', 'Hurl everything around you into the sky.', 60, 45, 'area', 'WIND', [['lift', 1.4], ['damage', 6, 'WIND'], ['effect', SF, 1, 0]], radius=7))
kit('UNCOVER',
    A('Reveal', 'Everything nearby is revealed through walls.', 10, 20, 'area', 'LIGHT', [['effect', GLOW, 15, 0]], 'Further and longer.', radius=24),
    A('Expose', 'Uncover a weakness: your target takes more damage.', 20, 15, 'aimed', 'LIGHT', [['effect', EXP, 8, 1], ['effect', GLOW, 8, 0]], 'Stronger.'),
    cap('Laid Bare', 'Every foe around you is exposed and cannot hide.', 50, 60, 'area', 'LIGHT', [['effect', EXP, 10, 1], ['effect', GLOW, 10, 0], ['effect', W, 10, 0]], radius=12))
kit('STILL',
    A('Stillness', 'Your target is stilled: it can barely move.', 20, 12, 'aimed', 'ICE', [['effect', S, 4, 3], ['effect', FAT, 4, 1]], 'Longer.'),
    A('Calm', 'Creatures around you stop hunting you.', 25, 30, 'area', 'WATER', [['forget', 16], ['effect', S, 3, 1]], 'Wider.', radius=12),
    cap('Absolute Stillness', 'Everything around you freezes in place.', 70, 90, 'area', 'ICE', [['effect', PAR, 3, 0], ['effect', S, 6, 4], ['freeze', 4]], radius=8))

# ---- The rest of the canon list, given direct verb powers ----
kit('CREATE',
    A('Shape', 'Create a shell of hardened Tao around you.', 25, 25, 'self', 'TAO', [['shield', 8], ['self', PB, 10, 0]], 'Thicker.'),
    A('Conjure Blade', 'Create a blade of Tao in your hands: hit harder.', 30, 30, 'self', 'TAO', [['self', IMB, 20, 1], ['self', STR, 20, 0]], 'Stronger.'),
    cap('Genesis', 'Pure creation floods out: you and allies are restored.', 90, 120, 'allies', 'LIGHT', [['heal', 20], ['cleanse'], ['effect', REG, 10, 2]], radius=10))
kit('ERASE',
    A('Strike Out', 'Erase part of your target: heavy unblockable damage.', 40, 20, 'aimed', 'DARK', [['damage', 12, 'SPACE']], 'Erases more.'),
    A('Unmake', 'Erase all effects from you.', 20, 30, 'self', 'DARK', [['cleanse'], ['selfheal', 4]], 'Also heals more.'),
    cap('Blank Page', 'Erase the presence of everything near you: blinded, forgotten, torn.', 90, 120, 'area', 'DARK', [['damage', 14, 'SPACE'], ['effect', B, 5, 0], ['forget', 24]], radius=8))
kit('REVISE',
    A('Amend', 'Revise your wounds: heal.', 25, 15, 'self', 'LIGHT', [['selfheal', 8], ['cleanse']], 'Heals more.'),
    A('Rewrite', 'Revise your target: it is weakened and exposed.', 25, 15, 'aimed', 'TAO', [['effect', W, 8, 1], ['effect', EXP, 8, 0]], 'Stronger.'),
    cap('Second Draft', 'Revise the battle: you are restored and foes near you weakened.', 80, 120, 'area', 'TAO', [['effect', W, 10, 2], ['effect', DOOM, 6, 0]], radius=8))
kit('OVERCOME',
    A('Grit', 'Overcome pain: Resistance and Stamina.', 20, 20, 'self', 'PHYSICAL', [['self', R, 10, 0], ['stamina', 30]], 'Stronger.'),
    A('Break Through', 'Charge through what is in front of you.', 25, 10, 'cone', 'PHYSICAL', [['dash', 1.8, 0.2], ['damage', 6, 'NONE', 'attack'], ['push', 1.2, 0.3]], 'Harder.', radius=4),
    cap('Unbowed', 'Nothing can stop you: Last Stand, Strength and cleanse.', 60, 120, 'self', 'PHYSICAL', [['cleanse'], ['self', LS, 15, 0], ['self', STR, 15, 1]]), fuel='stamina')
kit('NURTURE',
    A('Tend', 'Nurture yourself and allies: Regeneration.', 20, 20, 'allies', 'NATURE', [['effect', REG, 8, 0]], 'Stronger.', radius=6),
    A('Grow', 'Nurture your body: health and saturation.', 20, 30, 'self', 'NATURE', [['selfheal', 6], ['self', 'minecraft:saturation', 1, 0]], 'More.'),
    cap('Garden of Life', 'A field of life: allies heal greatly.', 70, 90, 'allies', 'NATURE', [['heal', 16], ['effect', REG, 12, 2], ['cleanse']], radius=10))
kit('SIMULATE',
    A('Foresee', 'Simulate the fight ahead: Foresight.', 25, 30, 'self', 'TAO', [['self', FORE, 15, 0]], 'Longer.'),
    A('Decoy', 'Simulate yourself elsewhere: invisible and forgotten.', 30, 40, 'self', 'TAO', [['self', INV, 8, 0], ['forget', 16]], 'Longer.'),
    cap('Perfect Simulation', 'Every outcome simulated: Foresight, speed and strength.', 80, 120, 'self', 'TAO', [['self', FORE, 20, 1], ['self', P, 20, 1], ['self', STR, 20, 1]]))
kit('FLOURISH',
    A('Bloom', 'Flourish: Regeneration and Absorption.', 20, 20, 'self', 'NATURE', [['self', REG, 8, 0], ['shield', 4]], 'More.'),
    A('Overgrowth', 'Vines burst out around you and slow foes.', 25, 15, 'area', 'NATURE', [['effect', S, 5, 2], ['damage', 3, 'EARTH']], 'Wider.', radius=6),
    cap('Golden Age', 'You and allies flourish: strength, speed and healing.', 80, 120, 'allies', 'NATURE', [['heal', 10], ['effect', STR, 20, 0], ['effect', P, 20, 0], ['effect', REG, 10, 1]], radius=10))
kit('SPACE',
    A('Fold', 'Fold space and step to where you look.', 20, 6, 'self', 'TAO', [['blink', 12]], 'Further.'),
    A('Distance', 'Push space between you and everything near you.', 25, 10, 'area', 'TAO', [['push', 2.2, 0.3]], 'Further.', radius=6),
    cap('Rend Space', 'Space tears around your target.', 90, 60, 'aimed_area', 'DARK', [['damage', 18, 'SPACE'], ['push', -1.0, 0.2]], radius=4))
kit('MOMENT',
    A('Seize the Moment', 'Act in a stolen moment: speed and haste.', 20, 20, 'self', 'LIGHTNING', [['self', P, 8, 2], ['self', HASTE, 8, 1]], 'Longer.'),
    A('Hold the Moment', 'Your target is caught in the moment.', 30, 20, 'aimed', 'LIGHTNING', [['effect', PAR, 2, 0], ['effect', S, 4, 3]], 'Longer.'),
    cap('Eternal Moment', 'Time nearly stops for everything around you.', 90, 120, 'area', 'LIGHTNING', [['effect', PAR, 4, 0], ['effect', S, 8, 5]], radius=10))
kit('DISCERN',
    A('Discern', 'See everything around you and its weak point.', 10, 20, 'area', 'LIGHT', [['effect', GLOW, 20, 0], ['effect', EXP, 6, 0]], 'Further.', radius=20),
    A('True Sight', 'See clearly: night vision and foresight.', 15, 30, 'self', 'LIGHT', [['self', NV, 60, 0], ['self', FORE, 10, 0]], 'Longer.'),
    cap('Judgement', 'Discern every flaw: foes around you are exposed and doomed.', 70, 90, 'area', 'LIGHT', [['effect', EXP, 10, 2], ['effect', DOOM, 6, 0], ['effect', GLOW, 10, 0]], radius=12))
kit('DESTROY',
    A('Ruin', 'Destroy what you look at: heavy damage.', 30, 10, 'aimed', 'DARK', [['damage', 10, 'NONE', 'attack'], ['effect', COR, 6, 1]], 'Harder.'),
    A('Shatterpoint', 'Destroy your target\'s defences.', 25, 15, 'aimed', 'EARTH', [['effect', COR, 10, 2], ['effect', EXP, 10, 1]], 'Stronger.'),
    cap('Annihilate', 'Destruction erupts around you.', 100, 120, 'area', 'DARK', [['damage', 22, 'DARKNESS'], ['push', 2.0, 0.6], ['effect', COR, 10, 2]], radius=8))
kit('UNDERSTAND',
    A('Comprehend', 'Understand your foe: you take less from it and hit truer.', 20, 20, 'aimed', 'LIGHT', [['effect', EXP, 8, 0], ['self', FORE, 8, 0]], 'Stronger.'),
    A('Insight', 'Understanding calms creatures near you.', 20, 30, 'area', 'LIGHT', [['forget', 16], ['effect', W, 6, 0]], 'Wider.', radius=10),
    cap('Enlightenment', 'Understand all: Foresight, Strength and Regeneration.', 70, 120, 'self', 'LIGHT', [['self', FORE, 20, 1], ['self', STR, 20, 1], ['self', REG, 10, 1]]))
kit('HOLD',
    A('Grip', 'Hold your target in place.', 20, 12, 'aimed', 'EARTH', [['effect', S, 4, 4], ['push', -0.6, 0]], 'Longer.'),
    A('Hold Fast', 'Hold your ground: knockback immune and harder to hurt.', 20, 20, 'self', 'EARTH', [['self', STEAD, 10, 0], ['self', R, 10, 0]], 'Longer.'),
    cap('Iron Hold', 'Everything around you is held still.', 70, 90, 'area', 'EARTH', [['effect', PAR, 3, 0], ['effect', S, 8, 4]], radius=8), fuel='stamina')
kit('ANCHOR',
    A('Anchor', 'Anchor yourself: no knockback, heavier blows.', 15, 20, 'self', 'EARTH', [['self', STEAD, 12, 0], ['self', STR, 12, 0]], 'Longer.'),
    A('Drag Down', 'Anchor your target: it falls and cannot move fast.', 20, 12, 'aimed', 'EARTH', [['lift', -1.5], ['effect', S, 5, 2]], 'Harder.'),
    cap('Gravity Well', 'Everything around you is pulled down and in.', 70, 90, 'area', 'EARTH', [['push', -1.4, -0.6], ['damage', 10, 'EARTH'], ['effect', S, 6, 3]], radius=9), fuel='stamina')
kit('PERSEVERE',
    A('Endure', 'Persevere: Resistance and Regeneration.', 20, 20, 'self', 'PHYSICAL', [['self', R, 10, 0], ['self', REG, 8, 0]], 'Stronger.'),
    A('Second Breath', 'Your Stamina returns.', 15, 30, 'self', 'PHYSICAL', [['stamina', 60]], 'More.'),
    cap('Unbreakable', 'You will not fall: Last Stand and full Stamina.', 60, 150, 'self', 'PHYSICAL', [['self', LS, 20, 0], ['stamina', 200], ['selfheal', 8]]), fuel='stamina')
kit('DEFY',
    A('Defiance', 'Defy what holds you: cleanse and speed.', 20, 20, 'self', 'LIGHT', [['cleanse'], ['self', P, 6, 1]], 'Faster.'),
    A('Defiant Strike', 'A strike that defies defence.', 25, 10, 'aimed', 'PHYSICAL', [['damage', 7, 'NONE', 'attack'], ['effect', EXP, 5, 0]], 'Harder.'),
    cap('Defy Fate', 'Defy death itself for a time.', 80, 180, 'self', 'LIGHT', [['self', LS, 20, 0], ['self', R, 20, 2], ['cleanse']]), fuel='stamina')
kit('BREAK',
    A('Break', 'Break your target\'s guard and armour.', 20, 10, 'aimed', 'PHYSICAL', [['damage', 6, 'NONE', 'attack'], ['effect', COR, 8, 1]], 'Harder.'),
    A('Breaker Stomp', 'Stomp the ground and break everything around you.', 30, 15, 'area', 'EARTH', [['damage', 7, 'EARTH'], ['push', 1.0, 0.5]], 'Wider.', radius=5),
    cap('Limit Break', 'Break your own limits: massive strength and speed.', 70, 120, 'self', 'PHYSICAL', [['self', STR, 20, 2], ['self', P, 20, 1], ['self', HASTE, 20, 2]]), fuel='stamina')
kit('SHATTER',
    A('Shatter', 'Shatter your target: damage and corrosion.', 25, 10, 'aimed', 'ICE', [['damage', 8, 'ICE'], ['effect', COR, 6, 1]], 'Harder.'),
    A('Shardstorm', 'Shards fly from you in every direction.', 30, 15, 'area', 'ICE', [['damage', 6, 'ICE'], ['effect', S, 4, 1]], 'Wider.', radius=6),
    cap('Shattered World', 'The world around you shatters like glass.', 90, 120, 'area', 'ICE', [['damage', 20, 'ICE'], ['freeze', 5], ['effect', COR, 10, 2]], radius=9))
kit('FREEDOM',
    A('Unchained', 'Throw off every effect on you.', 15, 20, 'self', 'WIND', [['cleanse'], ['self', P, 8, 1]], 'Faster.'),
    A('Free Flight', 'Freedom of the sky: leap high and fall softly.', 20, 20, 'self', 'WIND', [['dash', 1.0, 1.2], ['self', SF, 10, 0], ['self', J, 10, 2]], 'Higher.'),
    cap('Liberation', 'You and allies are free of all harm.', 60, 120, 'allies', 'WIND', [['cleanse'], ['heal', 10], ['effect', P, 15, 1]], radius=10))
kit('IGNITE',
    A('Ignite', 'Set your target ablaze.', 15, 6, 'aimed', 'FIRE', [['damage', 4, 'FIRE'], ['fire', 6]], 'Hotter.'),
    A('Flare Up', 'Ignite the air around you.', 25, 12, 'area', 'FIRE', [['damage', 5, 'FIRE'], ['fire', 4]], 'Wider.', radius=5),
    cap('Wildfire', 'Everything around you ignites at once.', 70, 90, 'area', 'FIRE', [['damage', 14, 'FIRE'], ['fire', 10], ['effect', BB, 6, 0]], radius=9))
kit('FIRE',
    A('Fireball', 'Hurl a ball of fire that bursts on impact.', 25, 6, 'aimed_area', 'FIRE', [['damage', 7, 'FIRE'], ['fire', 4], ['push', 0.6, 0.3]], 'Bigger.', radius=3),
    A('Flame Mantle', 'Wreathe yourself in flame: fire resistance and burning blows.', 20, 30, 'self', 'FIRE', [['self', FR, 30, 0], ['self', IMB, 15, 0]], 'Longer.'),
    cap('Inferno', 'A pillar of fire erupts beneath your target.', 90, 90, 'aimed_area', 'FIRE', [['damage', 20, 'FIRE'], ['fire', 10], ['lift', 0.8], ['effect', BB, 8, 1]], radius=5))
kit('COMBUST',
    A('Combust', 'Your target bursts into flame from within.', 25, 10, 'aimed', 'FIRE', [['damage', 9, 'FIRE'], ['fire', 3]], 'Harder.'),
    A('Blast Step', 'An explosion launches you forward.', 20, 8, 'self', 'FIRE', [['dash', 2.2, 0.5]], 'Further.'),
    cap('Supernova', 'You explode with fire.', 100, 120, 'area', 'FIRE', [['damage', 24, 'FIRE'], ['push', 2.4, 0.8], ['fire', 8]], radius=8))
kit('SCORCH',
    A('Scorch', 'Searing heat burns your target.', 15, 6, 'aimed', 'FIRE', [['damage', 5, 'FIRE'], ['effect', BB, 4, 0]], 'Hotter.'),
    A('Heatwave', 'A wave of heat sweeps in front of you.', 25, 12, 'cone', 'FIRE', [['damage', 6, 'FIRE'], ['effect', W, 5, 0], ['fire', 3]], 'Wider.', radius=7),
    cap('Scorched Earth', 'The ground around you is scorched black.', 80, 90, 'area', 'FIRE', [['damage', 12, 'FIRE'], ['effect', BB, 10, 1], ['effect', S, 6, 1]], radius=9))
kit('BURN',
    A('Burn', 'Black fire clings to your target.', 20, 8, 'aimed', 'DARK', [['effect', BB, 6, 0], ['fire', 6]], 'Hotter.'),
    A('Burning Soul', 'Burn your own Tao: strength now, fire inside.', 20, 30, 'self', 'FIRE', [['self', STR, 15, 1], ['self', FR, 15, 0]], 'Stronger.'),
    cap('Pyre', 'Everything around you burns with black fire.', 80, 90, 'area', 'DARK', [['effect', BB, 12, 1], ['damage', 10, 'FIRE'], ['fire', 10]], radius=8))
kit('ENLIGHTEN',
    A('Enlighten', 'Light floods your mind: Foresight and night vision.', 15, 30, 'self', 'LIGHT', [['self', FORE, 12, 0], ['self', NV, 60, 0]], 'Longer.'),
    A('Radiant Lesson', 'You and allies gain clarity: Strength.', 25, 30, 'allies', 'LIGHT', [['effect', STR, 15, 0], ['effect', NV, 60, 0]], 'Stronger.', radius=8),
    cap('Awakening', 'Enlightenment for all near you: restore and empower.', 80, 120, 'allies', 'LIGHT', [['heal', 12], ['effect', STR, 20, 1], ['effect', FORE, 20, 0]], radius=10))
kit('ILLUMINATE',
    A('Illuminate', 'Light reveals and blinds foes near you.', 15, 12, 'area', 'LIGHT', [['effect', GLOW, 15, 0], ['effect', B, 2, 0]], 'Brighter.', radius=10),
    A('Lightray', 'A ray of piercing light.', 25, 8, 'aimed', 'LIGHT', [['damage', 8, 'LIGHT']], 'Harder.', range=24),
    cap('Dawn', 'A blinding dawn: undead and foes burn in light.', 80, 90, 'area', 'LIGHT', [['damage', 14, 'LIGHT'], ['effect', B, 4, 0], ['effect', GLOW, 10, 0]], radius=12))
kit('OBSCURE',
    A('Obscure', 'Vanish from sight.', 20, 30, 'self', 'DARK', [['self', INV, 10, 0], ['forget', 12]], 'Longer.'),
    A('Shroud', 'Darkness blinds foes near you.', 20, 15, 'area', 'DARK', [['effect', B, 4, 0], ['effect', D, 6, 0]], 'Wider.', radius=7),
    cap('Eclipse', 'Total darkness: foes blind, you unseen.', 70, 120, 'area', 'DARK', [['effect', B, 8, 0], ['effect', D, 10, 0], ['forget', 24], ['self', INV, 10, 0]], radius=12))
kit('POWER',
    A('Empower', 'Raw power: Strength.', 20, 20, 'self', 'TAO', [['self', STR, 15, 1]], 'Stronger.'),
    A('Power Wave', 'A wave of raw power.', 30, 12, 'area', 'TAO', [['damage', 8, 'NONE'], ['push', 1.4, 0.4]], 'Harder.', radius=6),
    cap('Overwhelming Power', 'Power beyond limits.', 90, 120, 'self', 'TAO', [['self', STR, 20, 3], ['self', R, 20, 1], ['self', IMB, 20, 2]]), fuel='stamina')
kit('CONFUSE',
    A('Confuse', 'Your target is confused and loses track of you.', 15, 10, 'aimed', 'SOUND', [['effect', NAU, 8, 0], ['effect', S, 3, 1]], 'Longer.'),
    A('Bewilder', 'Foes near you are confused and forget you.', 25, 20, 'area', 'SOUND', [['effect', NAU, 8, 0], ['forget', 12]], 'Wider.', radius=8),
    cap('Madness', 'Foes near you are terrified and confused.', 70, 90, 'area', 'DARK', [['effect', FEAR, 6, 0], ['effect', NAU, 10, 0], ['effect', W, 10, 1]], radius=10))
kit('REPLICATE',
    A('Mirror Step', 'Replicate yourself and slip away.', 20, 15, 'self', 'TAO', [['blink', 8], ['self', INV, 3, 0]], 'Further.'),
    A('Echo Blow', 'Your next blows are replicated.', 25, 30, 'self', 'SOUND', [['self', ECHO, 10, 0]], 'Longer.'),
    cap('Legion', 'Replicated strength floods you.', 80, 120, 'self', 'TAO', [['self', ECHO, 20, 1], ['self', STR, 20, 1], ['self', P, 20, 1]]))
kit('TRANSFER',
    A('Siphon', 'Transfer life from your target to you.', 25, 10, 'aimed', 'DARK', [['damage', 6, 'DARKNESS'], ['selfheal', 5]], 'Stronger.'),
    A('Share', 'Transfer your vitality to allies near you.', 20, 20, 'allies', 'LIGHT', [['heal', 8]], 'More.', radius=8),
    cap('Exchange', 'Transfer every harm on you to foes near you.', 70, 90, 'area', 'DARK', [['effect', W, 10, 1], ['effect', S, 10, 1], ['cleanse'], ['damage', 10, 'DARKNESS']], radius=8))
kit('ACTUALIZE',
    A('Make Real', 'Your intent becomes real: a hardened shell.', 25, 25, 'self', 'TAO', [['shield', 10]], 'Stronger.'),
    A('Manifest Blow', 'Your will strikes your target.', 30, 10, 'aimed', 'TAO', [['damage', 9, 'NONE', 'attack']], 'Harder.'),
    cap('Actualization', 'You become your true self for a time.', 100, 180, 'self', 'TAO', [['self', STR, 30, 2], ['self', R, 30, 1], ['self', P, 30, 1], ['self', REG, 30, 1]]))
kit('REVERSE',
    A('Reverse Wound', 'Reverse your wounds.', 30, 20, 'self', 'TAO', [['selfheal', 10], ['cleanse']], 'More.'),
    A('Turnabout', 'Reverse your target\'s momentum.', 20, 8, 'aimed', 'WIND', [['push', -2.0, 0.2], ['effect', S, 3, 2]], 'Harder.'),
    cap('Rewind', 'Reverse the fight: full health and foes thrown back.', 100, 240, 'area', 'TAO', [['push', 2.5, 0.4], ['selfheal', 40]], radius=8))
kit('INVERSE',
    A('Invert', 'Invert your target\'s strength into weakness.', 25, 15, 'aimed', 'DARK', [['effect', W, 10, 2], ['effect', STRN, 1, 0]], 'Stronger.'),
    A('Upside Down', 'Foes near you are flung upward.', 30, 15, 'area', 'WIND', [['effect', LEV, 2, 3]], 'Higher.', radius=6),
    cap('Inversion', 'Everything near you turns against itself.', 90, 120, 'area', 'DARK', [['effect', W, 12, 2], ['effect', NAU, 12, 0], ['effect', LEV, 2, 2], ['damage', 12, 'DARKNESS']], radius=9))
kit('CHRONATE',
    A('Accelerate', 'Speed up your own time.', 25, 25, 'self', 'LIGHTNING', [['self', P, 10, 2], ['self', HASTE, 10, 2]], 'Faster.'),
    A('Decelerate', 'Slow your target\'s time.', 25, 15, 'aimed', 'ICE', [['effect', S, 8, 3], ['effect', FAT, 8, 2]], 'Slower.'),
    cap('Time Lock', 'Time locks around you.', 100, 180, 'area', 'TAO', [['effect', PAR, 5, 0], ['effect', S, 10, 5]], radius=10))
kit('FUSE',
    A('Fuse', 'Fuse Tao into your weapon.', 20, 30, 'self', 'TAO', [['self', IMB, 20, 1]], 'Stronger.'),
    A('Bind Together', 'Foes near you are pulled together.', 25, 15, 'area', 'EARTH', [['push', -1.4, 0.1], ['effect', S, 3, 1]], 'Harder.', radius=8),
    cap('Fusion', 'Fuse body and soul: everything stronger.', 80, 120, 'self', 'TAO', [['self', STR, 20, 2], ['self', R, 20, 1], ['self', IMB, 20, 2]]))
kit('DEVOUR',
    A('Bite', 'Devour a piece of your target.', 20, 8, 'aimed', 'DARK', [['damage', 6, 'DARKNESS'], ['selfheal', 3]], 'Hungrier.'),
    A('Gorge', 'Devour your fill: Saturation and health.', 15, 30, 'self', 'NATURE', [['self', 'minecraft:saturation', 1, 2], ['selfheal', 6]], 'More.'),
    cap('Gluttony', 'Devour everything around you.', 100, 120, 'area', 'DARK', [['push', -2.0, 0.2], ['damage', 18, 'DARKNESS'], ['selfheal', 16]], radius=8))
kit('CONSUME',
    A('Consume', 'Consume your target\'s strength.', 20, 10, 'aimed', 'DARK', [['effect', W, 8, 1], ['self', STR, 8, 0], ['damage', 4, 'DARKNESS']], 'Stronger.'),
    A('Absorb', 'Consume incoming harm: Absorbing.', 25, 30, 'self', 'DARK', [['self', ABS, 10, 0], ['shield', 6]], 'Stronger.'),
    cap('All-Consuming', 'Consume the life around you.', 90, 120, 'area', 'DARK', [['damage', 14, 'DARKNESS'], ['effect', WIT, 6, 1], ['selfheal', 12]], radius=9))
kit('REMEMBER',
    A('Recall', 'Remember your strength: Strength and Resistance.', 20, 30, 'self', 'TAO', [['self', STR, 12, 0], ['self', R, 12, 0]], 'Stronger.'),
    A('Muscle Memory', 'Your body remembers: speed and haste.', 20, 30, 'self', 'PHYSICAL', [['self', P, 15, 1], ['self', HASTE, 15, 1]], 'Stronger.'),
    cap('Total Recall', 'Remember who you are: restored and empowered.', 80, 150, 'self', 'TAO', [['selfheal', 20], ['cleanse'], ['self', STR, 20, 1], ['self', FORE, 20, 0]]))
kit('LIMITLESS',
    A('No Limit', 'Your limits fall away: everything stronger.', 50, 60, 'self', 'TAO', [['self', STR, 20, 2], ['self', P, 20, 2], ['self', R, 20, 1]], 'Stronger.'),
    A('Boundless Strike', 'A blow without limit.', 50, 20, 'aimed', 'TAO', [['damage', 20, 'NONE', 'attack'], ['push', 2.0, 0.5]], 'Harder.'),
    cap('Infinity', 'Infinite Tao floods outward.', 150, 300, 'area', 'TAO', [['damage', 40, 'SPACE'], ['push', 3.0, 1.0], ['effect', PAR, 3, 0]], radius=12))
kit('OPEN',
    A('Open Path', 'Open a path and step through.', 15, 6, 'self', 'TAO', [['blink', 10]], 'Further.'),
    A('Open Wound', 'Open your target\'s defences.', 20, 10, 'aimed', 'PHYSICAL', [['effect', EXP, 8, 1], ['damage', 4, 'NONE', 'attack']], 'Deeper.'),
    cap('Open the Gate', 'A gate opens and drags foes through.', 80, 120, 'area', 'DARK', [['push', -1.6, 0.4], ['damage', 14, 'SPACE'], ['effect', D, 6, 0]], radius=8))
kit('PROTECT',
    A('Guard', 'Protect yourself: barriers against both kinds of harm.', 20, 20, 'self', 'LIGHT', [['self', PB, 10, 0], ['self', MB, 10, 0]], 'Stronger.'),
    A('Protector', 'Protect allies near you.', 25, 25, 'allies', 'LIGHT', [['effect', R, 10, 0], ['effect', 'minecraft:absorption', 10, 1]], 'Wider.', radius=8),
    cap('Aegis', 'An unbreakable aegis.', 80, 150, 'allies', 'LIGHT', [['effect', R, 10, 2], ['effect', PB, 10, 1], ['effect', MB, 10, 1]], radius=10))
kit('HEAL',
    A('Heal', 'Heal yourself.', 20, 10, 'self', 'NATURE', [['selfheal', 8]], 'More.'),
    A('Mend Others', 'Heal allies near you.', 25, 15, 'allies', 'NATURE', [['heal', 8], ['effect', REG, 4, 0]], 'More.', radius=8),
    cap('Restoration', 'Full restoration for you and allies.', 80, 120, 'allies', 'LIGHT', [['heal', 30], ['cleanse'], ['effect', REG, 10, 2]], radius=10))
kit('TRACE',
    A('Trace', 'Trace every creature near you.', 10, 15, 'area', 'TAO', [['effect', GLOW, 30, 0]], 'Further.', radius=32),
    A('Follow', 'Trace your target\'s moves: Foresight against it.', 15, 20, 'aimed', 'TAO', [['effect', GLOW, 20, 0], ['self', FORE, 10, 0]], 'Longer.'),
    cap('Mark of Pursuit', 'Every foe around you is marked and slowed.', 60, 90, 'area', 'TAO', [['effect', GLOW, 30, 0], ['effect', EXP, 15, 1], ['effect', S, 6, 1]], radius=24))
kit('LISTEN',
    A('Listen', 'Hear every heartbeat around you.', 10, 15, 'area', 'SOUND', [['effect', GLOW, 20, 0]], 'Further.', radius=24),
    A('Attune', 'Listen to the fight: Foresight.', 20, 30, 'self', 'SOUND', [['self', FORE, 12, 0]], 'Longer.'),
    cap('Resonance', 'Your listening returns as a shattering echo.', 70, 90, 'area', 'SOUND', [['damage', 14, 'SOUND'], ['effect', NAU, 6, 0], ['effect', GLOW, 10, 0]], radius=10))
kit('THAW',
    A('Thaw', 'Thaw yourself: cleanse and fire resistance.', 15, 20, 'self', 'FIRE', [['cleanse'], ['self', FR, 15, 0]], 'Longer.'),
    A('Meltwater', 'A rush of meltwater knocks back your target.', 20, 8, 'aimed', 'WATER', [['damage', 5, 'WATER'], ['push', 1.4, 0.3]], 'Harder.'),
    cap('Spring Thaw', 'Spring returns: you and allies heal and quicken.', 60, 90, 'allies', 'WATER', [['heal', 10], ['cleanse'], ['effect', P, 10, 1]], radius=10))
kit('SPREAD',
    A('Spread', 'Spread your weakness to foes near you.', 20, 15, 'area', 'DARK', [['effect', W, 6, 0], ['effect', POI, 4, 0]], 'Wider.', radius=6),
    A('Contagion', 'Your target is infected.', 20, 10, 'aimed', 'NATURE', [['effect', POI, 8, 1], ['effect', COR, 6, 0]], 'Stronger.'),
    cap('Plague', 'A plague spreads around you.', 80, 120, 'area', 'DARK', [['effect', POI, 10, 2], ['effect', WIT, 6, 1], ['effect', W, 10, 1]], radius=10))
kit('MOLD',
    A('Mold Earth', 'Mold earth into armour around you.', 20, 25, 'self', 'EARTH', [['self', R, 12, 0], ['shield', 6]], 'Stronger.'),
    A('Earthen Fist', 'A fist of molded earth strikes your target.', 25, 8, 'aimed', 'EARTH', [['damage', 8, 'EARTH'], ['push', 1.0, 0.5]], 'Harder.'),
    cap('Remold', 'The ground around you is remolded and throws foes.', 80, 90, 'area', 'EARTH', [['damage', 14, 'EARTH'], ['lift', 1.0], ['effect', S, 6, 2]], radius=8))
kit('WEAVE',
    A('Weave', 'Weave a net that slows your target.', 15, 8, 'aimed', 'NATURE', [['effect', S, 6, 3], ['push', -0.5, 0]], 'Longer.'),
    A('Warp and Weft', 'Weave Tao into a protective cloak.', 20, 25, 'self', 'TAO', [['self', MB, 12, 0], ['shield', 4]], 'Stronger.'),
    cap('Tapestry', 'A web of Tao binds everything near you.', 70, 90, 'area', 'TAO', [['effect', S, 8, 4], ['effect', W, 8, 1], ['push', -1.0, 0]], radius=10))
kit('CARVE',
    A('Carve', 'Carve deep into your target.', 20, 6, 'aimed', 'PHYSICAL', [['damage', 7, 'NONE', 'attack'], ['effect', EXP, 4, 0]], 'Deeper.', range=6),
    A('Carving Arc', 'Carve through everything in front of you.', 25, 10, 'cone', 'PHYSICAL', [['damage', 6, 'NONE', 'attack']], 'Wider.', radius=4),
    cap('Sculptor\'s Edge', 'A thousand cuts around you.', 70, 90, 'area', 'PHYSICAL', [['damage', 16, 'NONE', 'attack'], ['effect', EXP, 8, 1]], radius=6), fuel='stamina')
kit('ADAPT',
    A('Adapt', 'Adapt to harm: Resistance and fire resistance.', 20, 30, 'self', 'NATURE', [['self', R, 15, 0], ['self', FR, 15, 0]], 'Stronger.'),
    A('Amphibious', 'Adapt to water: breath and swim speed.', 10, 30, 'self', 'WATER', [['self', WB, 60, 0], ['self', DG, 30, 0]], 'Longer.'),
    cap('Evolve', 'You evolve for the fight.', 80, 180, 'self', 'NATURE', [['self', R, 30, 1], ['self', STR, 30, 1], ['self', P, 30, 1], ['self', REG, 15, 0]]), fuel='stamina')
kit('CONDENSE',
    A('Condense', 'Condense Tao into a dense bolt.', 20, 6, 'aimed', 'TAO', [['damage', 7, 'NONE']], 'Harder.'),
    A('Dense Body', 'Condense your body: heavy and hard to move.', 20, 25, 'self', 'EARTH', [['self', STEAD, 12, 0], ['self', R, 12, 0]], 'Stronger.'),
    cap('Singularity', 'Everything condenses toward your target.', 90, 120, 'aimed_area', 'DARK', [['push', -2.0, 0.1], ['damage', 18, 'SPACE']], radius=6))
kit('CONNECT',
    A('Link', 'Connect to allies: share speed.', 15, 20, 'allies', 'TAO', [['effect', P, 10, 0]], 'Faster.', radius=10),
    A('Tether', 'Connect to your target and pull it in.', 20, 8, 'aimed', 'TAO', [['push', -1.8, 0.3]], 'Harder.'),
    cap('Soul Link', 'You and allies share strength and healing.', 70, 120, 'allies', 'LIGHT', [['heal', 10], ['effect', STR, 15, 1], ['effect', R, 15, 0]], radius=12))
kit('TRACK',
    A('Track', 'Track every creature around you.', 10, 15, 'area', 'NATURE', [['effect', GLOW, 30, 0]], 'Further.', radius=40),
    A('Hunter\'s Pace', 'Run down your prey.', 15, 20, 'self', 'WIND', [['self', P, 15, 1], ['self', J, 15, 0]], 'Faster.'),
    cap('Apex Hunter', 'Your prey cannot escape you.', 60, 90, 'area', 'NATURE', [['effect', GLOW, 20, 0], ['effect', S, 6, 2], ['effect', EXP, 10, 1]], radius=20), fuel='stamina')
kit('COPY',
    A('Copy Form', 'Copy your target\'s strength.', 20, 20, 'aimed', 'TAO', [['self', STR, 15, 0], ['self', R, 15, 0]], 'Stronger.'),
    A('Copy Step', 'Copy a step and blink forward.', 15, 6, 'self', 'TAO', [['blink', 8]], 'Further.'),
    cap('Perfect Copy', 'Copy everything around you.', 80, 120, 'area', 'TAO', [['self', STR, 20, 1], ['self', P, 20, 1], ['self', R, 20, 1], ['effect', W, 10, 1]], radius=10))
kit('FORGE',
    A('Temper Steel', 'Forge your weapon in Tao: harder hits.', 20, 30, 'self', 'FIRE', [['self', IMB, 30, 1]], 'Stronger.'),
    A('Hammerfall', 'A forging blow on your target.', 25, 10, 'aimed', 'FIRE', [['damage', 9, 'FIRE'], ['push', 0.8, 0.4]], 'Harder.'),
    cap('Living Forge', 'You become a forge.', 80, 120, 'area', 'FIRE', [['damage', 14, 'FIRE'], ['fire', 6], ['self', FR, 20, 0], ['self', IMB, 20, 2]], radius=7), fuel='stamina')
kit('REPAIR',
    A('Repair', 'Repair your body.', 20, 15, 'self', 'EARTH', [['selfheal', 8]], 'More.'),
    A('Reinforce', 'Repair and reinforce your armour.', 20, 25, 'self', 'EARTH', [['self', R, 12, 0], ['self', PB, 12, 0]], 'Stronger.'),
    cap('Restore Whole', 'Repair everything broken in you and allies.', 70, 120, 'allies', 'LIGHT', [['heal', 18], ['cleanse']], radius=10))
kit('STABILIZE',
    A('Stabilize', 'Steady yourself.', 15, 20, 'self', 'EARTH', [['self', STEAD, 12, 0], ['cleanse']], 'Longer.'),
    A('Pin', 'Stabilize your target in place.', 20, 12, 'aimed', 'EARTH', [['effect', S, 5, 4]], 'Longer.'),
    cap('Equilibrium', 'Perfect balance for you and allies.', 60, 120, 'allies', 'TAO', [['effect', STEAD, 15, 0], ['effect', R, 15, 1], ['cleanse']], radius=10))
kit('TRANSLATE',
    A('Translate', 'Understand creatures around you: they stop hunting you.', 15, 30, 'area', 'SOUND', [['forget', 16]], 'Wider.', radius=12),
    A('Shift', 'Translate yourself through space.', 20, 8, 'self', 'TAO', [['blink', 12]], 'Further.'),
    cap('Babel', 'Every tongue confused around you.', 70, 90, 'area', 'SOUND', [['effect', NAU, 10, 0], ['effect', FEAR, 4, 0], ['forget', 24]], radius=12))
kit('FORGET',
    A('Forget Me', 'Creatures forget you.', 15, 20, 'area', 'DARK', [['forget', 20]], 'Wider.', radius=12),
    A('Lapse', 'Your target forgets what it was doing.', 15, 10, 'aimed', 'DARK', [['effect', S, 3, 2], ['effect', W, 6, 0]], 'Longer.'),
    cap('Oblivion', 'Everything around you forgets you exist.', 70, 120, 'area', 'DARK', [['forget', 40], ['self', INV, 15, 0], ['effect', B, 4, 0]], radius=16))
kit('IMBUE',
    A('Imbue', 'Imbue your weapon with Tao.', 20, 25, 'self', 'TAO', [['self', IMB, 25, 1]], 'Stronger.'),
    A('Imbue Allies', 'Imbue allies near you.', 30, 30, 'allies', 'TAO', [['effect', IMB, 20, 0], ['effect', STR, 20, 0]], 'Stronger.', radius=8),
    cap('Total Imbuement', 'Imbue body, soul and weapon.', 80, 120, 'self', 'TAO', [['self', IMB, 30, 2], ['self', R, 30, 1], ['self', P, 30, 1]]))

# ---- 10 new verbs (Claude, PROVISIONAL canon) ----
NEW = {}
def new(word, meaning, affinity, domains, *ab, fuel='mana'):
    NEW[word] = (meaning, affinity, domains); kit(word, *ab, fuel=fuel)
new('SURGE', 'Release a sudden overwhelming rush.', 'Water', ['water', 'force'],
    A('Surge', 'A surge of water slams your target.', 20, 6, 'aimed', 'WATER', [['damage', 7, 'WATER'], ['push', 1.6, 0.4]], 'Harder.'),
    A('Riptide', 'Surge forward on a rush of water.', 15, 5, 'self', 'WATER', [['dash', 2.4, 0.4]], 'Further.'),
    cap('Tidal Wave', 'A tidal wave crashes out from you.', 80, 90, 'area', 'WATER', [['damage', 16, 'WATER'], ['push', 2.6, 0.6], ['effect', S, 5, 2]], radius=10))
new('ROAR', 'Project overwhelming sound and will.', 'Sound', ['sound', 'fear'],
    A('Roar', 'A roar that terrifies foes near you.', 20, 15, 'area', 'SOUND', [['effect', FEAR, 3, 0], ['effect', W, 6, 0]], 'Louder.', radius=8),
    A('War Cry', 'A war cry that empowers you and allies.', 20, 30, 'allies', 'SOUND', [['effect', STR, 15, 0], ['effect', P, 15, 0]], 'Stronger.', radius=10),
    cap('Sonic Roar', 'A roar that shatters everything in front of you.', 80, 90, 'cone', 'SOUND', [['damage', 18, 'SOUND'], ['push', 2.4, 0.5], ['effect', FEAR, 4, 0]], radius=10), fuel='stamina')
new('PIERCE', 'Pass through any defence.', 'Air', ['offense'],
    A('Pierce', 'A piercing thrust of Tao.', 20, 6, 'aimed', 'WIND', [['damage', 8, 'NONE', 'attack'], ['effect', EXP, 4, 0]], 'Deeper.', range=20),
    A('Armor Pierce', 'Pierce your target\'s armour.', 20, 12, 'aimed', 'PHYSICAL', [['effect', COR, 10, 2]], 'Stronger.'),
    cap('Skewer', 'A spear of Tao through everything in a line.', 70, 60, 'cone', 'WIND', [['damage', 18, 'NONE', 'attack'], ['effect', EXP, 8, 1]], radius=14), fuel='stamina')
new('FREEZE', 'Halt heat and motion.', 'Ice', ['ice', 'control'],
    A('Frostbite', 'Freeze your target solid.', 20, 8, 'aimed', 'ICE', [['damage', 5, 'ICE'], ['freeze', 4], ['effect', S, 4, 2]], 'Colder.'),
    A('Frost Nova', 'A ring of frost bursts from you.', 25, 15, 'area', 'ICE', [['damage', 5, 'ICE'], ['freeze', 3]], 'Wider.', radius=6),
    cap('Absolute Zero', 'Everything around you freezes.', 90, 120, 'area', 'ICE', [['damage', 18, 'ICE'], ['freeze', 8], ['effect', PAR, 3, 0]], radius=10))
new('THUNDER', 'Call down the storm.', 'Air', ['lightning'],
    A('Thunderclap', 'Lightning strikes your target.', 25, 6, 'aimed', 'LIGHTNING', [['damage', 9, 'LIGHTNING'], ['effect', PAR, 1, 0]], 'Harder.', range=24),
    A('Static Field', 'Lightning crackles around you.', 25, 12, 'area', 'LIGHTNING', [['damage', 6, 'LIGHTNING'], ['effect', S, 3, 1]], 'Wider.', radius=6),
    cap('Storm Lord', 'A storm crashes down around you.', 100, 120, 'area', 'LIGHTNING', [['damage', 24, 'LIGHTNING'], ['effect', PAR, 2, 0], ['self', P, 10, 2]], radius=12))
new('QUAKE', 'Shake the earth.', 'Earth', ['earth', 'force'],
    A('Tremor', 'The ground shakes under your target.', 20, 8, 'aimed_area', 'EARTH', [['damage', 6, 'EARTH'], ['effect', S, 3, 2]], 'Wider.', radius=3),
    A('Stomp', 'A stomp throws foes off their feet.', 25, 12, 'area', 'EARTH', [['damage', 5, 'EARTH'], ['lift', 0.7]], 'Higher.', radius=6),
    cap('Earthquake', 'An earthquake around you.', 90, 120, 'area', 'EARTH', [['damage', 20, 'EARTH'], ['lift', 1.0], ['effect', S, 8, 3]], radius=12), fuel='stamina')
new('BLOOM', 'Bring life into flower.', 'Earth', ['nature', 'healing'],
    A('Blossom', 'Flowers heal you.', 15, 12, 'self', 'NATURE', [['selfheal', 6], ['self', REG, 6, 0]], 'More.'),
    A('Thornburst', 'Thorns burst around you.', 25, 12, 'area', 'NATURE', [['damage', 6, 'EARTH'], ['effect', POI, 4, 0]], 'Wider.', radius=6),
    cap('Eden', 'A garden of healing blooms for you and allies.', 80, 120, 'allies', 'NATURE', [['heal', 20], ['effect', REG, 15, 2], ['cleanse']], radius=12))
new('GLIDE', 'Move freely on the air.', 'Air', ['movement'],
    A('Glide', 'Glide on the wind.', 10, 10, 'self', 'WIND', [['self', SF, 15, 0], ['dash', 1.2, 0.6]], 'Longer.'),
    A('Updraft', 'An updraft lifts you high.', 15, 10, 'self', 'WIND', [['dash', 0.2, 1.6], ['self', SF, 8, 0]], 'Higher.'),
    cap('Windwalker', 'You walk on the wind.', 50, 90, 'self', 'WIND', [['self', P, 30, 2], ['self', J, 30, 3], ['self', SF, 30, 0]]), fuel='stamina')
new('HUNT', 'Pursue and bring down prey.', 'Earth', ['hunting'],
    A('Mark Prey', 'Mark your prey: it glows and takes more damage.', 15, 15, 'aimed', 'NATURE', [['effect', GLOW, 20, 0], ['effect', EXP, 10, 1]], 'Stronger.', range=32),
    A('Pounce', 'Pounce forward.', 15, 6, 'self', 'PHYSICAL', [['dash', 2.0, 0.5]], 'Further.'),
    cap('Killing Blow', 'A finishing blow on your prey.', 60, 60, 'aimed', 'PHYSICAL', [['damage', 22, 'NONE', 'attack'], ['effect', DOOM, 4, 0]]), fuel='stamina')
new('RADIATE', 'Shine outward without end.', 'Light', ['light'],
    A('Radiate', 'Radiant light burns foes around you.', 20, 10, 'area', 'LIGHT', [['damage', 5, 'LIGHT'], ['effect', GLOW, 8, 0]], 'Brighter.', radius=6),
    A('Halo', 'A halo heals and shields you.', 20, 25, 'self', 'LIGHT', [['selfheal', 6], ['shield', 6]], 'Stronger.'),
    cap('Starburst', 'You burst like a star.', 90, 120, 'area', 'LIGHT', [['damage', 20, 'LIGHT'], ['effect', B, 4, 0], ['push', 1.6, 0.4]], radius=12))

# ---- Universal Skills (books) ----
U = []
def u(id, name, desc, fuel, cost, cd, target, theme, steps, mana=None, stamina=None, **k):
    a = {'id': id, 'name': name, 'desc': desc, 'fuel': fuel, 'cost': cost, 'cd': cd, 'target': target, 'theme': theme, 'do': steps}
    if mana: a['mana'] = mana
    if stamina: a['stamina'] = stamina
    a.update(k); U.append(a)
# physical (Stamina)
u('art_whirlwind', 'Whirlwind', 'Spin and cut every foe around you.', 'stamina', 30, 8, 'area', 'PHYSICAL', [['damage', 5, 'NONE', 'attack'], ['push', 0.6, 0.1]], radius=4)
u('art_lunge', 'Lunge', 'Lunge forward and strike.', 'stamina', 18, 4, 'self', 'PHYSICAL', [['dash', 2.0, 0.2]])
u('art_backstep', 'Backstep', 'Leap back out of reach.', 'stamina', 12, 3, 'self', 'WIND', [['dash', -1.6, 0.4]])
u('art_iron_body', 'Iron Body', 'Brace your whole body: resistance and steadiness.', 'stamina', 25, 20, 'self', 'EARTH', [['self', R, 8, 1], ['self', STEAD, 8, 0]], stamina=60)
u('art_battle_cry', 'Battle Cry', 'Shout to strengthen yourself and allies.', 'stamina', 25, 30, 'allies', 'SOUND', [['effect', STR, 12, 0]], radius=10)
u('art_intimidate', 'Intimidate', 'Your presence makes foes near you hesitate.', 'stamina', 20, 25, 'area', 'DARK', [['effect', W, 8, 0], ['effect', S, 3, 0]], radius=8)
u('art_cleave', 'Cleave', 'A wide cleave through foes in front of you.', 'stamina', 25, 6, 'cone', 'PHYSICAL', [['damage', 6, 'NONE', 'attack']], radius=4)
u('art_rising_strike', 'Rising Strike', 'An uppercut that throws your target into the air.', 'stamina', 22, 8, 'aimed', 'PHYSICAL', [['damage', 4, 'NONE', 'attack'], ['lift', 0.9]], range=5)
u('art_skull_bash', 'Skull Bash', 'A heavy blow that stuns your target.', 'stamina', 25, 12, 'aimed', 'PHYSICAL', [['damage', 4, 'NONE', 'attack'], ['effect', PAR, 1, 0]], range=4, stamina=80)
u('art_adrenaline', 'Adrenaline', 'A rush of adrenaline: speed and Stamina.', 'stamina', 10, 40, 'self', 'PHYSICAL', [['self', P, 10, 1], ['stamina', 30]])
u('art_leap', 'Great Leap', 'Leap high into the air.', 'stamina', 15, 6, 'self', 'WIND', [['dash', 0.6, 1.1], ['self', SF, 3, 0]])
u('art_ground_pound', 'Ground Pound', 'Slam the ground and stagger foes around you.', 'stamina', 30, 12, 'area', 'EARTH', [['damage', 6, 'EARTH'], ['effect', S, 3, 1], ['lift', 0.4]], radius=5, stamina=80)
u('art_second_skin', 'Second Skin', 'Toughen your skin: a layer of absorption.', 'stamina', 20, 30, 'self', 'EARTH', [['shield', 6]])
u('art_hamstring', 'Hamstring', 'Cut your target\'s legs: it slows badly.', 'stamina', 18, 10, 'aimed', 'PHYSICAL', [['damage', 3, 'NONE', 'attack'], ['effect', S, 6, 2]], range=5)
u('art_last_stand', 'Last Stand', 'Refuse to fall.', 'stamina', 40, 120, 'self', 'PHYSICAL', [['self', LS, 10, 0], ['selfheal', 4]], stamina=120)
u('art_meditate', 'Meditate', 'Steady your breath: heal and restore Stamina.', 'stamina', 0, 60, 'self', 'TAO', [['selfheal', 6], ['stamina', 40], ['self', S, 3, 3]])
# magical (Mana)
u('spell_ember_pin', 'Ember Pin', 'A bolt of fire.', 'mana', 20, 4, 'aimed', 'FIRE', [['damage', 6, 'FIRE'], ['fire', 3]], mana=20)
u('spell_ice_lance', 'Ice Lance', 'A lance of ice that slows.', 'mana', 22, 5, 'aimed', 'ICE', [['damage', 6, 'ICE'], ['effect', S, 4, 1]], mana=20)
u('spell_arc_needle', 'Arc Needle', 'A bolt of lightning that stuns for a moment.', 'mana', 28, 6, 'aimed', 'LIGHTNING', [['damage', 8, 'LIGHTNING'], ['effect', PAR, 1, 0]], mana=40, range=24)
u('spell_water_jet', 'Water Jet', 'A jet of water that knocks back.', 'mana', 18, 4, 'aimed', 'WATER', [['damage', 4, 'WATER'], ['push', 1.4, 0.2]], mana=20)
u('spell_stone_bullet', 'Stone Bullet', 'A bullet of stone.', 'mana', 18, 3, 'aimed', 'EARTH', [['damage', 6, 'EARTH']], mana=20)
u('spell_wind_cutter', 'Wind Cutter', 'Blades of wind in front of you.', 'mana', 25, 6, 'cone', 'WIND', [['damage', 5, 'WIND'], ['push', 0.8, 0.2]], mana=30, radius=6)
u('spell_flame_wall', 'Flame Burst', 'Fire bursts around you.', 'mana', 35, 12, 'area', 'FIRE', [['damage', 7, 'FIRE'], ['fire', 4]], mana=60, radius=5)
u('spell_frost_nova', 'Frost Nova', 'Frost bursts around you and freezes foes.', 'mana', 35, 15, 'area', 'ICE', [['damage', 5, 'ICE'], ['freeze', 3], ['effect', S, 4, 2]], mana=60, radius=5)
u('spell_holy_light', 'Holy Light', 'Light that heals you and allies.', 'mana', 30, 12, 'allies', 'LIGHT', [['heal', 8]], mana=40, radius=8)
u('spell_shadow_bind', 'Shadow Bind', 'Shadows bind your target.', 'mana', 25, 10, 'aimed', 'DARK', [['effect', S, 5, 3], ['effect', B, 2, 0]], mana=40)
u('spell_barrier', 'Barrier', 'A magic barrier around you.', 'mana', 30, 20, 'self', 'TAO', [['self', MB, 10, 1], ['shield', 4]], mana=40)
u('spell_foldstep', 'Foldstep', 'Teleport a short distance where you look.', 'mana', 25, 6, 'self', 'TAO', [['blink', 10]], mana=50)
u('spell_quicken_circuit', 'Quicken Circuit', 'Quicken your body with mana.', 'mana', 20, 30, 'self', 'LIGHTNING', [['self', P, 15, 1], ['self', HASTE, 15, 1]], mana=30)
u('spell_cure', 'Cure', 'Remove harmful effects.', 'mana', 15, 15, 'self', 'NATURE', [['cleanse'], ['selfheal', 2]], mana=20)
u('spell_gravity', 'Gravity', 'Heavy gravity pins foes around your target.', 'mana', 40, 15, 'aimed_area', 'DARK', [['lift', -1.2], ['effect', S, 5, 3], ['damage', 6, 'EARTH']], mana=80, radius=4)
u('spell_static_bloom', 'Static Bloom', 'Lightning leaps between foes around you.', 'mana', 45, 15, 'area', 'LIGHTNING', [['damage', 9, 'LIGHTNING'], ['effect', PAR, 1, 0]], mana=100, radius=8)
u('spell_meteor', 'Meteor', 'A meteor falls on your target.', 'mana', 80, 40, 'aimed_area', 'FIRE', [['damage', 18, 'FIRE'], ['fire', 6], ['push', 1.4, 0.8]], mana=200, radius=5, range=30)
u('spell_blizzard', 'Blizzard', 'A blizzard around you.', 'mana', 70, 40, 'area', 'ICE', [['damage', 10, 'ICE'], ['freeze', 6], ['effect', S, 8, 3]], mana=200, radius=9)
u('spell_heat_sense', 'Heat Sense', 'Sense warm bodies through walls.', 'mana', 10, 15, 'area', 'FIRE', [['effect', GLOW, 20, 0]], mana=20, radius=32)
u('spell_danger_sense', 'Danger Sense', 'Sense danger before it comes: Foresight.', 'mana', 15, 30, 'self', 'TAO', [['self', FORE, 15, 0]], mana=30)
u('spell_night_eye', 'Night Eye', 'See in the dark.', 'mana', 5, 30, 'self', 'DARK', [['self', NV, 120, 0]], mana=10)
u('spell_water_walk', 'Aquatic Grace', 'Breathe and swim freely.', 'mana', 10, 30, 'self', 'WATER', [['self', WB, 90, 0], ['self', DG, 30, 0]], mana=20)
u('spell_wind_cradle', 'Wind Cradle', 'Fall like a feather.', 'mana', 8, 10, 'self', 'WIND', [['self', SF, 15, 0]], mana=10)
u('spell_poison_cloud', 'Poison Mist', 'A toxic mist around you.', 'mana', 30, 15, 'area', 'NATURE', [['effect', POI, 6, 1]], mana=40, radius=6)
u('spell_soul_drain', 'Soul Drain', 'Drain life from your target.', 'mana', 30, 10, 'aimed', 'DARK', [['damage', 6, 'DARKNESS'], ['selfheal', 4]], mana=60)

# Aristotle's hand-written files win: skip anything he already wrote.
HIS_K = json.load(open(os.path.join(OUT, 'word_kits.json')))
HIS_U = {x['id'] for x in json.load(open(os.path.join(OUT, 'universal_skills.json')))['skills']}
for w in list(K):
    if w in HIS_K: del K[w]
U = [x for x in U if x['id'] not in HIS_U]
json.dump(K, open(os.path.join(OUT, 'word_kits_claude.json'), 'w'), indent=1)
json.dump({'skills': U}, open(os.path.join(OUT, 'universal_skills_claude.json'), 'w'), indent=1)

# words.json: make the kits rollable (special / legendary Words stay unrollable) and add the new verbs.
LEGEND = {'LIMITLESS', 'ERASE', 'CHRONATE', 'REVERSE', 'INVERSE', 'ACTUALIZE', 'SIMULATE', 'CREATE', 'DESTROY', 'SPACE', 'MOMENT',
          'FREEDOM', 'POWER', 'FIRE', 'REVISE', 'DEVOUR'}
wp = os.path.join(OUT, 'words.json')
words = json.load(open(wp))
keys = {w['key'] for w in words}
NATIVE = {'Fire': 'native_ember', 'Water': 'native_tide', 'Earth': 'native_stone', 'Air': 'native_gale', 'Light': 'native_lamp',
          'Ice': 'native_frost', 'Sound': 'native_chord'}
for w in words:
    if w['key'] in K and w['key'] not in LEGEND and w['status'] == 'prototype' and w['affinity'] in NATIVE:
        n = NATIVE[w['affinity']]
        if n not in w['nativeAbilities']: w['nativeAbilities'] = [n] + [x for x in w['nativeAbilities'] if x != n]
        if not w['primaryNative']: w['primaryNative'] = n
        w['rollable'] = True
for w in words:  # any rollable Word needs a native expression of its affinity (registry rule)
    if w['rollable'] and not w['primaryNative']:
        if w['affinity'] in NATIVE and w['status'] == 'prototype':
            n = NATIVE[w['affinity']]
            if n not in w['nativeAbilities']: w['nativeAbilities'] = [n] + w['nativeAbilities']
            w['primaryNative'] = n
        else: w['rollable'] = False
nid = max(w['id'] for w in words) + 1
for word, (meaning, aff, dom) in NEW.items():
    if word in keys: continue
    words.append({'id': nid, 'key': word, 'status': 'prototype', 'owner': '', 'meaning': meaning, 'affinity': aff, 'domains': dom,
                  'rollable': True, 'monarchPolicy': 'STANDARD', 'nativeAbilities': [NATIVE[aff]], 'primaryNative': NATIVE[aff]}); nid += 1
json.dump(words, open(wp, 'w'), indent=2, ensure_ascii=False); open(wp, 'a').write('\n')
print(len(K), 'word kits,', sum(len(k['abilities']) for k in K.values()), 'word abilities;', len(U), 'universal skills;', len(words), 'words')
