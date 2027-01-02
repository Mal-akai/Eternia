package eternia.life;

import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Villagers are the common people (GOD/Noxys, 26 Dec 2026): "the lowest class human bottom of the barrel for stats the
 * commoners and peasants", but "occasionaly like an human some should be born exceptionally strong".
 * <ul>
 * <li><b>Commoners</b> have the body of a player who never trained and half a new player's Tao, and living does not
 * change that. The gifted and the rare heroes are born far stronger, grow like monsters do, and fight.</li>
 * <li><b>Word gets around:</b> hurt one and everyone near runs and hears who did it. Minecraft's own gossip carries it
 * on from there. They keep away from someone with a bad name and won't trade with a murderer.</li>
 * <li><b>Making up for it:</b> kill a monster that was after them, or sneak and hand them emeralds.</li>
 * </ul>
 * What someone is born as is read from their soul, so it lasts through death, undeath and the cure.
 */
public final class Folk {
    private Folk() {}

    public enum Birth {
        COMMONER(0, 0, "a commoner"), GIFTED(10, 3, "born gifted"), HERO(40, 7, "born to be a hero");
        /** Added to 20 health and 1 damage. */
        final double health, damage;
        final String read;
        Birth(double health, double damage, String read) { this.health = health; this.damage = damage; this.read = read; }
    }

    /** Reputation at which they keep their distance, and at which they refuse to trade. One witnessed murder is -125, one blow -25. */
    static final int FEARED = -50, HATED = -100;
    static final double EARSHOT = 16, WARY = 8;
    private static final float FLEEING = 0.8f, CHARGING = 0.85f;   // neither may equal the 0.75 of Minecraft's own panic
    private static final Identifier BODY = Identifier.fromNamespaceAndPath("eternia", "born_strength");

    static void register(IEventBus mod) {
        mod.addListener((EntityAttributeModificationEvent e) -> { if (!e.has(EntityTypes.VILLAGER, Attributes.ATTACK_DAMAGE)) e.add(EntityTypes.VILLAGER, Attributes.ATTACK_DAMAGE, 1); });
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((EntityTickEvent.Post e) -> {
            if (e.getEntity() instanceof Villager v && v.isAlive() && !v.isNoAi() && v.level() instanceof ServerLevel w) tick(w, v);
        });
        bus.addListener(Folk::greeted);
        bus.addListener(EventPriority.LOWEST, Folk::rescued);
    }

    static boolean is(LivingEntity e) { return e instanceof AbstractVillager; }
    static Birth birth(CreatureSoul s) { return s.potential() >= CreatureSoul.HERO_FROM ? Birth.HERO : s.potential() >= CreatureSoul.GIFTED_FROM ? Birth.GIFTED : Birth.COMMONER; }
    public static Birth birth(LivingEntity e) { return birth(Souls.creature(e)); }
    static boolean common(LivingEntity e) { return is(e) && birth(e) == Birth.COMMONER; }

    /** Gives a villager the body it was born with. */
    static void body(Mob m) {
        if (!(m instanceof Villager)) return;
        var b = birth(m);
        var health = m.getAttribute(Attributes.MAX_HEALTH);
        var now = health == null ? null : health.getModifier(BODY);
        if ((now == null ? 0 : now.amount()) == b.health) return;
        float share = m.getHealth() / Math.max(1, m.getMaxHealth());
        mod(m, Attributes.MAX_HEALTH, b.health);
        mod(m, Attributes.ATTACK_DAMAGE, b.damage);
        if (m.isAlive()) m.setHealth(m.getMaxHealth() * share);
    }
    private static void mod(Mob m, Holder<Attribute> a, double amount) {
        var inst = m.getAttribute(a);
        if (inst != null) inst.addOrReplacePermanentModifier(new AttributeModifier(BODY, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    static boolean fights(Villager v) { return !v.isBaby() && birth(v) != Birth.COMMONER; }

    static void hurt(ServerLevel w, Villager v, LivingEntity foe) {
        if (fights(v) && v.getHealth() > v.getMaxHealth() * 0.3f) { var mind = v.getData(Instincts.MIND); mind.foe = foe; mind.angryUntil = w.getGameTime() + 200; }
        else scare(v, foe, 120);
        UUID who = Instincts.survival(foe) ? foe.getUUID() : null;
        for (var kin : w.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(EARSHOT), k -> k != v && k.isAlive())) {
            // Those already running have heard.
            if (Instincts.afraid(kin)) continue;
            if (who != null) kin.getGossips().add(who, GossipType.MINOR_NEGATIVE, 10);
            if (fights(kin)) { var mind = kin.getData(Instincts.MIND); if (mind.foe == null) { mind.foe = foe; mind.angryUntil = w.getGameTime() + 200; } }
            else scare(kin, foe, 80 + w.getRandom().nextInt(40));
        }
    }
    private static void scare(Villager v, LivingEntity from, int ticks) {
        if (v.isSleeping()) v.stopSleeping();
        Instincts.frighten(v, from.position(), ticks);
    }

    static void tick(ServerLevel w, Villager v) {
        if (Instincts.afraid(v)) { Tribes.run(v, FLEEING); return; }
        var mind = v.getData(Instincts.MIND);
        if (mind.foe != null) { fight(w, v, mind); return; }
        if ((v.tickCount + v.getId()) % 20 != 0 || v.isSleeping()) return;
        // Minecraft already tells villagers which monster is nearest; the strong ones go for it.
        if (fights(v)) {
            var near = v.getBrain().getMemory(MemoryModuleType.NEAREST_HOSTILE).orElse(null);
            if (near != null && near.isAlive() && v.getHealth() > v.getMaxHealth() * 0.3f) { mind.foe = near; mind.angryUntil = w.getGameTime() + 200; }
            return;
        }
        if (v.isTrading() || v.getGossips().getGossipEntries().isEmpty()) return;
        for (var p : w.players())
            if (wary(v, p)) { scare(v, p, 60); return; }
    }
    static boolean wary(Villager v, ServerPlayer p) {
        return p.distanceToSqr(v) < WARY * WARY && Instincts.survival(p) && !p.isShiftKeyDown() && v.getPlayerReputation(p) <= FEARED && v.hasLineOfSight(p);
    }

    private static void fight(ServerLevel w, Villager v, Instincts.Mind mind) {
        var foe = mind.foe;
        boolean fair = foe.isAlive() && foe.level() == w && !(foe instanceof ServerPlayer && !Instincts.survival(foe));
        if (!fair || w.getGameTime() > mind.angryUntil || foe.distanceToSqr(v) > 400) { mind.foe = null; return; }
        if (v.getHealth() <= v.getMaxHealth() * 0.3f) { mind.foe = null; scare(v, foe, 120); return; }
        if (v.isSleeping()) v.stopSleeping();
        v.getLookControl().setLookAt(foe, 30, 30);
        var going = v.getBrain().getMemory(MemoryModuleType.WALK_TARGET);
        if (going.isEmpty() || going.get().getSpeedModifier() != CHARGING) v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(foe, CHARGING, 1));
        if (mind.blow > 0) mind.blow--;
        else if (v.isWithinMeleeAttackRange(foe) && v.hasLineOfSight(foe)) {
            mind.blow = eternia.power.Vitals.of(v).spendStamina(8) ? 20 : 40;   // out of breath, every second blow
            if (v.doHurtTarget(w, foe)) { mind.angryUntil = w.getGameTime() + 200; v.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 0.8f, 1); }
        }
    }

    /** No trade with a murderer; sneaking with emeralds in hand gives one and mends your name a little. */
    private static void greeted(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Villager v) || !(e.getEntity() instanceof ServerPlayer p) || !v.isAlive() || v.isBaby() || e.getHand() != InteractionHand.MAIN_HAND) return;
        int name = v.getPlayerReputation(p);
        if (p.isShiftKeyDown() && e.getItemStack().is(Items.EMERALD) && name < 0) {
            amends(v, p.getUUID());
            e.getItemStack().consume(1, p);
            v.playSound(v.getPlayerReputation(p) < 0 ? SoundEvents.VILLAGER_AMBIENT : SoundEvents.VILLAGER_YES, 1, 1);
            ((ServerLevel) v.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + 1.6, v.getZ(), 4, 0.3, 0.3, 0.3, 0);
        } else if (!p.isShiftKeyDown() && name <= HATED && !p.isCreative()) {
            v.playSound(SoundEvents.VILLAGER_NO, 1, 1);
            p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of("{-They won't trade with you.} **Sneak** and give **emeralds** to make up for it."));
        } else return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
    }
    /** One emerald forgives a blow, or a fifth of a murder. */
    static void amends(Villager v, UUID who) {
        var known = v.getGossips().getGossipEntries().get(who);
        if (known == null) return;
        if (known.getInt(GossipType.MINOR_NEGATIVE) > 0) v.getGossips().remove(who, GossipType.MINOR_NEGATIVE, 25);
        if (known.getInt(GossipType.MAJOR_NEGATIVE) > 0) v.getGossips().remove(who, GossipType.MAJOR_NEGATIVE, 5);
    }

    /** They remember who killed the monster that was after them. */
    private static void rescued(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof Mob m) || !(m instanceof Enemy) || !(e.getSource().getEntity() instanceof ServerPlayer p) || !(m.level() instanceof ServerLevel w)) return;
        boolean hunting = m.getTarget() instanceof AbstractVillager;
        for (var v : w.getEntitiesOfClass(Villager.class, m.getBoundingBox().inflate(EARSHOT), LivingEntity::isAlive))
            if (hunting || Instincts.afraid(v) || v.getBrain().getMemory(MemoryModuleType.NEAREST_HOSTILE).orElse(null) == m) thank(w, v, p.getUUID());
    }
    static void thank(ServerLevel w, Villager v, UUID who) {
        v.getGossips().add(who, GossipType.MINOR_POSITIVE, 5);
        w.sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + 1.6, v.getZ(), 3, 0.3, 0.3, 0.3, 0);
    }
}
