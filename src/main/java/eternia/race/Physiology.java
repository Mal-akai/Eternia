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
 * <li><b>Demon Physiology</b>: Energy Body (double mana that refills fast); <b>Mana Is Life</b> (at 0 mana you lose
 * health very fast, then die); Dematerialize (ghost form: physical damage passes through you, magic hits twice as hard,
 * and it drains mana); Mana Sense.</li>
 * <li><b>Elves and halflings</b>: humans born all mana or all body ({@link Birth}).</li>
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

    public static final List<String> DRAGON_SKILLS = List.of("dragon_eye", "dragon_claw", "dragon_wings", "dragon_breath", "dragons_presence");
    public static final List<String> DEMON_SKILLS = List.of("demon_dematerialize", "demon_mana_sense");

    static final Identifier ARMOR = id("race_armor"), TOUGH = id("race_toughness"), HEALTH = id("race_health"), STRENGTH = id("race_strength"),
        SIZE = id("race_size"), MANA = id("race_mana"), STAMINA = id("race_stamina"), SPEED = id("race_speed");
    private static final Identifier ACCURACY = id("race_accuracy"), CRIT = id("race_crit"), DODGE = id("race_dodge");
    static Identifier id(String s) { return Identifier.fromNamespaceAndPath("eternia", s); }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Physiology::tick);
        NeoForge.EVENT_BUS.addListener(Physiology::incoming);
        NeoForge.EVENT_BUS.addListener(Physiology::attack);
        Undeath.register();
        DragonBlood.register();
        Vampire.register();
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) grant(p); });
    }

    /** Racial and Wish skills: never sold as scrolls or dropped as books. */
    public static boolean intrinsic(String id) { return DRAGON_SKILLS.contains(id) || DEMON_SKILLS.contains(id) || id.startsWith("wish_"); }

    public static String race(ServerPlayer p) { return eternia.artisans.PlayerPoints.journal(p).getStringOr("race", ""); }
    static CompoundTag d(ServerPlayer p) { return p.getPersistentData(); }

    /** Teaches a player their race's intrinsic skills (at creation, and for older characters on login). */
    public static void grant(ServerPlayer p) {
        String r = race(p);
        List<String> skills = r.equals("dragon") ? DRAGON_SKILLS : r.equals("demon") ? DEMON_SKILLS : List.of();
        for (String s : skills) eternia.artisans.PlayerPoints.learn(p, s);
        if (Birth.humankind(r)) Wish.grant(p);
    }

    // ---- passives -----------------------------------------------------------------------------------------------

    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel l)) return;
        String r = race(p);
        if (p.tickCount % 40 == 0) passives(p, r);
        if (p.tickCount % 10 == 1) { DragonLook.update(p, r); RaceLook.appearance(p,r); }
        Undeath.tick(p, r);
        Vampire.tick(p, r);
        if (p.tickCount % 20 == 0) DragonBlood.second(p, r);
        if (r.equals(Birth.ELF)) Birth.elfTick(p);
        if (r.equals("demon")) demonTick(p, l);
        if (r.equals("dragon")) dragonTick(p, l);
    }

    static void passives(ServerPlayer p, String r) {
        boolean dragon = r.equals("dragon"), demon = r.equals("demon"), elf = r.equals(Birth.ELF), halfling = r.equals(Birth.HALFLING), lizard = r.equals(DragonBlood.LIZARDFOLK), vampire = r.equals(Vampire.VAMPIRE), scaled = DragonBlood.look(p, r) == DragonLook.SCALES;
        // Supplement the single body rank already granted at creation, including on existing saves.
        // Keep these outside the training budget and remove them automatically on race changes.
        boolean human = Birth.humankind(r);
        mod(p, eternia.power.Stats.ACCURACY, ACCURACY, human ? 2 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, eternia.power.Stats.CRIT_CHANCE, CRIT, human ? 2 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, eternia.power.Stats.DODGE, DODGE, demon ? 1.5 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ARMOR, ARMOR, dragon ? 5 : lizard ? 3 : scaled ? 1 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ARMOR_TOUGHNESS, TOUGH, dragon ? 2 : lizard ? 1 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.MAX_HEALTH, HEALTH, (dragon ? 6 : r.equals(Undeath.SKELETON) || elf ? -4 : halfling ? 6 : lizard || vampire ? 4 : 0) + (scaled ? 2 : 0), AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ATTACK_DAMAGE, STRENGTH, (dragon ? 1 : halfling ? 2 : elf ? -.5 : lizard ? 1.5 : vampire ? 3 : 0) + (scaled ? .5 : 0), AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.SCALE, SIZE, dragon ? .12 : halfling ? -.3 : lizard ? .06 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, eternia.power.Stats.MAX_MANA, MANA, demon ? 1 : elf || halfling ? Birth.mana(r) - 1 : vampire ? Birth.mana(Birth.ELF) - 1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, eternia.power.Stats.MAX_STAMINA, STAMINA, elf || halfling ? Birth.stamina(r) - 1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.MOVEMENT_SPEED, SPEED, demon ? .025 : halfling ? .1 : vampire ? .15 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (dragon && d(p).getBooleanOr("eternia_dragon_eye", false)) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
    }

    static void mod(ServerPlayer p, net.minecraft.core.Holder<Attribute> a, Identifier id, double v, AttributeModifier.Operation op) {
        var inst = p.getAttribute(a);
        if (inst == null) return;
        if (v == 0) { if (inst.getModifier(id) != null) inst.removeModifier(id); return; }
        inst.addOrUpdateTransientModifier(new AttributeModifier(id, v, op));
    }

    static void demonTick(ServerPlayer p, ServerLevel l) {
        if (p.isCreative() || p.isSpectator()) return;
        var v = eternia.power.Vitals.of(p);
        boolean ghost = ghost(p);
        if (p.tickCount % 20 == 0) {
            // Energy Body refills mana fast; ghost form drains it instead.
            if (ghost) v.setMana(v.mana() - Math.max(3, v.maxMana() * .04) * (100 - eternia.progress.MasteryRules.saving(eternia.progress.Mastery.level(p, "demon_dematerialize"))) / 100);
            else v.setMana(v.mana() + v.maxMana() * .03);
            if (ghost && v.mana() <= 0) setGhost(p, false);
        }
        // Mana Is Life: an empty demon comes apart.
        if (v.mana() < 1 && p.tickCount % 10 == 0) {
            p.hurtServer(l, p.damageSources().magic(), 2f);
            l.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 6, .3, .5, .3, .02);
            if (p.tickCount % 40 == 0) p.sendSystemMessage(Component.literal("Your body is coming apart. Restore your mana!").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), true);
        }
        if (ghost && p.tickCount % 4 == 0) l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + .9, p.getZ(), 2, .25, .5, .25, .01);
    }

    static void dragonTick(ServerPlayer p, ServerLevel l) {
        if (!wings(p)) return;
        if (!p.getAbilities().mayfly && !p.isCreative() && !p.isSpectator()) { p.getAbilities().mayfly = true; p.onUpdateAbilities(); }
        if (p.getAbilities().flying && !p.isCreative() && p.tickCount % 20 == 0) {
            if (!eternia.power.Vitals.of(p).spendStamina(eternia.progress.MasteryRules.cost(4, eternia.progress.Mastery.level(p, "dragon_wings")))) { setWings(p, false); p.sendSystemMessage(Component.literal("Your wings give out.").withStyle(ChatFormatting.GRAY), true); }
        }
        if (p.getAbilities().flying && p.tickCount % 6 == 0) {
            Vec3 back = p.position().add(p.getLookAngle().multiply(-.4, 0, -.4)).add(0, 1.2, 0);
            l.sendParticles(ParticleTypes.CLOUD, back.x, back.y, back.z, 1, .4, .1, .4, 0);
        }
    }

    // ---- ghost form ------------------------------------------------------------------------------------------

    public static boolean ghost(ServerPlayer p) { return d(p).getBooleanOr("eternia_ghost", false); }

    static void setGhost(ServerPlayer p, boolean on) {
        d(p).putBoolean("eternia_ghost", on);
        if (on) p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60 * 10, 0, false, false));
        else p.removeEffect(MobEffects.INVISIBILITY);
        p.level().playSound(null, p.blockPosition(), on ? SoundEvents.SOUL_ESCAPE.value() : SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1f, on ? .8f : 1.4f);
        p.sendSystemMessage(Component.literal(on ? "You dematerialize. Blades pass through you, but magic burns twice as deep." : "You take form again.").withStyle(ChatFormatting.DARK_PURPLE), true);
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
            p.sendSystemMessage(Component.literal("Your hand passes through. Take form to strike.").withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ---- wings ----------------------------------------------------------------------------------------------

    public static boolean wings(ServerPlayer p) { return d(p).getBooleanOr("eternia_wings", false); }

    static void setWings(ServerPlayer p, boolean on) {
        d(p).putBoolean("eternia_wings", on);
        if (!p.isCreative() && !p.isSpectator()) { p.getAbilities().mayfly = on; if (!on) p.getAbilities().flying = false; p.onUpdateAbilities(); }
        DragonLook.update(p, race(p));
        p.level().playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1f, 1.3f);
        if (!on) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
        p.sendSystemMessage(Component.literal(on ? "Your wings unfold. Double-jump to fly; flapping costs stamina." : "Your wings fold away.").withStyle(ChatFormatting.GOLD), true);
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
            case "wings" -> setWings(p, !wings(p));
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
            case "ghost" -> setGhost(p, !ghost(p));
            case "sense" -> {
                for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(28), x -> x != p))
                    t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false));
                p.sendSystemMessage(Component.literal("You feel every spark of mana nearby.").withStyle(ChatFormatting.DARK_PURPLE), true);
            }
            default -> { }
        }
    }

    /** A cone of the dragon's own element, 9 blocks long. */
    static void breath(ServerPlayer p, ServerLevel l) {
        eternia.power.Element el = element(p);
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        var src = p.damageSources().indirectMagic(p, p);
        eternia.power.Hit.of(src).element(el);
        for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(9), x -> x != p && x.isAlive())) {
            Vec3 to = t.position().add(0, t.getBbHeight() / 2, 0).subtract(eye);
            if (to.length() > 9 || to.normalize().dot(look) < .75) continue;
            t.hurtServer(l, src, 10f);
            if (el == eternia.power.Element.FIRE) t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(), 80));
            if (el == eternia.power.Element.ICE) t.setTicksFrozen(t.getTicksRequiredToFreeze() + 80);
        }
        // The same cartoon breath as the dragons', in the colours of their exact affinity, from just below the eyes.
        var affinity = DragonBlood.affinity(p);
        eternia.vfx.SpellFx.spawn(l, eye.add(look.scale(.9)).add(0, -.35, 0), eternia.vfx.SpellFx.BREATH, 0xffffff, .8f, 22, look, 8.2f,
            eternia.vfx.BreathStyle.of(affinity == null ? "fire" : affinity.key()).ordinal());
        l.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.PLAYERS, 1f, 1.2f);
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
        act(p, "wings"); boolean fly = p.getAbilities().mayfly || p.isCreative(); act(p, "wings");
        out.append(String.format(" dragon armour %.0f, scale %.2f, wings fly %b", armor, scale, fly));
        j.putString("race", "demon"); passives(p, "demon");
        double mana = eternia.power.Vitals.of(p).maxMana();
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
