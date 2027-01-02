package eternia.boss;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A boss of high level. It rests less between moves, and at half its health it stops being polite: new tricks, shorter warnings. */
abstract class Elder extends Boss {
    Elder(EntityType<? extends Boss> type, Level level) { super(type, level); }
    /** Whether the second half of the fight has begun. Clients know it too. */
    final boolean furious() { return (state() & 1) == 1; }
    /** What it says at half its health, in a few words. */
    protected abstract String fury();
    /** The second half begins. */
    protected void turned(ServerLevel w) { }
    @Override protected int rest() { return furious() ? 12 : 18; }
    @Override protected void restart(ServerLevel w) { state(0); }
    @Override protected void always(ServerLevel w) {
        if (furious() || getTarget() == null || now() != NONE || share() > .5f) return;
        state(state() | 1); wait = 20; shake(w, 3, spec().color); playSound(SoundEvents.RAVAGER_ROAR, 3, .6f);
        for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < SIGHT * SIGHT) { p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(fury()).withStyle(ChatFormatting.RED))); p.connection.send(new ClientboundSetTitleTextPacket(Component.empty())); }
        turned(w);
    }
}
