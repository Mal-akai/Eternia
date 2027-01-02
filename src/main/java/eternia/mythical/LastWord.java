package eternia.mythical;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import eternia.power.Vfx;

/** The Last Word, Encore's heart: for ten seconds after using it, dying does not take. A duel still ends as duels do. */
final class LastWord {
    private LastWord() {}
    static final int WINDOW = 200, WAIT = 12000;
    private static final float BURST = 20;
    private static final Map<UUID, Long> READY = new ConcurrentHashMap<>();

    /** After whatever ends a duel, before anything that counts the dead. */
    static void install() { NeoForge.EVENT_BUS.addListener(EventPriority.LOW, LastWord::death); }
    static void ready(ServerPlayer p) {
        READY.put(p.getUUID(), p.level().getGameTime() + WINDOW);
        p.sendSystemMessage(Emphasis.CHAT.of("{+Death will not take} for the next **10 seconds**."), true);
        SpellFx.spawn(p.level(), p.position().add(0, 1, 0), SpellFx.SPHERE, Encore.GOLD, 1.4f, 24, null, 0, Vfx.Theme.LIGHT);
        p.level().playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, .8f, .7f);
    }
    private static void death(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !READY.containsKey(p.getUUID()) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (READY.remove(p.getUUID()) < p.level().getGameTime()) return;
        e.setCanceled(true); p.setHealth(p.getMaxHealth() / 2); p.clearFire(); p.damageCooldownTime = 30;
        ServerLevel w = p.level(); SpellFx.spawn(w, p.position(), SpellFx.PILLAR, Encore.GOLD, 1.6f, 24, null, 24, Vfx.Theme.FIRE); SpellFx.spawn(w, p.position(), SpellFx.RING, Encore.STAGE, 6, 16, null, 0, Vfx.Theme.FIRE);
        w.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1, 1.8f);
        for (LivingEntity f : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5), f -> f != p && MythicalBeast.fair(f) && !f.isAlliedTo(p) && !(f instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOwnedBy(p)) && !(f instanceof Player o && !p.canHarmPlayer(o)))) {
            var burn = w.damageSources().indirectMagic(p, p); Hit.of(burn).element(Element.FIRE);
            if (f.hurtServer(w, burn, eternia.progress.Might.later(p, f, BURST))) MythicalBeast.fling(f, p.position(), 1.2, .4);
        }
    }
}
