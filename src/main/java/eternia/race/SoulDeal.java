package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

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
        Consent.ask(p, o, "**" + p.getScoreboardName() + "** offers a **SOUL DEAL**.\nYou get " + g.text + " **until you die**.\n{-When you die, they take all your Tao.}", by -> {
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
        o.sendSystemMessage(Emphasis.CHAT.of("Signed. " + g.text + " until you die."));
        by.sendSystemMessage(Emphasis.CHAT.of("**" + o.getScoreboardName() + "** signed. {+Their soul is yours when they die.}"));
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
        p.sendSystemMessage(Emphasis.CHAT.of("The villager signs. {+Better prices for you}, and {+" + VILLAGER * share(p) + " essence}."));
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
            o.sendSystemMessage(Emphasis.CHAT.of("{-Your soul deal is collected.} All your Tao is gone, and the gift with it."));
            pay(server, holder, COLLECT + tao, o.getScoreboardName());
        } else if (dead instanceof Villager v && v.entityTags().contains(SOLD)) pay(server, v.getPersistentData().getStringOr(HOLDER, ""), VILLAGER, "a villager");
    }
    /** A Devil reads the small print: double. */
    private static int share(ServerPlayer p) { return Demon.kind(p) == DemonKind.DEVIL ? 2 : 1; }
    private static void pay(net.minecraft.server.MinecraftServer server, String holder, int essence, String who) {
        for (var p : server.getPlayerList().getPlayers()) if (p.getStringUUID().equals(holder) && Demon.is(p)) {
            essence *= share(p);
            Demon.feed(p, essence);
            PlayerPoints.restoreMana(p, PlayerPoints.manaMax(p));
            p.sendSystemMessage(Emphasis.CHAT.of("You collect the soul of **" + who + "**: {+" + essence + " essence and full Mana}."));
        }
    }
}
