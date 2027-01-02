package eternia.unique;

import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Vfx.Theme;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import eternia.power.Vfx;

/** Meteor Step (speed is a weapon), Unstoppable Force (nobody can stop) and Living Forge (you are the anvil). */
final class Rushes {
    private Rushes() {}
    static final String METEOR = "path_propel_mythic", FORCE = "path_propel_transcendent", FORGE = "path_temper_mythic";
    private static final int FIRE = 0xff8a3a, AIR = 0xd9ecff, IRON = 0xffa040;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, METEOR, Theme.WIND, Rushes::boing, Rushes::speedKills, Rushes::billiards, Rushes::sender, Rushes::meteor);
        put(out, FORCE, Theme.WIND, Rushes::excuseMe, Rushes::dominoes, Rushes::noBrakes, Rushes::tailwind, Rushes::unstoppable);
        put(out, FORGE, Theme.FIRE, Rushes::iron, Rushes::quench, Rushes::houseCall, Rushes::furnace, Rushes::forge);
    }
    /** How fast someone really goes, in blocks a tick. The server's own value for a player is stale. */
    static Vec3 speed(LivingEntity e) { return e instanceof ServerPlayer o ? o.getKnownMovement() : e.getDeltaMovement(); }
    private static void go(LivingEntity e, Vec3 v) { e.setDeltaMovement(v); Weight.moved(e); }
    private static boolean fall(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity mine) { return who == mine && e.getSource().is(DamageTypeTags.IS_FALL); }

    // ---- Meteor Step ----

    private static boolean boing(ServerPlayer p, double power) {
        var d = p.getLookAngle(); go(p, new Vec3(d.x * 1.7, Math.max(.55, d.y * 1.5 + .3), d.z * 1.7)); p.fallDistance = 0;
        fx(p, p.position(), SpellFx.RING, AIR, 2.4, 12, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.SLIME_JUMP, 1.4f, .7f);
        Rule.start(new Rule(p, METEOR + "_1", 0, 160) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (fall(e, who, by)) { e.setCanceled(true); done = true; } } });
        return true;
    }
    private static boolean speedKills(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); effect(p, MobEffects.SPEED, ticks / 20.0, 1); fx(p, p.position(), SpellFx.AURA, FIRE, 1.6, 40, 0, Vfx.Theme.FIRE);
        Rule.start(new Rule(p, METEOR + "_2", 0, ticks) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from != by) return;
                double more = Math.min(.75, speed(by).length()); e.setAmount((float) (e.getAmount() * (1 + more)));
                if (more > .3) Laws.puff(who, ParticleTypes.CRIT, (int) (more * 20));
            }
        });
        return true;
    }
    private static boolean billiards(ServerPlayer p, double power) {
        var t = pick(p, 12);
        if (t == null) return nobody(p);
        if (Uniques.boss(t)) return Uniques.refuse(p, "Far too heavy to throw");
        var way = flat(p); go(t, new Vec3(way.x * 2.1, .35, way.z * 2.1)); sound(p, t.position(), SoundEvents.MACE_SMASH_AIR, 1.4f, 1.2f); fx(p, t.position(), SpellFx.RUSH, AIR, 1.4, 14, 0, Vfx.Theme.WIND);
        Rule.start(new Rule(p, METEOR + "_3", 0, 24) {
            private void crash(LivingEntity other) {
                done = true; fx(by, t.position(), SpellFx.SHATTER, AIR, 2, 16, 0, Vfx.Theme.WIND); sound(by, t.position(), SoundEvents.MACE_SMASH_GROUND, 1.4f, 1); shake(by, t.position(), 16, .8, 8);
                blow(by, t, 15 * power, Element.NONE); if (other != null) { blow(by, other, 15 * power, Element.NONE); if (other.isAlive()) toss(other, way.x * 1.2, .35, way.z * 1.2); }
            }
            @Override void tick() {
                if (!t.isAlive() || t.level() != level) { done = true; return; }
                var hit = Rule.foes(by, t.position(), 1.6 + t.getBbWidth() / 2).stream().filter(e -> e != t).findFirst().orElse(null);
                if (hit != null) crash(hit); else if (age() > 1 && t.horizontalCollision) crash(null);
            }
        });
        return true;
    }
    private static boolean sender(ServerPlayer p, double power) {
        int n = 0;
        for (var shot : Laws.shots(p.level(), p.position(), 12)) {
            if (shot.getOwner() == p || shot.getOwner() instanceof LivingEntity o && Laws.friend(p, o) || shot.getDeltaMovement().lengthSqr() < .02) continue;
            var to = shot.getOwner() instanceof LivingEntity o && o.isAlive() && o.level() == p.level() ? middle(o).subtract(shot.position()).normalize() : shot.getDeltaMovement().normalize().reverse();
            shot.setDeltaMovement(to.scale(Math.max(1.6, shot.getDeltaMovement().length() * 1.4))); shot.setOwner(p); shot.needsSync = true; n++;
        }
        fx(p, p.position(), SpellFx.RING, AIR, 12, 14, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BREEZE_DEFLECT, 1.6f, 1);
        var hit = strike(p, p.position(), 5, 7 * power, Element.WIND, e -> away(e, p.position(), 1, .35));
        return n + hit.size() > 0 || Uniques.refuse(p, "Nothing here to send back");
    }
    private static boolean meteor(ServerPlayer p, double power) {
        var goal = spot(p, 32); go(p, new Vec3(0, 1.5, 0)); p.fallDistance = 0; sound(p, p.position(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 2, .6f);
        Rule.start(new Rule(p, METEOR + "_5", 0, 70) {
            private boolean falling;
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (who == by && (fall(e, who, by) || falling)) e.setCanceled(true); }   // nothing stops a meteor in the air
            @Override void tick() {
                by.fallDistance = 0;
                if (age() < 14) return;
                if (!falling) { falling = true; fx(by, goal, SpellFx.ZONE, FIRE, 6, 30, 0, Vfx.Theme.FIRE); }
                var d = goal.subtract(by.position());
                if (age() > 17 && (by.onGround() || d.length() < 2.5)) { land(); return; }
                if (now() % 2 == 0) { go(by, d.normalize().scale(1.7)); level.sendParticles(ParticleTypes.FLAME, by.getX(), by.getY() + 1, by.getZ(), 12, .3, .5, .3, .02); }
            }
            private void land() {
                done = true; var c = by.position(); go(by, Vec3.ZERO);
                fx(by, c, SpellFx.FLASH, 0xfff0c0, 6, 8, 0, Vfx.Theme.FIRE); fx(by, c, SpellFx.FRACTURE, FIRE, 7, 30, 0, Vfx.Theme.FIRE); fx(by, c, SpellFx.FLAME, FIRE, 6, 24, 0, Vfx.Theme.FIRE); shake(by, c, 40, 2, 18); sound(by, c, SoundEvents.GENERIC_EXPLODE.value(), 2, .7f);
                strike(by, c, 6.5, 28 * power, Element.FIRE, e -> { e.igniteForSeconds(4); away(e, c, 1, .6); });
            }
            @Override void end(boolean over) { if (over && !done) land(); }
        });
        return true;
    }

    // ---- Unstoppable Force ----

    private static void sideways(LivingEntity e, Vec3 from, Vec3 way) { double s = e.position().subtract(from).dot(new Vec3(-way.z, 0, way.x)) < 0 ? -1 : 1; toss(e, -way.z * 1.2 * s + way.x * .5, .4, way.x * 1.2 * s + way.z * .5); }
    private static boolean excuseMe(ServerPlayer p, double power) {
        var way = flat(p); var done = new HashSet<UUID>(); fx(p, p.position(), SpellFx.RUSH, AIR, 2, 16, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.4f, .8f);
        repeat(p, 1, 1, 10, () -> {
            go(p, new Vec3(way.x * 1.35, Math.min(.05, p.getDeltaMovement().y), way.z * 1.35)); p.fallDistance = 0;
            for (var e : Rule.foes(p, p.position().add(way), 2.8)) if (done.add(e.getUUID())) { blow(p, e, 15 * power, Element.WIND); if (e.isAlive()) sideways(e, p.position(), way); }
        });
        return true;
    }
    private static final class Dominoes extends Rule {
        final double power; final Map<LivingEntity, Long> rolling = new HashMap<>();
        Dominoes(ServerPlayer p, int ticks, double power) { super(p, FORCE + "_2", 13, ticks); this.power = power; }
        private void push(LivingEntity e, Vec3 from) { if (Uniques.boss(e)) return; away(e, from, 1.3, .3); rolling.put(e, now() + 14); }
        @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (from != null && in(who) && in(from) && !rolling.containsKey(who) && !(who == by && from == by)) push(who, from.position()); }
        @Override void tick() {
            for (var e : java.util.List.copyOf(rolling.keySet())) {
                if (now() >= rolling.get(e) || !e.isAlive()) { rolling.remove(e); continue; }
                for (var o : everyone()) {
                    if (o == e || rolling.containsKey(o) || o.distanceTo(e) > 1.3 + (o.getBbWidth() + e.getBbWidth()) / 2) continue;
                    if (o == by) price(by, 4); else if (foe(by, o)) blow(by, o, 7 * power, Element.NONE); else continue;
                    if (o.isAlive()) push(o, e.position()); sound(by, o.position(), SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 1.4f, 1.2f);
                }
            }
        }
    }
    private static boolean dominoes(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, AIR, 13, ticks, 0, Vfx.Theme.WIND);
        Rule.start(new Dominoes(p, ticks, power)); Laws.tell(p.level(), p.position(), 15, "Whoever is hit here flies, and knocks over whoever is in the way"); return true;
    }
    private static boolean noBrakes(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, 0xbfefff, 13, ticks, 0, Vfx.Theme.ICE);
        Rule.start(new Rule(p, FORCE + "_3", 13, ticks) {
            { tick(); }
            @Override void tick() { for (var e : everyone()) { Rule.lend(e, Attributes.FRICTION_MODIFIER, "brakes", -.93, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, 8); Rule.part(e, Attributes.KNOCKBACK_RESISTANCE, "brakes", -1, 8); } }
        });
        Laws.tell(p.level(), p.position(), 15, "Nobody here can brake"); return true;
    }
    private static boolean tailwind(ServerPlayer p, double power) {
        double s = 30 * Math.min(1.5, power);
        for (var e : Laws.company(p, 14)) for (var x : e.getVehicle() instanceof LivingEntity mount ? java.util.List.of(e, mount) : java.util.List.of(e)) {
            effect(x, MobEffects.SPEED, s, 3); effect(x, MobEffects.JUMP_BOOST, s, 2); effect(x, MobEffects.DOLPHINS_GRACE, s, 1); fx(p, x.position(), SpellFx.RUSH, AIR, 1.4, 20, 0, Vfx.Theme.WIND);
        }
        sound(p, p.position(), SoundEvents.BREEZE_WHIRL, 1.4f, 1.2f); return true;
    }
    private static boolean unstoppable(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(7, power); Laws.unhold(p); sound(p, p.position(), SoundEvents.RAVAGER_ROAR, 1.6f, .8f);
        Rule.lend(p, Attributes.KNOCKBACK_RESISTANCE, "force", 1, AttributeModifier.Operation.ADD_VALUE, ticks); Rule.lend(p, Attributes.STEP_HEIGHT, "force", 1, AttributeModifier.Operation.ADD_VALUE, ticks);
        Rule.start(new Rule(p, FORCE + "_5", 0, ticks) {
            final Map<UUID, Long> hit = new HashMap<>();
            @Override boolean refuses(MobEffectEvent.Applicable e) { return e.getEntity() == by && (e.getEffectInstance().getEffect().equals(MobEffects.SLOWNESS) || e.getEffectInstance().getEffect().equals(eternia.power.Status.PARALYSIS) || e.getEffectInstance().getEffect().equals(eternia.power.Status.BURDENED) || e.getEffectInstance().getEffect().equals(eternia.power.Status.WEIGHED)); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (who == by && from != null) e.setAmount(e.getAmount() * .6f); if (fall(e, who, by)) e.setCanceled(true); }
            @Override void tick() {
                var way = flat(by);
                if (now() % 3 == 0) { go(by, new Vec3(way.x * .95, by.getDeltaMovement().y, way.z * .95)); fx(by, by.position().add(way), SpellFx.RUSH, AIR, 1.6, 8, 0, Vfx.Theme.WIND); }   // no stopping, for the one who runs either
                for (var e : Rule.foes(by, by.position().add(way), 2.8)) {
                    if (hit.getOrDefault(e.getUUID(), 0L) > now()) continue;
                    hit.put(e.getUUID(), now() + 20); blow(by, e, 17 * power, Element.NONE); if (e.isAlive()) sideways(e, by.position(), way);
                    shake(by, e.position(), 12, 1, 8); sound(by, e.position(), SoundEvents.MACE_SMASH_GROUND, 1.2f, .9f);
                }
            }
        });
        return true;
    }

    // ---- Living Forge ----

    private static boolean iron(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(18, power); fx(p, p.position(), SpellFx.IMBUE, IRON, 1.6, 40, 0, Vfx.Theme.FIRE);
        Rule.start(new Rule(p, FORGE + "_1", 0, ticks) {
            int struck;
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) {
                if (from != by || who == by || struck >= 5 || !beat(0, 5)) return;
                struck++; sound(by, by.position(), SoundEvents.ANVIL_USE, .5f, .8f + struck * .15f); say(by, "Tempered " + struck + " of 5: " + struck * 7 + "% less damage");
            }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (who == by) e.setAmount(e.getAmount() * (1 - .07f * struck)); }
        });
        return true;
    }
    private static boolean quench(ServerPlayer p, double power) {
        boolean hot = p.isOnFire() || Rule.holds(p, FORGE + "_5"); p.clearFire(); p.setTicksFrozen(0);
        fx(p, p.position(), SpellFx.CLOUD, 0xe8eef2, 6, 40, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.FIRE_EXTINGUISH, 1.6f, .7f); p.level().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 60, 2, .6, 2, .05);
        strike(p, p.position(), 6.5, (hot ? 14 : 8) * power, Element.WATER, e -> blind(e, 3 * power)); p.heal((float) ((hot ? 8 : 4) * power)); return true;
    }
    private static boolean houseCall(ServerPlayer p, double power) {
        int n = 0;
        for (var o : Laws.company(p, 6)) if (o instanceof ServerPlayer) for (var slot : EquipmentSlot.values()) {
            ItemStack s = o.getItemBySlot(slot);
            if (!s.isDamaged() || Conjured.is(s)) continue;
            s.setDamageValue(Math.max(0, s.getDamageValue() - (int) Math.ceil(s.getMaxDamage() * .15))); n++;
        }
        if (n == 0) return Uniques.refuse(p, "Nothing you wear or hold needs mending");
        fx(p, p.position(), SpellFx.AURA, IRON, 2, 30, 0, Vfx.Theme.FIRE); sound(p, p.position(), SoundEvents.ANVIL_USE, 1, 1.1f); return say(p, s(n, "piece", "pieces") + " mended");
    }
    private static boolean furnace(ServerPlayer p, double power) {
        int left = 24, made = 0; var bag = p.getInventory(); var l = p.level();
        for (int i = 0; i < 36 && left > 0; i++) {
            var s = bag.getItem(i);
            if (!s.is(Tags.Items.RAW_MATERIALS) && !s.is(Tags.Items.ORES)) continue;
            var in = new SingleRecipeInput(s.copyWithCount(1)); var recipe = l.getServer().getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, l);
            if (recipe.isEmpty()) continue;
            int n = Math.min(left, s.getCount()); var out = recipe.get().value().assemble(in);
            s.shrink(n); left -= n; made += n * out.getCount();
            for (int k = n * out.getCount(); k > 0; ) { int q = Math.min(k, out.getMaxStackSize()); k -= q; bag.placeItemBackInInventory(out.copyWithCount(q), net.minecraft.util.Prediction.SERVER_ONLY); }
        }
        if (made == 0) return Uniques.refuse(p, "No raw ore in your bag");
        fx(p, p.position(), SpellFx.FLAME, IRON, 1.6, 30, 0, Vfx.Theme.FIRE); sound(p, p.position(), SoundEvents.BLASTFURNACE_FIRE_CRACKLE, 2, 1); return say(p, s(made, "piece", "pieces") + " smelted in your pocket");
    }
    private static boolean forge(ServerPlayer p, double power) {
        if (p.isInWater()) return Uniques.refuse(p, "Not under water");
        int ticks = Uniques.ticks(14, power); fx(p, p.position(), SpellFx.FLAME, IRON, 2.5, 40, 0, Vfx.Theme.FIRE); sound(p, p.position(), SoundEvents.FIRECHARGE_USE, 1.6f, .5f);
        Rule.start(new Rule(p, FORGE + "_5", 3.2, ticks) {
            { follows = true; }
            @Override void tick() {
                if (by.isInWater()) { done = true; say(by, "The water put you out"); sound(by, at, SoundEvents.FIRE_EXTINGUISH, 1.4f, 1); return; }
                if (!beat(0, 20)) return;
                fx(by, at, SpellFx.FLAME, IRON, 2.2, 22, 0, Vfx.Theme.FIRE);
                for (var e : foes()) { blow(by, e, 5 * power, Element.FIRE); e.igniteForSeconds(3); }
            }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from == by && e.getSource().getDirectEntity() == by) { e.setAmount(e.getAmount() * 1.3f); who.igniteForSeconds(3); return; }
                if (who != by || !e.getSource().is(DamageTypeTags.IS_FIRE) && Hit.read(e.getSource()).element() != Element.FIRE) return;
                float n = e.getAmount(); e.setCanceled(true); if (beat(1, 10)) by.heal(Math.min(3, n / 2));
            }
        });
        return true;
    }
}
