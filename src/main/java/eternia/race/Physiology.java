package eternia.race;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * Racial physiology for half-blood players (GOD/Noxys, 24 Dec 2026; see docs/lore/DRAGONS.md). A half-dragon or
 * half-demon has the race's powers while looking mostly human.
 * <ul>
 * <li><b>Dragon Physiology</b>: Dragon Scales and Dragon Body (passive armour, health, strength, a bigger frame);
 * active Dragon Eye, Dragon Claw, Dragon Wings, Dragon Breath and Dragon's Presence.</li>
 * <li><b>Demon Physiology</b>: five tiers from Cambion to Baron ({@link Demon}); Energy Body (far more mana, and it
 * refills fast); <b>Mana Is Life</b> (at 0 mana you lose health very fast, then die); Dematerialize (ghost form: physical
 * damage passes through you, magic hits twice as hard, and it drains mana); Mana Sense.</li>
 * <li><b>Elves, halflings and the other births of humankind</b>: see {@link HumanKind}.</li>
 * <li><b>Lizardfolk</b>: humans being turned into half-dragons by the hearts they ate ({@link DragonBlood}).</li>
 * <li><b>Vampire</b>: elves who drank humankind's blood ({@link Vampire}).</li>
 * <li><b>Undead</b>: a human killed by a zombie rises as a ghoul, and may rot to a skeleton ({@link Undeath}).</li>
 * <li><b>Humankind</b>: double mastery ({@link eternia.progress.Mastery}) and the Wish's bonus skill ({@link Wish}).</li>
 * </ul>
 * The active skills are data in eternia/registry/race_skills.json, and they call into {@link #act}.
 * PROVISIONAL BALANCE: all numbers are first playtest values.
 */
public final class Physiology {
    private Physiology() {}

    /** Every skill some Dragonkind birth can have; who gets which is up to {@link DragonKind}. */
    public static final List<String> DRAGON_SKILLS = java.util.Arrays.stream(DragonKind.values()).flatMap(k -> k.skills.stream()).distinct().toList();

    static final Identifier ARMOR = id("race_armor"), TOUGH = id("race_toughness"), HEALTH = id("race_health"), STRENGTH = id("race_strength"),
        SIZE = id("race_size"), MANA = id("race_mana"), STAMINA = id("race_stamina"), SPEED = id("race_speed"),
        DEAL_HEALTH = id("soul_deal_health"), DEAL_MIGHT = id("soul_deal_might"), DEAL_HASTE = id("soul_deal_haste");
    private static final Identifier ACCURACY = id("race_accuracy"), CRIT = id("race_crit"), DODGE = id("race_dodge");
    static Identifier id(String s) { return Identifier.fromNamespaceAndPath("eternia", s); }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Physiology::tick);
        NeoForge.EVENT_BUS.addListener(Physiology::incoming);
        NeoForge.EVENT_BUS.addListener(Physiology::attack);
        Undeath.register();
        DragonBlood.register();
        DragonForm.register();
        DragonKind.register();
        BeastKind.register();
        HumanKind.register();
        Rise.register();
        Lycan.register();
        Knack.register();
        Vampire.register();
        Demon.register();
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) grant(p); });
    }

    /** Racial and Wish skills: never sold as scrolls or dropped as books. */
    public static boolean intrinsic(String id) { return DRAGON_SKILLS.contains(id) || BeastKind.skill(id) || HumanKind.skill(id) || id.startsWith("demon_") || id.startsWith("wish_"); }

    public static String race(ServerPlayer p) { return eternia.artisans.PlayerPoints.journal(p).getStringOr("race", ""); }
    static CompoundTag d(ServerPlayer p) { return p.getPersistentData(); }

    /** Assign the birth wish once. Additional skills are claimed in the Codex. */
    public static void grant(ServerPlayer p) {
        String r = race(p);
        HumanKind.hand(p);
        if (Birth.humankind(r)) Wish.grant(p);
    }

    // ---- passives -----------------------------------------------------------------------------------------------

    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel l)) return;
        String r = race(p);
        if (p.tickCount % 40 == 0) passives(p, r);
        if (p.tickCount % 10 == 1) { DragonLook.update(p, r); RaceLook.update(p, r); RaceLook.appearance(p,r); }
        Undeath.tick(p, r);
        Vampire.tick(p, r);
        if (p.tickCount % 20 == 0) DragonBlood.second(p, r);
        if (r.equals(Birth.ELF)) Birth.elfTick(p);
        if (r.equals("demon")) { Demon.tick(p); Possession.tick(p); if (p.tickCount % 20 == 0) DemonArts.second(p); }
        else if (ghost(p)) { Possession.leave(p, null); Phasing.out(p); setGhost(p, false); }   // no longer a demon
        if (p.tickCount % 10 == 1) DemonLook.update(p);
        DragonForm.tick(p, r);
        DragonKind.tick(p);
        BeastKind.tick(p);
        HumanKind.tick(p);
        Rise.tick(p);
        Lycan.tick(p);
        Knack.tick(p);
        NaturalWings.tick(p);
    }

    public static void passives(ServerPlayer p, String r) {
        boolean dragon = r.equals("dragon"), demon = r.equals("demon"), halfling = r.equals(Birth.HALFLING), lizard = r.equals(DragonBlood.LIZARDFOLK), vampire = r.equals(Vampire.VAMPIRE), scaled = DragonBlood.look(p, r) == DragonLook.SCALES;
        // Supplement the single body rank already granted at creation, including on existing saves.
        // Keep these outside the training budget and remove them automatically on race changes.
        var born = HumanKind.of(r);
        boolean human = born != null;
        int tier = Demon.tier(p);
        var kind = DragonKind.of(p);
        var beast = BeastKind.of(p);
        var deal = SoulDeal.gift(p);
        mod(p, eternia.power.Stats.ACCURACY, ACCURACY, human ? 2 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, eternia.power.Stats.CRIT_CHANCE, CRIT, human ? 2 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, eternia.power.Stats.DODGE, DODGE, demon ? 1.5 : born == HumanKind.SEER ? 8 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ARMOR, ARMOR, dragon ? kind.armor : beast != null ? beast.armor : lizard ? 3 : scaled ? 1 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ARMOR_TOUGHNESS, TOUGH, dragon ? kind.toughness : lizard ? 1 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.MAX_HEALTH, HEALTH, (dragon ? kind.health : beast != null ? beast.health : human ? born.health : r.equals(Undeath.SKELETON) ? -4 : lizard || vampire ? 4 : 0) + (scaled ? 2 : 0) + (demon ? 2 * (tier - 1) + (Demon.kind(p) == DemonKind.DIABLO ? 4 : 0) : 0), AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ATTACK_DAMAGE, STRENGTH, (dragon ? kind.strength : beast != null ? beast.strength : human ? born.strength : lizard ? 1.5 : vampire ? 3 : demon && Demon.kind(p) == DemonKind.DIABLO ? 1 : 0) + (scaled ? .5 : 0), AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.SCALE, SIZE, dragon ? kind.size : beast != null ? beast.size : halfling ? -.3 : lizard ? .06 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, eternia.power.Stats.MAX_MANA, MANA, demon ? Demon.MANA[tier] - 1 : human ? born.mana - 1 : vampire ? Birth.mana(Birth.ELF) - 1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, eternia.power.Stats.MAX_STAMINA, STAMINA, human ? born.stamina - 1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.MOVEMENT_SPEED, SPEED, dragon ? kind.speed : beast != null ? beast.speed : demon ? .025 : halfling ? .1 : vampire ? .15 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.MAX_HEALTH, DEAL_HEALTH, deal == SoulDeal.Gift.VIGOR ? 6 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ATTACK_DAMAGE, DEAL_MIGHT, deal == SoulDeal.Gift.MIGHT ? 2 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.MOVEMENT_SPEED, DEAL_HASTE, deal == SoulDeal.Gift.HASTE ? .15 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (dragon && d(p).getBooleanOr("eternia_dragon_eye", false)) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
    }

    static void mod(ServerPlayer p, net.minecraft.core.Holder<Attribute> a, Identifier id, double v, AttributeModifier.Operation op) {
        var inst = p.getAttribute(a);
        if (inst == null) return;
        if (v == 0) { if (inst.getModifier(id) != null) inst.removeModifier(id); return; }
        inst.addOrUpdateTransientModifier(new AttributeModifier(id, v, op));
    }

    // ---- ghost form ------------------------------------------------------------------------------------------

    public static boolean ghost(ServerPlayer p) { return d(p).getBooleanOr("eternia_ghost", false); }

    static void setGhost(ServerPlayer p, boolean on) {
        d(p).putBoolean("eternia_ghost", on);
        if (!on) Possession.leave(p, null);
        DemonLook.update(p);
        if (on) p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60 * 10, 0, false, false));
        else p.removeEffect(MobEffects.INVISIBILITY);
        p.level().playSound(null, p.blockPosition(), on ? SoundEvents.SOUL_ESCAPE.value() : SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1f, on ? .8f : 1.4f);
        p.sendSystemMessage(eternia.text.Emphasis.CHAT.of(on ? "You are a **ghost**. {+Blades pass through you}, {-magic hurts twice as much}." + (Demon.tier(p) >= Demon.CONSTABLE ? " **Walk into walls. Sneak to sink.**" : "") : "You take form again.").withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    /** Toggles ghost form. Nobody takes form inside a wall. */
    static boolean ghostForm(ServerPlayer p) {
        if (!race(p).equals("demon")) return false;
        if (ghost(p) && !Possession.busy(p) && Phasing.inside(p)) return Demon.refuse(p, "{-Step out of the wall first.}");
        setGhost(p, !ghost(p));
        return true;
    }

    /** Magical damage: Eternia elemental hits, potions, breath, sonic booms, wither. */
    public static boolean magical(DamageSource s) {
        if (s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC) || s.is(DamageTypes.DRAGON_BREATH) || s.is(DamageTypes.SONIC_BOOM) || s.is(DamageTypes.WITHER)) return true;
        return eternia.power.Hit.of(s).element() != null && eternia.power.Hit.of(s).element() != eternia.power.Element.NONE;
    }

    static void incoming(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && race(p).equals("demon") && ghost(p) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (magical(e.getSource())) e.setAmount(e.getAmount() * 2);
            else e.setCanceled(true);
        }
        // Dragon Claw: bare-handed blows rend.
        if (e.getSource().getEntity() instanceof ServerPlayer p && p.getMainHandItem().isEmpty()
            && d(p).getLongOr("eternia_claws_until", 0L) > p.level().getGameTime() && e.getSource().getDirectEntity() == p)
            e.setAmount(e.getAmount() + 6 * (1 + eternia.progress.MasteryRules.power(eternia.progress.Mastery.level(p, "dragon_claw")) / 100));
    }

    static void attack(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && race(p).equals("demon") && ghost(p)) {
            e.setCanceled(true);
            if (Possession.worn(p) != null) { Possession.strike(p, e.getTarget()); return; }
            p.sendSystemMessage(Component.literal("Your hand passes through. Take form to strike.").withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ---- wings ----------------------------------------------------------------------------------------------

    public static boolean wings(ServerPlayer p) { return d(p).getBooleanOr("eternia_wings", false); }

    static void setWings(ServerPlayer p, boolean on) {
        d(p).putBoolean("eternia_wings", on);
        NaturalWings.update(p);
        DragonLook.update(p, race(p));
        RaceLook.update(p, race(p));
        p.level().playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1f, 1.3f);
        if (!on) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
        p.sendSystemMessage(Component.literal(on ? DragonKind.of(p).wings ? BeastKind.of(p) != null ? "Wings spread. Double-jump to fly." : "Wings spread. Jump in the air to glide. See Racial Progression for upgrades." : "The wind takes you. Double-jump to fly." : DragonKind.of(p).wings ? "Your wings fold away." : "The wind lets you go.").withStyle(ChatFormatting.GOLD), true);
    }

    /** Casting a form again ends it, whatever its recharge says. */
    public static boolean stopped(ServerPlayer p, String skill) {
        if (skill.equals(DragonForm.ID) && DragonForm.in(p)) { DragonForm.end(p); return true; }
        if (skill.equals("beast_form") && BeastKind.form(p)) { BeastKind.act(p, "form"); return true; }
        return skill.equals("demon_beast") && Shifts.has("beast", p) && Demon.act(p, "beast");
    }

    // ---- active skills (called from race_skills.json) ----------------------------------------------------------

    public static void act(ServerPlayer p, String what) {
        ServerLevel l = (ServerLevel) p.level();
        switch (what) {
            case "eye" -> {
                boolean on = !d(p).getBooleanOr("eternia_dragon_eye", false);
                d(p).putBoolean("eternia_dragon_eye", on);
                if (!on) p.removeEffect(MobEffects.NIGHT_VISION);
                else for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(20), x -> x != p))
                    t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
                p.sendSystemMessage(Component.literal(on ? "Dragon Eye open: the dark gives up its secrets." : "Dragon Eye closed.").withStyle(ChatFormatting.GOLD), true);
            }
            case "claws" -> {
                d(p).putLong("eternia_claws_until", l.getGameTime() + 240);
                l.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1, p.getZ(), 20, .4, .4, .4, .2);
                p.sendSystemMessage(Component.literal("Your hands harden into claws for 12 seconds. Strike bare-handed.").withStyle(ChatFormatting.GOLD), true);
            }
            case "wings" -> { if (race(p).equals("dragon") && DragonKind.of(p).flies) setWings(p, !wings(p)); }
            case "tail" -> {
                if (!race(p).equals("dragon")) return;
                NaturalWings.sweep(p);
                double reach = DragonForm.in(p) ? DragonForm.TAIL : 3;
                var source = p.damageSources().playerAttack(p);
                for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach, 1, reach))) {
                    if (t == p || !t.isAlive() || t.isSpectator() || t.distanceToSqr(p) > reach * reach || p.isAlliedTo(t)
                        || !p.hasLineOfSight(t) || t instanceof ServerPlayer other && !p.canHarmPlayer(other)
                        || t instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOwnedBy(p)) continue;
                    if (t.hurtServer(l, source, 8f))
                        t.knockback(1.2, p.getX()-t.getX(), p.getZ()-t.getZ(), source, 0f);
                }
                l.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX(), p.getY()+.8, p.getZ(), 12, 1.3, .15, 1.3, 0);
                p.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1f, .7f);
            }
            case "breath" -> breath(p, l);
            case "presence" -> {
                double mine = p.getMaxHealth();
                for (Mob m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(14), x -> x.isAlive())) {
                    if (m.getMaxHealth() > mine * 1.5) continue;
                    m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 1));
                    m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
                    if (m.getTarget() == p) m.setTarget(null);
                    Vec3 away = m.position().subtract(p.position()).normalize().scale(.8);
                    m.setDeltaMovement(away.x, .2, away.z);
                }
                l.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, .8f, 1.5f);
            }
            case "ghost" -> ghostForm(p);
            case "sense" -> {
                for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(28), x -> x != p))
                    t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false));
                p.sendSystemMessage(Component.literal("You feel every spark of mana nearby.").withStyle(ChatFormatting.DARK_PURPLE), true);
            }
            default -> { if (what.startsWith("human/")) HumanKind.act(p, what.substring(6)); else if (what.startsWith("beast/")) BeastKind.act(p, what.substring(6)); else DragonKind.act(p, what); }
        }
    }

    /** A cone of the dragon's own element, 9 blocks long, and longer and stronger in dragon form. */
    static void breath(ServerPlayer p, ServerLevel l) {
        eternia.power.Element el = element(p);
        boolean form = DragonForm.in(p);
        double far = form ? DragonForm.BREATH : 9;
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        var src = p.damageSources().indirectMagic(p, p);
        eternia.power.Hit.of(src).element(el);
        for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(far), x -> x != p && x.isAlive())) {
            Vec3 to = t.position().add(0, t.getBbHeight() / 2, 0).subtract(eye);
            if (to.length() > far || to.normalize().dot(look) < .75) continue;
            t.hurtServer(l, src, (form ? DragonForm.BREATH_DAMAGE : 10f) * (DragonKind.of(p) == DragonKind.HYDRA ? 1.3f : 1) * Rise.breath(p));
            if (el == eternia.power.Element.FIRE) t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(), 80));
            if (el == eternia.power.Element.ICE) t.setTicksFrozen(t.getTicksRequiredToFreeze() + 80);
        }
        // The same cartoon breath as the dragons', in the colours of their exact affinity, from just below the eyes.
        var affinity = DragonBlood.affinity(p);
        eternia.vfx.SpellFx.spawn(l, form ? DragonForm.mouth(p) : eye.add(look.scale(.9)).add(0, -.35, 0), eternia.vfx.SpellFx.BREATH, 0xffffff, form ? 1f : .8f, 22, look, form ? 11f : 8.2f,
            eternia.vfx.BreathStyle.of(affinity == null ? "fire" : affinity.key()).ordinal());
        DragonForm.breathed(p);
        l.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.PLAYERS, 1f, form ? .9f : 1.2f);
    }

    /** The half-dragon's breath element: their Word's affinity, or fire. */
    static eternia.power.Element element(ServerPlayer p) {
        var a = DragonBlood.affinity(p);
        if (a == null) return eternia.power.Element.FIRE;
        return switch (a.name()) {
            case "AIR" -> eternia.power.Element.WIND;
            case "THUNDER" -> eternia.power.Element.SOUND;
            default -> { try { yield eternia.power.Element.valueOf(a.name()); } catch (IllegalArgumentException ex) { yield eternia.power.Element.FIRE; } }
        };
    }

    // ---- CI --------------------------------------------------------------------------------------------------

    public static String test(ServerPlayer p) {
        var j = eternia.artisans.PlayerPoints.journal(p);
        String before = j.getStringOr("race", "");
        ServerLevel l = (ServerLevel) p.level();
        StringBuilder out = new StringBuilder("physiology:");
        j.putString("race", "dragon"); passives(p, "dragon");
        double armor = p.getAttributeValue(Attributes.ARMOR), scale = p.getAttributeValue(Attributes.SCALE);
        act(p, "wings"); boolean spread = wings(p); act(p, "wings");
        out.append(String.format(" dragon armour %.0f, scale %.2f, wings open %b", armor, scale, spread));
        j.putString("race", "demon"); passives(p, "demon");
        double mana = eternia.artisans.PlayerPoints.manaMax(p);
        act(p, "ghost");
        boolean ghostOn = ghost(p);
        float h0 = p.getHealth();
        p.hurtServer(l, p.damageSources().generic(), 4f);
        float afterPhysical = p.getHealth();
        act(p, "ghost");
        out.append(String.format("; demon max mana %.0f, ghost %b, physical hit taken %.1f", mana, ghostOn, h0 - afterPhysical));
        j.putString("race", before); passives(p, before);
        p.setHealth(p.getMaxHealth());
        return out.toString();
    }
}
