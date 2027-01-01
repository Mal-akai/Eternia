package eternia.magic;

import eternia.text.Voice;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Lesser and Greater Colonoscopy (GOD/Noxys, 26 Dec 2026), the first Magik. All slapstick: the patient yelps and hops,
 * and the caster reads the results. Damage and throws are ordinary steps in spells.json; this is the examination.
 * Each patient gets a d20: a 1 puts the caster off their food, 11 or more finds something they swallowed.
 */
public final class Colonoscopy {
    private Colonoscopy() {}
    static final int FINDS = 11;
    /** One find per patient a day, so nobody farms a cow. */
    private static final String KEY = "eternia_checkup";
    private static final long DAY = 24000;

    private record Find(Item item, String name) {}
    private static final List<Find> SWALLOWED = List.of(
        new Find(Items.LEATHER_BOOTS, "Someone's Missing Boot"), new Find(Items.TRIPWIRE_HOOK, "House Keys"),
        new Find(Items.GOLD_NUGGET, "Swallowed Gold Tooth"), new Find(Items.POISONOUS_POTATO, "Last Tuesday's Potato"),
        new Find(Items.BONE, "Bone (Not Theirs)"), new Find(Items.CLOCK, "Still-Ticking Clock"),
        new Find(Items.BREAD, "Suspiciously Fresh Bread"), new Find(Items.SPYGLASS, "The Last Doctor's Spyglass"),
        new Find(Items.STRING, "Quite a Lot of String"), new Find(Items.EMERALD, "Unpaid Bill"));

    /** Greater also flushes every good effect out of the patients. */
    public static void examine(ServerPlayer p, List<LivingEntity> targets, boolean greater) {
        var level = (ServerLevel) p.level();
        int seen = 0, flushed = 0, found = 0;
        boolean sick = false;
        String last = "";
        for (var e : targets) {
            if (!e.isAlive() || p.isAlliedTo(e) || e instanceof ServerPlayer o && !p.canHarmPlayer(o)) continue;
            seen++;
            if (greater) flushed += flush(e);
            int roll = 1 + p.getRandom().nextInt(20);
            sick |= roll == 1;
            var find = roll >= FINDS ? find(e, level) : null;
            if (find != null) { found++; e.spawnAtLocation(level, find); }
            last = "**" + e.getName().getString() + "**: " + Math.round(e.getHealth()) + "/" + Math.round(e.getMaxHealth()) + " health, " + e.getArmorValue() + " armour"
                + (find != null ? "  {+Found: " + find.getHoverName().getString() + "}" : "");
            level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + .3, e.getZ(), 6, .2, .1, .2, .03);
            level.playSound(null, e.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, .7f, 1.7f);
        }
        if (seen == 0) return;
        if (sick) p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 0));
        String report = seen == 1 && !greater ? last : seen + (seen == 1 ? " patient" : " patients") + (greater ? ", {+" + flushed + (flushed == 1 ? " effect" : " effects") + " flushed}" : "") + ", {+" + found + (found == 1 ? " thing" : " things") + " found}";
        // In chat: a skill that levels up writes over the line above the hotbar.
        Voice.SYSTEMUS.say("I have looked. I wish I hadn't", report + (sick ? "  {-You lost your appetite}" : "")).to(p);
    }

    /** Good effects without an end belong to what a creature is, so they stay. */
    private static int flush(LivingEntity e) {
        var good = e.getActiveEffects().stream().filter(i -> i.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL && !i.isInfiniteDuration())
            .map(MobEffectInstance::getEffect).toList();
        int n = 0;
        for (var effect : good) if (e.removeEffect(effect)) n++;
        return n;
    }

    /** Something swallowed, or null if this patient was already checked today. */
    private static ItemStack find(LivingEntity e, ServerLevel level) {
        var data = e.getPersistentData();
        if (e instanceof Player) {   // kept on death, or friends could farm each other
            var kept = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
            data.put(Player.PERSISTED_NBT_TAG, kept);
            data = kept;
        }
        long now = level.getGameTime();
        if (data.contains(KEY) && now - data.getLongOr(KEY, 0) < DAY) return null;
        data.putLong(KEY, now);
        var pick = SWALLOWED.get(level.getRandom().nextInt(SWALLOWED.size()));
        var stack = new ItemStack(pick.item());
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(pick.name()));
        return stack;
    }
}
