package eternia.magic;

import eternia.artisans.PlayerPoints;
import eternia.power.Status;
import eternia.progress.Abilities;
import eternia.progress.Progress;
import eternia.progress.Skills;
import java.util.ArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;

/** Launch test: every spell has a scroll and a price, and both colonoscopies do what their scrolls say. */
public final class SpellTest {
    private SpellTest() {}

    private static void pair(ServerPlayer p, ArrayList<Husk> out) {
        for (int i = 0; i < 2; i++) {
            var h = (Husk) EntityTypes.HUSK.create(p.level(), EntitySpawnReason.COMMAND);
            h.setNoAi(true); h.snapTo(p.getX() + i * 2, p.getY(), p.getZ() + 4, 180, 0);
            p.level().addFreshEntity(h); out.add(h);
        }
    }

    public static String test(ServerPlayer p) {
        var bad = new ArrayList<String>();
        int spells = 0;
        for (var a : Abilities.ALL.values()) {
            var magic = Magic.of(a.id());
            if (magic == null) continue;
            spells++;
            if (!Skills.universal().contains(a.id())) bad.add(a.id() + " has no scroll");
            if (magic.minimum(a.id()) < a.cost()) bad.add("unpayable minimum " + a.id());
            for (int flags = 0; flags < 4; flags++) {
                boolean dragon = (flags & 1) != 0, demon = (flags & 2) != 0;
                int min = magic.minimum(a.id());
                boolean allowed = (magic != Magic.DRACONIC || dragon) && (magic != Magic.DEMONIC || demon);
                if ((magic.refusal(min, min, dragon, demon) == null) != allowed
                    || magic.refusal(min - 1, min, dragon, demon) == null) bad.add("access " + a.id());
            }
        }
        for (var school : Magic.values())
            if (Abilities.ALL.keySet().stream().noneMatch(id -> Magic.of(id) == school)) bad.add("empty " + school);
        var level = p.level();
        float yaw = p.getYRot(), pitch = p.getXRot();
        var home = p.position();
        p.teleportTo(home.x, 300, home.z);   // open sky, so nothing blocks the view
        p.setYRot(0); p.setXRot(0);
        var husk = new ArrayList<Husk>();
        try {
            pair(p, husk);
            var one = husk.get(0); var two = husk.get(1);
            int found = 0;
            for (int i = 0; i < 40; i++) {   // all in one tick, so only the first can hurt
                one.setHealth(one.getMaxHealth()); one.setDeltaMovement(0, 0, 0);
                Abilities.ALL.get("spell_lesser_colonoscopy").cast().apply(p);
                if (i == 0 && one.getHealth() >= one.getMaxHealth()) bad.add("lesser did no damage");
                if (one.getDeltaMovement().y < .2) bad.add("lesser did not make it hop");
                if (!bad.isEmpty()) break;
            }
            if (two.getHealth() < two.getMaxHealth()) bad.add("lesser hit a bystander");
            for (var drop : level.getEntitiesOfClass(ItemEntity.class, one.getBoundingBox().inflate(3))) { found++; drop.discard(); }
            if (found != 1) bad.add("40 checkups in a day found " + found + " things, not 1");

            // Exercise all thirteen additional spell definitions through their real cast handlers.
            for (String id : new String[]{"spell_dreadful_manners", "spell_infernal_itch", "spell_power_word_trip", "spell_emotional_damage", "spell_curse_of_the_squeaky_boots", "spell_infernal_sanctuary", "spell_borrowed_breath", "spell_a_favour_from_below", "spell_hex_of_heavy_pockets", "spell_blessing_of_the_bold", "spell_pocket_lighthouse", "spell_verdant_bulwark", "spell_wingbeat"}) {
                for (var old : husk) old.discard();
                husk.clear(); pair(p, husk);
                var skill = Abilities.ALL.get(id);
                if (skill == null) { bad.add("missing " + id); continue; }
                try { skill.cast().apply(p); } catch (RuntimeException failure) { bad.add(id + " threw " + failure); }
            }

            // Two new ones: a creature that was just hurt shrugs off part of the next blow.
            for (var h : husk) h.discard();
            husk.clear(); pair(p, husk);
            for (var h : husk) {
                h.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 2000)); h.addEffect(new MobEffectInstance(Status.STEADFAST, 2000));
            }
            Abilities.ALL.get("spell_greater_colonoscopy").cast().apply(p);
            for (var h : husk) {
                if (h.hasEffect(MobEffects.STRENGTH) || h.hasEffect(Status.STEADFAST)) bad.add("greater left a good effect");
                if (!h.hasEffect(MobEffects.SLOWNESS)) bad.add("greater did not slow");
                if (h.getHealth() > h.getMaxHealth() - 4) bad.add("greater did too little damage: " + h.getHealth());
            }
            for (var drop : level.getEntitiesOfClass(ItemEntity.class, one.getBoundingBox().inflate(6))) drop.discard();
        } finally {
            for (var h : husk) h.discard();
            p.teleportTo(home.x, home.y, home.z);
            p.setYRot(yaw); p.setXRot(pitch); p.removeEffect(MobEffects.HUNGER);
        }
        // Leave them on the test player for the skills page.
        for (String id : new String[]{"spell_lesser_colonoscopy", "spell_greater_colonoscopy"}) PlayerPoints.learn(p, id);
        Progress.sync(p);
        return "spells " + (bad.isEmpty() ? "OK" : "FAILED " + bad) + ": " + spells + " spells checked";
    }
}
