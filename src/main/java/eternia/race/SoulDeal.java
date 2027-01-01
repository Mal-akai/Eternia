package eternia.race;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Soul deals: a gift that lasts until the signer dies, and then the soul is collected. Players are asked and can say no.
 * Villagers haggle with a saving throw; a villager who signs gives the demon better prices for the rest of its life.
 */
final class SoulDeal {
    private SoulDeal() {}
    enum Gift {
        VIGOR("{+3 more hearts}"), MIGHT("{+2 more damage}"), HASTE("{+15% more speed}");
        final String text;
        Gift(String text) { this.text = text; }
    }
    /** Signer's journal: which gift, and whose. Demon's journal: the gift on offer. */
    static final String SIGNED = "soulDeal", HOLDER = "soulDealWith", OFFERS = "soulDealOffer";
    private static final String SOLD = "eternia_soul_sold";
    static final int COLLECT = 500, VILLAGER = 150;

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> { if (!e.isCanceled()) collect(e.getEntity()); });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) settle(p); });
    }

    static Gift gift(ServerPlayer p) {
        String s = PlayerPoints.journal(p).getStringOr(SIGNED, "");
        for (var g : Gift.values()) if (g.name().equals(s)) return g;
        return null;
    }
    private static Gift offer(ServerPlayer p) { return Gift.values()[Math.floorMod(PlayerPoints.journal(p).getIntOr(OFFERS, 0), Gift.values().length)]; }

    static boolean cast(ServerPlayer p) {
        if (p.isShiftKeyDown()) {
            PlayerPoints.journal(p).putInt(OFFERS, offer(p).ordinal() + 1);
            PlayerPoints.save(p);
            return Demon.refuse(p, "You now offer " + offer(p).text + ".");
        }
        var t = eternia.progress.Abilities.aimed(p, 8);
        if (t instanceof Villager v) return haggle(p, v);
        if (!(t instanceof ServerPlayer o)) return Demon.refuse(p, "**Look at a player or villager.** Sneak to change your offer.");
        if (gift(o) != null) return Demon.refuse(p, "{-That soul is already promised.}");
        var g = offer(p);
        Consent.ask(p, o, "**I offer you a soul deal.** You get " + g.text + " **until you die**.\n{-When you die, I take all your Tao.}", by -> {
            if (gift(o) == null && Demon.is(by)) sign(by, o, g);
        });
        return true;
    }

    static void sign(ServerPlayer by, ServerPlayer o, Gift g) {
        var j = PlayerPoints.journal(o);
        j.putString(SIGNED, g.name());
        j.putString(HOLDER, by.getStringUUID());
        PlayerPoints.save(o);
        Physiology.passives(o, Physiology.race(o));
        DemonArts.show(o, ParticleTypes.SOUL_FIRE_FLAME, 30, SoundEvents.BOOK_PAGE_TURN, .6f);
        Voice.SOUL.say("Signed", g.text + " until you die. The ink is still warm.").from("The contract").to(o);
        Voice.SOUL.say(o.getScoreboardName() + " signed", "{+Their soul is yours when they die.}").from("The contract").to(by);
    }

    private static boolean haggle(ServerPlayer p, Villager v) {
        if (v.isBaby()) return Demon.refuse(p, "{-Even demons have standards.}");
        if (v.entityTags().contains(SOLD)) return Demon.refuse(p, "{-That soul is already sold.}");
        if (Demon.resists(p, v, false)) return true;
        v.addTag(SOLD);
        v.getPersistentData().putString(HOLDER, p.getStringUUID());
        v.getGossips().add(p.getUUID(), GossipType.MAJOR_POSITIVE, 20);
        v.heal(v.getMaxHealth());
        Demon.feed(p, VILLAGER * share(p));
        DemonArts.show(v, ParticleTypes.SOUL_FIRE_FLAME, 20, SoundEvents.VILLAGER_YES, .7f);
        Voice.SOUL.say("The villager signs", "{+Better prices for you}, and {+" + VILLAGER * share(p) + " essence}. They didn't read it.").from("The contract").to(p);
        return true;
    }

    private static void collect(LivingEntity dead) {
        var server = dead.level().getServer();
        if (server == null) return;
        if (dead instanceof ServerPlayer o && gift(o) != null) {
            var j = PlayerPoints.journal(o);
            String holder = j.getStringOr(HOLDER, "");
            j.remove(SIGNED); j.remove(HOLDER);
            PlayerPoints.save(o);
            int tao = eternia.life.Souls.of(o).drain(Integer.MAX_VALUE / 4);
            Voice.SOUL.say("Time to pay", "{-Your soul deal is collected.} All your Tao is gone, and the gift with it.").from("The contract").to(o);
            pay(server, holder, COLLECT + tao, o.getScoreboardName());
        } else if (dead instanceof Villager v && v.entityTags().contains(SOLD)) pay(server, v.getPersistentData().getStringOr(HOLDER, ""), VILLAGER, "a villager");
    }
    /** A Devil reads the small print: double. */
    private static int share(ServerPlayer p) { return Demon.kind(p) == DemonKind.DEVIL ? 2 : 1; }
    private static void pay(MinecraftServer server, String holder, int essence, String who) {
        if (holder.isEmpty()) return;
        for (var p : server.getPlayerList().getPlayers()) if (p.getStringUUID().equals(holder)) {
            if (Demon.is(p)) paid(p, essence, "the soul of **" + who + "**");
            return;
        }
        Owed.of(server).add(holder, essence);   // away: it waits for them
    }
    private static void paid(ServerPlayer p, int essence, String what) {
        essence *= share(p);
        Demon.feed(p, essence);
        PlayerPoints.restoreMana(p, PlayerPoints.manaMax(p));
        Voice.SOUL.say("A debt is settled", "You collect " + what + ": {+" + essence + " essence and full Mana}.").from("The contract").to(p);
    }
    /** Whoever signed and died while the demon was away. */
    static void settle(ServerPlayer p) {
        if (!Demon.is(p)) return;
        int essence = Owed.of(p.level().getServer()).take(p.getStringUUID());
        if (essence > 0) paid(p, essence, "the **souls** that came due while you were away");
    }

    /** Essence that waits for demons who are not here, by player id. */
    static final class Owed extends SavedData {
        private static final SavedDataType<Owed> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "souls_owed"), Owed::new,
            CompoundTag.CODEC.xmap(Owed::new, o -> o.debts.copy()), null);
        private final CompoundTag debts;
        private Owed() { this(new CompoundTag()); }
        private Owed(CompoundTag debts) { this.debts = debts.copy(); }
        static Owed of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }
        void add(String holder, int essence) { debts.putInt(holder, (int) Math.min(1_000_000L, debts.getIntOr(holder, 0) + (long) essence)); setDirty(); }
        int take(String holder) { int n = debts.getIntOr(holder, 0); if (n > 0) { debts.remove(holder); setDirty(); } return n; }
    }
}
