package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Status;
import eternia.progress.Progress;
import eternia.text.Emphasis;
import eternia.text.Voice;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * What Humankind is born as. "Humankind needs to be human in its appearence no tails no scales no wings", with "a natural
 * born vampire" and "a polymorph" as the owner's own ideas (GOD/Noxys, 2 Jan 2027). What sets these births apart is inside.
 * Elves and halflings are the owner's from before and "perfect": they only gained the active skill every race has now.
 * The journal's race is the birth itself ("dhampir"), see {@link Birth}.
 *
 * PROVISIONAL: the list is Claude's ("ill let you make up the dragonkind and other stuff"), and every number is a first playtest value.
 */
public enum HumanKind {
    HUMAN(0, 0xffcfa466, 1, 1, 0, 0, "human_grit", "{+Skills grow twice as fast}"),
    ELF(12, 0xff5f8f5a, 4, .5, -4, -.5, "human_moonlance", "{+4x mana}, refills fast\n{-Half the stamina}\n{-2 hearts fewer}\n{-Weaker hits}"),
    DHAMPIR(6, 0xff9a2634, 1, 1, 0, .5, "human_crimson", "{+Every kill heals 2 hearts}\n{+Sees in the dark}\n{+Walks in the sun}\n{-Light magic hurts half as much again}"),
    SEER(6, 0xff8a70d0, 1.5, 1, -2, 0, "human_omen", "{+Dodges 8% of all blows}\n{+Hunters glow} before they reach you\n{-1 heart fewer}"),
    AASIMAR(6, 0xffffe9a0, 1.5, 1, 0, 0, "human_halo", "{+Heals and hits harder in daylight}\n{-Weaker hits at night}"),
    BERSERKER(6, 0xffd0482c, .5, 1.25, 2, 1, "human_rage", "{+Survives a killing blow} every 5 minutes\n{+Stronger hits}\n{-Half the mana}"),
    POLYMORPH(6, 0xff3f9a90, 1, 1, -2, 0, "human_face", "{+Wounds close by themselves}\n{+Monsters notice you late}\n{-1 heart fewer}"),
    NULLBORN(6, 0xff59616e, .05, 1.25, 2, 0, "human_hush", "{+Magic hurts half as much}\n{+1 heart more}\n{-Almost no mana}"),
    HALFLING(12, 0xffb5623a, .05, 2, 6, 2, "human_tumble", "{+2x stamina}\n{+3 hearts more}\n{+Stronger hits}\n{+Faster feet}\n{-Almost no mana}\n**Small body**");

    /** The skill of a body that humankind turns into. */
    private static final Map<String, String> TURNED = Map.of(Vampire.VAMPIRE, "human_mist", Lycan.LYCAN, "human_moon", Undeath.GHOUL, "human_lunge", Undeath.SKELETON, "human_bones", DragonBlood.LIZARDFOLK, "dragon_claw");

    public final int weight, color;
    final double mana, stamina, health, strength;
    final String skill;
    private final String gifts;
    HumanKind(int weight, int color, double mana, double stamina, double health, double strength, String skill, String gifts) {
        this.weight = weight; this.color = color; this.mana = mana; this.stamina = stamina; this.health = health; this.strength = strength; this.skill = skill; this.gifts = gifts;
    }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String title() { return name().charAt(0) + id().substring(1); }
    public String named() { return ("AEIOU".indexOf(name().charAt(0)) >= 0 ? "an " : "a ") + id(); }
    /** What sets them apart, for {@link Emphasis}. */
    public String traits() { return gifts + "\n" + active(skill); }
    /** The line about a birth's own skill, the same for every race. */
    static String active(String skill) { var a = eternia.progress.Abilities.ALL.get(skill); return a == null ? "" : "**Skill: " + a.name() + "**"; }

    /** The birth with this id, or null for a race that is not of humankind. */
    public static HumanKind of(String race) { for (var k : values()) if (k.id().equals(race)) return k; return null; }
    static HumanKind of(ServerPlayer p) { return of(Physiology.race(p)); }

    /** The one skill that comes with a body, whatever race it is, or nothing before there is one. */
    public static String own(ServerPlayer p) {
        String race = Physiology.race(p);
        var human = of(race); var beast = BeastKind.of(p);
        if (human != null) return human.skill;
        if (beast != null) return beast.skills.getFirst();
        if (race.equals("dragon")) return DragonKind.of(p).own();
        if (race.equals("demon")) return Demon.own(p);
        return TURNED.getOrDefault(race, "");
    }
    static boolean skill(String id) { return id.startsWith("human_"); }

    /** Hands over the skill of the body they have now, and takes back those of bodies they left. */
    static void hand(ServerPlayer p) {
        String own = own(p);
        var has = PlayerPoints.skills(p);
        if (has.stream().anyMatch(s -> skill(s) && !s.equals(own))) {
            PlayerPoints.journal(p).putString("skills", String.join(",", has.stream().filter(s -> !skill(s) || s.equals(own)).toList()));
            PlayerPoints.save(p);
            for (String s : has) if (skill(s) && !s.equals(own)) Progress.replaceOnKeys(p, s, own);
            Progress.sync(p);
        }
        if (own.isEmpty() || !eternia.progress.Abilities.ALL.containsKey(own) || !PlayerPoints.learn(p, own)) return;
        Progress.autoSlot(p, own);
        Progress.sync(p);
    }

    // ---- living in this body -----------------------------------------------------------------------------------

    private static final net.minecraft.resources.Identifier SUN = Physiology.id("human_sun");
    private static final String SAVED = "eternia_berserk_ready", ROLL = "eternia_roll_until", RAGE = "eternia_rage_until";
    /** How long a berserker needs before death can be refused again, how long a borrowed face lasts, and how long rage does. */
    static final int REFUSE = 6000, FACE = 6000, SCENT = 1200, RAGES = 240;

    /** A kind of monster that takes them for one of its own. */
    private record Scent(EntityType<?> kind, long until) {}
    private static final Map<UUID, Scent> SCENTS = new HashMap<>();
    static boolean kin(ServerPlayer p, LivingEntity m) { var s = SCENTS.get(p.getUUID()); return s != null && s.kind == m.getType() && s.until > p.level().getGameTime() && m.getLastHurtByMob() != p; }

    /** Every half second: daylight, night eyes and slow healing. Takes it away from anyone who is no longer that kind. */
    static void second(ServerPlayer p) {
        var k = of(p);
        var l = (ServerLevel) p.level();
        boolean day = l.isBrightOutside(), whole = p.tickCount % 20 == 0;
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, SUN, k != AASIMAR ? 0 : day ? 1.5 : l.isDarkOutside() ? -1 : 0, AttributeModifier.Operation.ADD_VALUE);
        if (!Face.NONE.equals(p.getData(Face.TYPE)) && (k != POLYMORPH || p.getData(Face.TYPE).until() <= l.getGameTime())) unmask(p);
        if (k == null || !whole || !p.isAlive()) return;
        if (k == DHAMPIR) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
        if (k == AASIMAR && p.tickCount % 80 == 0 && day && l.canSeeSky(p.blockPosition())) p.heal(1);
        if (k == POLYMORPH && p.tickCount % 100 == 0) p.heal(1);
        if (k == SEER) for (var m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() == p)) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
    }
    static void tick(ServerPlayer p) {
        if (p.tickCount % 10 == 0) second(p);
        if (p.tickCount % 40 == 0 && p.isAlive()) hand(p);
    }

    static boolean until(ServerPlayer p, String key) { return Physiology.d(p).getLongOr(key, 0) > p.level().getGameTime(); }
    private static void say(ServerPlayer p, String text) { p.sendSystemMessage(Emphasis.CHAT.of(text), true); }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            var k = of(p);
            if (k == HALFLING && until(p, ROLL)) { e.setCanceled(true); return; }
            if (k == BERSERKER && until(p, RAGE)) e.setAmount(e.getAmount() * 1.25f);
            if (k == NULLBORN && Physiology.magical(e.getSource())) e.setAmount(e.getAmount() * (Rise.is(p, Rise.MAGEBANE) ? .25f : .5f));
            if (k == DHAMPIR && Hit.of(e.getSource()).element() == Element.LIGHT) e.setAmount(e.getAmount() * 1.5f);
        });
        // After the races that have a better reason to live, before anything that counts the dead.
        bus.addListener(EventPriority.LOW, (LivingDeathEvent e) -> {
            if (e.isCanceled()) return;
            if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && refuse(p)) { e.setCanceled(true); return; }
            if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p && of(p) == DHAMPIR) p.heal(Rise.is(p, Rise.NIGHTBLADE) ? 8 : 4);
        });
        bus.addListener((LivingChangeTargetEvent e) -> { if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && kin(p, e.getEntity())) e.setCanceled(true); });
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && of(p) == POLYMORPH) e.modifyVisibility(.6); });
        // Nobody strikes somebody with a borrowed face and keeps it.
        bus.addListener((LivingDamageEvent.Post e) -> { if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() instanceof Player && e.getEntity() != p) unmask(p); });
        bus.addListener((PlayerEvent.NameFormat e) -> { var f = e.getEntity().getExistingDataOrNull(Face.TYPE); if (f != null && !f.name().isEmpty()) e.setDisplayname(net.minecraft.network.chat.Component.literal(f.name())); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SCENTS.remove(e.getEntity().getUUID()));
    }

    /** A berserker does not go down with the first killing blow. */
    private static boolean refuse(ServerPlayer p) {
        if (of(p) != BERSERKER) return false;
        var j = PlayerPoints.journal(p);
        long now = p.level().getGameTime(), ready = j.getLongOr(SAVED, 0);
        if (now < ready && ready - now <= REFUSE) return false;
        boolean lord = Rise.is(p, Rise.WARLORD);
        j.putLong(SAVED, now + (lord ? REFUSE * 3 / 5 : REFUSE));
        PlayerPoints.save(p);
        p.setHealth(Math.max(2, p.getMaxHealth() * .15f));
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 2)); p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120, 0));
        show(p, ParticleTypes.ANGRY_VILLAGER, SoundEvents.RAVAGER_ROAR, .9f);
        Voice.SOUL.say("Not yet", "You {+refused to die}. {-Not again for " + (lord ? 3 : 5) + " minutes.}").to(p);
        return true;
    }

    // ---- borrowed faces ----------------------------------------------------------------------------------------

    static void unmask(ServerPlayer p) {
        if (Face.NONE.equals(p.getData(Face.TYPE))) return;
        p.setData(Face.TYPE, Face.NONE);
        p.refreshDisplayName();
        RaceLook.update(p, Physiology.race(p)); RaceLook.appearance(p, Physiology.race(p));
        show(p, ParticleTypes.POOF, SoundEvents.ARMOR_EQUIP_LEATHER.value(), .8f);
        say(p, "You are **yourself** again.");
    }
    private static boolean mask(ServerPlayer p, LivingEntity who) {
        boolean master = Rise.is(p, Rise.DOPPELGANGER);
        long until = p.level().getGameTime() + (master ? FACE * 3 : FACE);
        Face face;
        if (who instanceof ServerPlayer o) {
            var theirs = o.getData(Face.TYPE);   // somebody else's borrowed face is as good as their own
            face = theirs.name().isEmpty() ? new Face(o.getUUID().toString(), o.getGameProfile().name(), eternia.look.Self.of(o).face(), o.getData(RaceLook.TYPE), o.getData(RaceLook.STYLE), until) : new Face(theirs.who(), theirs.name(), theirs.look(), theirs.race(), theirs.style(), until);
        } else if (who instanceof eternia.folk.Citizen c) face = new Face("", c.who().name(), c.look() & 0xffffffffL | (long) c.genes() << 32, "", 0, until);
        else return false;
        p.setData(Face.TYPE, face);
        p.refreshDisplayName();
        RaceLook.update(p, Physiology.race(p)); RaceLook.appearance(p, Physiology.race(p));
        show(p, ParticleTypes.POOF, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.1f);
        say(p, "You are **" + face.name() + "** for " + (master ? 15 : 5) + " minutes, or until you hurt a player. Cast again to stop.");
        Rise.did(p, Rise.DOPPELGANGER, 1);
        return true;
    }

    // ---- their own skills --------------------------------------------------------------------------------------

    private static void show(ServerPlayer p, SimpleParticleType what, SoundEvent sound, float pitch) {
        var l = (ServerLevel) p.level();
        l.sendParticles(what, p.getX(), p.getY() + 1, p.getZ(), 24, .8, .6, .8, .05);
        l.playSound(null, p.blockPosition(), sound, SoundSource.PLAYERS, .9f, pitch);
    }
    private static void push(net.minecraft.world.entity.Entity who) { who.needsSync = true; if (who instanceof ServerPlayer p) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p)); }
    private static void give(LivingEntity who, net.minecraft.core.Holder<MobEffect> what, int ticks, int level, ServerPlayer by) { who.addEffect(new MobEffectInstance(what, ticks, level), by); }
    private static boolean hurt(ServerPlayer p, LivingEntity t, Element element, float damage) {
        var source = p.damageSources().indirectMagic(p, p);
        Hit.of(source).element(element);
        return t.hurtServer((ServerLevel) p.level(), source, damage);
    }
    private static boolean ahead(ServerPlayer p, LivingEntity t, double cone) { var to = t.getBoundingBox().getCenter().subtract(p.getEyePosition()); return to.lengthSqr() < 1 || to.normalize().dot(p.getLookAngle()) > cone; }
    private static void wash(LivingEntity who, boolean good) { for (var e : List.copyOf(who.getActiveEffects())) if (e.getEffect().value().isBeneficial() == good) who.removeEffect(e.getEffect()); }
    private static java.util.stream.Stream<ServerPlayer> friends(ServerPlayer p, double reach) {
        return p.level().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(reach), o -> DragonKind.friend(p, o)).stream();
    }

    /** Casts the skill of the body they have. Anybody else's does nothing. */
    static void act(ServerPlayer p, String what) {
        if (!own(p).equals("human_" + what)) return;
        var l = (ServerLevel) p.level();
        var d = Physiology.d(p);
        long now = l.getGameTime();
        var look = p.getLookAngle();
        var hit = p.damageSources().playerAttack(p);
        switch (what) {
            case "grit" -> {
                wash(p, false);
                p.heal(4 + (p.getMaxHealth() - p.getHealth()) * .25f);
                give(p, MobEffects.SPEED, 120, 0, p); give(p, MobEffects.STRENGTH, 120, 0, p);
                show(p, ParticleTypes.HAPPY_VILLAGER, SoundEvents.PLAYER_LEVELUP, 1.4f);
            }
            case "moonlance" -> {
                var from = p.getEyePosition();
                for (var t : DragonKind.foes(p, 20)) {
                    var at = t.getBoundingBox().getCenter().subtract(from);
                    double far = at.dot(look);
                    if (far > 0 && at.subtract(look.scale(far)).length() < 1 + t.getBbWidth() / 2 && p.hasLineOfSight(t)) hurt(p, t, Element.LIGHT, 9);
                }
                for (int i = 2; i < 40; i++) { var at = from.add(look.scale(i / 2.0)); l.sendParticles(ParticleTypes.END_ROD, at.x, at.y - .2, at.z, 1, .03, .03, .03, 0); }
                l.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.5f);
            }
            case "tumble" -> {
                d.putLong(ROLL, now + 14);
                var way = Vec3.directionFromRotation(0, p.getYRot());
                p.setDeltaMovement(way.x * 1.25, .25, way.z * 1.25); push(p);
                for (var m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(4), m -> m.getTarget() == p && !Demon.boss(m))) m.setTarget(null);
                give(p, MobEffects.STRENGTH, 60, 0, p);
                show(p, ParticleTypes.CLOUD, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f);
            }
            case "crimson" -> {
                if (p.getHealth() <= 4) { Demon.refuse(p, "{-You have no blood to spare.}"); return; }
                p.setHealth(p.getHealth() - 3);
                int struck = 0;
                for (var t : DragonKind.foes(p, 7)) if (ahead(p, t, .5) && hurt(p, t, Element.DARKNESS, 10)) struck++;
                p.heal(Math.min(4, struck) * 2);
                for (int i = 1; i < 7; i++) for (int a = -2; a <= 2; a++) { var at = p.getEyePosition().add(look.yRot(a * .22f).scale(i)); l.sendParticles(net.minecraft.core.particles.DustParticleOptions.REDSTONE, at.x, at.y - .4, at.z, 3, .15, .15, .15, 0); }
                l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1f, .6f);
            }
            case "omen" -> {
                give(p, Status.FORESIGHT, 120, 1, p);
                for (var t : DragonKind.foes(p, 24)) { give(t, MobEffects.GLOWING, 160, 0, p); if (!Demon.boss(t)) give(t, Status.EXPOSED, 80, 0, p); }
                show(p, ParticleTypes.ENCHANT, SoundEvents.ENCHANTMENT_TABLE_USE, 1.3f);
            }
            case "halo" -> {
                float good = Rise.is(p, Rise.SAINT) ? 10 : 6;
                p.heal(good); friends(p, 9).forEach(o -> { o.heal(good); l.sendParticles(ParticleTypes.HEART, o.getX(), o.getY() + 2, o.getZ(), 4, .3, .2, .3, 0); });
                for (var t : DragonKind.foes(p, 6)) if (!(t instanceof ServerPlayer o && DragonKind.friend(p, o))) hurt(p, t, Element.LIGHT, Undeath.is(t) ? 12 : 5);
                show(p, ParticleTypes.END_ROD, SoundEvents.BEACON_ACTIVATE, 1.6f);
            }
            case "rage" -> {
                d.putLong(RAGE, now + RAGES);
                give(p, MobEffects.STRENGTH, RAGES, 1, p); give(p, MobEffects.SPEED, RAGES, 0, p); give(p, MobEffects.HASTE, RAGES, 1, p);
                show(p, ParticleTypes.ANGRY_VILLAGER, SoundEvents.RAVAGER_ROAR, 1.3f);
            }
            case "face" -> {
                if (!Face.NONE.equals(p.getData(Face.TYPE))) { unmask(p); return; }
                var who = l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), t -> t != p && t.isAlive() && !t.isSpectator() && !t.isInvisible() && (DragonKind.looksAt(p, t, 8) || ahead(p, t, .93)) && p.hasLineOfSight(t)).stream()
                    .min(Comparator.comparingDouble(t -> t.distanceToSqr(p))).orElse(null);
                if (who != null && mask(p, who)) return;
                if (!(who instanceof Mob m) || Demon.boss(m)) { Demon.refuse(p, "{-Look at a person or a monster} within 8 blocks."); return; }
                SCENTS.put(p.getUUID(), new Scent(m.getType(), now + SCENT));
                for (var o : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), o -> o.getType() == m.getType() && o.getTarget() == p)) { o.setLastHurtByMob(null); o.setTarget(null); }
                show(p, ParticleTypes.WITCH, SoundEvents.ILLUSIONER_MIRROR_MOVE, .8f);
                say(p, "You smell like **" + m.getType().getDescription().getString() + "**: they {+leave you alone} for 1 minute, unless you strike them.");
                Rise.did(p, Rise.DOPPELGANGER, 1);
            }
            case "hush" -> {
                wash(p, false);
                for (var shot : l.getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(8), s -> s.getOwner() != p)) { l.sendParticles(ParticleTypes.SMOKE, shot.getX(), shot.getY(), shot.getZ(), 6, .1, .1, .1, 0); shot.discard(); }
                for (var t : DragonKind.foes(p, 8)) {
                    if (!Demon.boss(t)) wash(t, true);
                    if (t instanceof ServerPlayer o) Demon.steal(o, 30);
                    t.hurtServer(l, hit, 6); give(t, MobEffects.WEAKNESS, 120, 0, p); give(t, MobEffects.SLOWNESS, 60, 0, p);
                }
                show(p, ParticleTypes.SQUID_INK, SoundEvents.BEACON_DEACTIVATE, .7f);
            }
            case "moon" -> {
                for (var t : DragonKind.foes(p, 10)) { give(t, MobEffects.SLOWNESS, 80, 0, p); give(t, MobEffects.WEAKNESS, 80, 0, p); }
                give(p, MobEffects.SPEED, 160, 1, p); give(p, MobEffects.STRENGTH, 160, 0, p);
                if (Lycan.out(p)) p.heal(6);
                show(p, ParticleTypes.SONIC_BOOM, SoundEvents.RAVAGER_ROAR, 1.6f);
            }
            case "mist" -> {
                give(p, MobEffects.INVISIBILITY, 80, 0, p); give(p, MobEffects.SPEED, 80, 2, p); give(p, MobEffects.RESISTANCE, 80, 1, p);
                for (var m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), m -> m.getTarget() == p && !Demon.boss(m))) m.setTarget(null);
                show(p, ParticleTypes.LARGE_SMOKE, SoundEvents.BAT_TAKEOFF, .7f);
            }
            case "lunge" -> {
                p.setDeltaMovement(look.x * 1.1, Math.clamp(look.y * .7 + .35, .25, .8), look.z * 1.1); push(p);
                DragonKind.foes(p, 5).stream().filter(t -> ahead(p, t, .4)).min(Comparator.comparingDouble(t -> t.distanceToSqr(p))).ifPresent(t -> {
                    if (t.hurtServer(l, hit, 9)) { eternia.creature.Ghoul.graveChill(p, t); p.getFoodData().eat(2, .2f); p.heal(2); }
                });
                show(p, ParticleTypes.CLOUD, SoundEvents.ZOMBIE_AMBIENT, .6f);
            }
            case "bones" -> {
                DragonKind.foes(p, 14).stream().filter(t -> ahead(p, t, .6) && p.hasLineOfSight(t)).sorted(Comparator.comparingDouble(t -> t.distanceToSqr(p))).limit(3).forEach(t -> {
                    var from = p.getEyePosition(); var to = t.getBoundingBox().getCenter();
                    for (int i = 0; i <= 10; i++) { var at = from.lerp(to, i / 10.0); l.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 6, .05, .05, .05, 0); }
                    if (t.hurtServer(l, hit, 7)) give(t, MobEffects.SLOWNESS, 60, 1, p);
                });
                show(p, ParticleTypes.CRIT, SoundEvents.SKELETON_HURT, 1.2f);
            }
            default -> { }
        }
    }
}
