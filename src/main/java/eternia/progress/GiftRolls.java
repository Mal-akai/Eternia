package eternia.progress;

import eternia.artisans.PlayerPoints;
import eternia.artisans.PlayerWord;
import eternia.mythic.Mythic;
import eternia.progress.Packages.Offer;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;

/** A saved hand of three. Drawing never commits the Word or teaches a skill. */
public final class GiftRolls {
    private GiftRolls() {}
    public static final int SIZE = 3;

    public static boolean fixed(ServerPlayer p) {
        return PlayerWord.stage(p) > 0 || eternia.word.Words.known(p);
    }

    public static boolean legal(ServerPlayer p, Offer o) {
        if (o == null) return false;
        if (o.mythic() != null) return o.mythic() != Mythic.held(p);
        String word = o.pack().word();
        return fixed(p) ? word.equals(PlayerWord.key(p))
            : PlayerWord.rollable(word) && !PlayerWord.takenByOthers(p).contains(word);
    }

    public static List<Offer> saved(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        var result = new ArrayList<Offer>();
        if (j.getIntOr("offerRoll", 0) != j.getIntOr("creationRerolls", 0) + 1) return result;
        for (String key : List.of("offer", "offer2", "offer3")) {
            var o = Packages.resolve(j.getStringOr(key, ""));
            if (legal(p, o) && !result.contains(o)) result.add(o);
        }
        return result;
    }

    public static List<Offer> current(ServerPlayer p) {
        var hand = saved(p);
        if (hand.size() == SIZE || (!eternia.creation.Creation.pending(p) && !PlayerPoints.journal(p).contains("offer"))) return hand;
        int price = PlayerPoints.journal(p).getIntOr("offerPrice", 0);
        var full = draw(p, price, hand);
        if (full.size() > hand.size()) save(p, full, price);
        return full;
    }

    public static void clear(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        for (String key : List.of("offer","offer2","offer3","offerRoll","offerPrice")) j.remove(key);
    }

    public static void save(ServerPlayer p, List<Offer> hand, int price) {
        var j = PlayerPoints.journal(p);
        clear(p);
        for (int i = 0; i < hand.size(); i++) j.putString(i == 0 ? "offer" : "offer" + (i+1), hand.get(i).id());
        j.putInt("offerRoll", j.getIntOr("creationRerolls", 0) + 1);
        j.putInt("offerPrice", price);
        PlayerPoints.save(p);
    }

    private static PowerRarity chance(ServerPlayer p, int price) {
        int value = p.getRandom().nextInt(100) + 1;
        if (price == 6) value = Math.max(value, 1 + p.getRandom().nextInt(100));
        if (price == 10) return value <= 15 ? PowerRarity.TRANSCENDENT : PowerRarity.MYTHIC;
        return BirthOdds.on(value);
    }

    public static List<Offer> draw(ServerPlayer p, int price, List<Offer> keep) {
        var out = new ArrayList<>(keep);
        var exclude = new HashSet<String>();
        for (Offer o : saved(p)) exclude.add(o.id());
        var j = PlayerPoints.journal(p);
        exclude.add(j.getStringOr("package", ""));
        var taken = PlayerWord.takenByOthers(p);
        String word = PlayerWord.key(p);
        boolean fixed = fixed(p);
        var pool = new EnumMap<PowerRarity, List<Offer>>(PowerRarity.class);
        for (var pk : Packages.ALL.values()) {
            if (pk.rarity() == null || !Packages.usable(pk) || Packages.SKILLS.contains(pk.id()) || exclude.contains(pk.id())) continue;
            if (fixed ? !word.equals(pk.word()) : taken.contains(pk.word()) || !PlayerWord.rollable(pk.word())) continue;
            var tier = pk.rarity().rarity();
            if (price == 10 && tier.ordinal() < PowerRarity.MYTHIC.ordinal()) continue;
            pool.computeIfAbsent(tier, k -> new ArrayList<>()).add(new Offer(pk, null));
        }
        for (var m : Mythic.ALL.values()) if (m != Mythic.held(p) && !exclude.contains(m.id()))
            pool.computeIfAbsent(PowerRarity.MYTHIC, k -> new ArrayList<>()).add(new Offer(null, m));
        while (out.size() < SIZE && !pool.isEmpty()) {
            var tier = BirthOdds.settle(chance(p, price), pool.keySet());
            var candidates = pool.get(tier);
            out.add(candidates.remove(p.getRandom().nextInt(candidates.size())));
            if (candidates.isEmpty()) pool.remove(tier);
        }
        return out;
    }

    public static void align(ServerPlayer p, Offer offer) {
        if (!fixed(p) && offer.pack() != null) PlayerWord.become(p, offer.pack().word());
    }

    public static void replace(ServerPlayer p, Offer next) {
        var j = PlayerPoints.journal(p);
        align(p, next);
        var old = new HashSet<>(Packages.skills(p));
        old.addAll(Mythic.skills(p));
        old.add(j.getStringOr("gift", ""));
        old.remove("");
        j.remove("package");
        j.remove("packageMastery");
        j.remove("abilityForm");
        if (next.pack() != null) Packages.choose(p, next.pack());
        j.putString("gift", next.first());
        clear(p);
        PlayerPoints.save(p);
        if (Mythic.held(p) != null || next.mythic() != null) Mythic.grant(p, next.mythic());
        old.removeAll(Progress.owned(p));
        var slots = new ArrayList<>(p.getData(Progress.SLOTTED));
        slots.replaceAll(key -> old.contains(key) ? "" : key);
        p.setData(Progress.SLOTTED, slots);
        Progress.autoSlot(p, next.first());
        Progress.sync(p);
    }
}
