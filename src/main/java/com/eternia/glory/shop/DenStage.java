package com.eternia.glory.shop;

import eternia.dragonkind.InfernoDragon;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The real creatures that act in the Den. They exist only on the page, never in the world. */
final class DenStage {
    private record Role(String name, Supplier<? extends EntityType<?>> type) {}
    private static final Role[] CAST = {
        new Role("Goldie", eternia.fun.Fun.GOLDIE), new Role("Hopscotch", eternia.creature.Creatures.BEASTS.get("stonehare")),
        new Role("Sticky Paws", eternia.creature.Creatures.BEASTS.get("dust_jackal")), new Role("Gary", eternia.creature.Creatures.BEASTS.get("cinder_slug")),
        new Role("The House", eternia.boss.Bosses.RENTFREE)};
    private final LivingEntity[] racers = new LivingEntity[CAST.length];
    private InfernoDragon dragon;

    static String name(int i) { return CAST[i].name; }

    private void ready() {
        var level = Minecraft.getInstance().level;
        if (dragon != null || level == null) return;
        for (int i = 0; i < racers.length; i++) racers[i] = CAST[i].type.get().create(level, EntitySpawnReason.LOAD) instanceof LivingEntity e ? e : null;
        dragon = InfernoDragon.actor(level);
        // Drawing asks for an id; these can never meet one the server gives out.
        for (int i = 0; i < racers.length; i++) if (racers[i] != null) racers[i].setId(-7000 - i);
        dragon.setId(-7000 - racers.length);
    }

    void tick(boolean running, boolean awake) {
        ready();
        for (var e : racers) if (e != null) {
            e.tickCount++;
            // Their own animation looks at how far they moved since the last tick.
            e.xo = e.getX() - (running ? .12 : 0);
            e.walkAnimation.update(running ? 1 : 0, .4f, 1);
        }
        if (dragon != null) dragon.act(awake);
    }

    /** Side view, running to the right, feet on {@code floor}. */
    void racer(GuiGraphicsExtractor g, int i, int cx, int floor, int tall) {
        var e = racers[i];
        if (e != null) draw(g, e, cx, floor, tall / Math.max(.4f, Math.max(e.getBbHeight(), e.getBbWidth() * .8f)), 90, tall + 6);
    }

    void dragon(GuiGraphicsExtractor g, int cx, int floor, float size) { if (dragon != null) draw(g, dragon, cx, floor, size, 52, 100); }

    private static void draw(GuiGraphicsExtractor g, LivingEntity e, int cx, int floor, float size, float turn, int reach) {
        var state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e).createRenderState(e, 1);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        var tilt = new Quaternionf().rotateX((float) Math.toRadians(-8));
        var rotation = new Quaternionf().rotateZ((float) Math.PI).mul(tilt).rotateY((float) Math.toRadians(180 - turn));
        // The box is centred on the feet, so nothing depends on how tall a creature says it is.
        g.entity(state, size, new Vector3f(), rotation, tilt, cx - reach * 2, floor - reach, cx + reach * 2, floor + reach);
    }
}
