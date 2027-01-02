package eternia.folk.client;

import eternia.folk.Being;
import eternia.folk.Look;
import eternia.folk.Relatives;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;

/** Minecraft's own villagers, drawn as the people they are: see {@link Being}. */
class VillagerPerson<T extends Mob> extends PersonRenderer<T> {
    /** How big a child is next to a grown-up, and from how close a name is read. */
    private static final float CHILD = .56f;
    private static final double NAMED = 6 * 6;
    VillagerPerson(EntityRendererProvider.Context c) { super(c); }

    int look(T v, Being b) { return v instanceof Villager w ? Being.dressed(b.look(), w.getVillagerData(), v.isBaby()) : b.look(); }

    @Override public void extractRenderState(T v, CitizenModel.State s, float dt) {
        super.extractRenderState(v, s, dt);
        var b = Being.seen(v);
        int look = look(v, b); s.look = Look.of(look); s.packed = look & 0xffffffffL | (long) b.genes() << 32; s.id = v.getId(); s.marks = b.marks();
        s.act = eternia.folk.Citizen.STAND; s.child = v.isBaby(); s.isDiscrete = true;
        if (v.isBaby()) { s.isBaby = false; s.scale *= CHILD; }
        if (v.isSleeping()) { s.packed |= Wardrobe.ASLEEP; s.rightHandItemState.clear(); s.leftHandItemState.clear(); }
        s.no = v instanceof AbstractVillager a && a.getUnhappyCounter() > 0;
        if (Minecraft.getInstance().gui.screen() instanceof TalkScreen) s.nameTag = null;
        else if (v instanceof Villager w && !v.hasCustomName() && s.distanceToCameraSq < NAMED && Minecraft.getInstance().crosshairPickEntity == v && !b.nobody()) {
            s.nameTag = Component.literal(Relatives.called(w)); s.nameTagAttachment = v.getAttachments().getNullable(net.minecraft.world.entity.EntityAttachment.NAME_TAG, 0, v.getYRot(dt));
        }
    }

    /** Somebody who is always on the road. */
    static final class Trader extends VillagerPerson<WanderingTrader> {
        Trader(EntityRendererProvider.Context c) { super(c); }
        @Override int look(WanderingTrader v, Being b) { var l = Look.of(b.look()); return new Look(l.skin(), l.hair(), l.colour(), l.eyes(), l.beard(), Look.suit("roadcoat"), 2, l.ears(), 0).pack(); }
    }

    /** What is left of a villager: the same face, green, and the same clothes, which have seen better days. */
    static final class Undead extends VillagerPerson<ZombieVillager> {
        Undead(EntityRendererProvider.Context c) {
            super(c);
            addLayer(new HumanoidArmorLayer<>(this, ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, c.getModelSet(), HumanoidModel<CitizenModel.State>::new), ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, c.getModelSet(), HumanoidModel<CitizenModel.State>::new), c.getEquipmentRenderer()));
        }
        @Override int look(ZombieVillager v, Being b) { return Being.dressed(b.look(), v.getVillagerData(), v.isBaby()); }
        @Override public void extractRenderState(ZombieVillager v, CitizenModel.State s, float dt) {
            super.extractRenderState(v, s, dt);
            s.packed |= Wardrobe.UNDEAD; s.undead = true; s.angry = v.isAggressive(); s.shaking = v.isConverting();
        }
        @Override protected boolean isShaking(CitizenModel.State s) { return super.isShaking(s) || s.shaking; }
    }
}
