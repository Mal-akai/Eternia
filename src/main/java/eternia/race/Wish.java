package eternia.race;

import eternia.text.Voice;
import net.minecraft.server.level.ServerPlayer;

/**
 * Humanity's Wish (CANON, GOD/Noxys): every human gets one extra random skill, of random rarity and category, that
 * benefits them. Dark's wish for a fun, goofy world means some of them are silly. The pool is the "wish_" skills in
 * race_skills.json. Every new soul rolls
 * its own, and it stays with them through a race reroll.
 * PROVISIONAL: the pool and the rarity odds are first versions.
 */
public final class Wish {
    private Wish() {}

    /** id, rarity, weight. */
    record Entry(String id, String rarity, int weight) {}
    static final Entry[] POOL = {
        new Entry("wish_quick_getaway", "Rare", 8), new Entry("wish_pocket_lantern", "Rare", 8), new Entry("wish_second_wind", "Rare", 8),
        new Entry("wish_featherfall", "Rare", 8), new Entry("wish_hop_scotch", "Rare", 8), new Entry("wish_mighty_sneeze", "Rare", 7),
        new Entry("wish_hold_my_breath", "Rare", 8), new Entry("wish_spicy", "Rare", 7), new Entry("wish_dad_joke", "Rare", 6),
        new Entry("wish_lucky_day", "Epic", 5), new Entry("wish_otter_mode", "Epic", 5), new Entry("wish_hasty_hands", "Epic", 5),
        new Entry("wish_power_nap", "Epic", 5), new Entry("wish_magnet_hands", "Epic", 5), new Entry("wish_stink_cloud", "Epic", 4),
        new Entry("wish_glow_up", "Epic", 4), new Entry("wish_leap_of_faith", "Epic", 4), new Entry("wish_hype_man", "Epic", 4),
        new Entry("wish_battle_cry", "Unique", 3), new Entry("wish_group_hug", "Unique", 3), new Entry("wish_blink_step", "Unique", 3),
        new Entry("wish_fire_fingers", "Unique", 3), new Entry("wish_frost_breath", "Unique", 3), new Entry("wish_fresh_start", "Unique", 3),
        new Entry("wish_bulk_up", "Legendary", 1), new Entry("wish_sprint_burst", "Legendary", 1)
    };

    public static Entry pick(long seed) {
        int total = 0; for (Entry e : POOL) total += e.weight;
        int r = (int) Math.floorMod(seed * 0x9E3779B97F4A7C15L ^ (seed >>> 31), (long) total);
        for (Entry e : POOL) { r -= e.weight; if (r < 0) return e; }
        return POOL[0];
    }

    static void grant(ServerPlayer p) {
        var j = eternia.artisans.PlayerPoints.journal(p);
        if (!j.getStringOr("wishSkill", "").isEmpty()) return;
        Entry e = pick(p.getRandom().nextLong());   // was seeded by the account: every character of a player got the same wish
        j.putString("wishSkill", e.id);
        eternia.artisans.PlayerPoints.save(p);
        eternia.artisans.PlayerPoints.learn(p, e.id);
        eternia.progress.Progress.autoSlot(p, e.id);
        String name = e.id.substring(5).replace('_', ' ');
        Voice.SYSTEMUS.say("Humanity's Wish is heard", "A **" + e.rarity + "** bonus skill: {+" + Character.toUpperCase(name.charAt(0)) + name.substring(1) + "}. Only **humankind** gets one, and nobody chooses it.").to(p);
    }

    public static String test() {
        int[] seen = new int[POOL.length];
        for (long s = 0; s < 20000; s++) { Entry e = pick(s); for (int i = 0; i < POOL.length; i++) if (POOL[i] == e) seen[i]++; }
        int legendary = seen[POOL.length - 1] + seen[POOL.length - 2], rare = 0;
        for (int i = 0; i < 9; i++) rare += seen[i];
        return "wish: " + POOL.length + " skills, " + rare / 200 + "% rare, " + legendary * 100 / 20000.0 + "% legendary";
    }
}
