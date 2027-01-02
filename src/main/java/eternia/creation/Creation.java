package eternia.creation;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.artisans.PlayerWord;
import eternia.progress.GiftRolls;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Character creation in the White Room (#34; Noxys, 20 Dec 2026). When Systemus is active, a new soul is held in the
 * White Room until it makes three wishes: race (Humankind, Demonkind or Dragonkind), power (one of three abilities of its hidden Word,
 * as a weaker Systemus gift paid with Stamina; the Word is not named), and past (a background: what the person spent
 * their life getting good at). Two rerolls (three rolls in all); each reroll gives a different hidden Word.
 * Everything is decided and saved on the server; the client only shows the choices.
 */
public final class Creation {
    private Creation() {}
    public static final int REROLLS = 2;
    /**
     * Backgrounds: plain jobs that choose what a player starts with (GOD/Noxys, 27 Dec 2026: "more straight forward like
     * adventurer warrior scholar stuff like that and it chooses your starting items"). Each has a few words on what it is
     * good at, the one stat rank it trained (Body index) with that rank spelled out, one skill scroll and a kit. PROVISIONAL kits.
     */
    public record Background(String id, String name, String good, String story, int stat, String bonus, String book, List<String> items) {}
    public static final List<Background> BACKGROUNDS = List.of(
        new Background("adventurer", "Adventurer", "Travels fast", "You never slept in the same place twice.", 0, "+5% speed, +0.5 dodge", "dash",
            List.of("minecraft:stone_sword", "minecraft:leather_boots", "minecraft:oak_boat", "minecraft:white_bed", "minecraft:compass", "minecraft:map", "minecraft:torch*24", "minecraft:cooked_beef*12")),
        new Background("warrior", "Warrior", "Hits hard", "You held the line when others ran.", 2, "+0.5 melee damage", "technique_driving_blow",
            List.of("minecraft:iron_sword", "minecraft:shield", "minecraft:leather_helmet", "minecraft:leather_chestplate", "minecraft:leather_leggings", "minecraft:leather_boots", "minecraft:bread*8")),
        new Background("guard", "Guard", "Takes hits", "Nothing got past your gate. Almost nothing.", 3, "+1 armor", "universal_braced_guard",
            List.of("minecraft:iron_chestplate", "minecraft:shield", "minecraft:stone_sword", "minecraft:lantern", "minecraft:bread*8")),
        new Background("hunter", "Hunter", "Fights from afar", "You ate what you caught, so you got good at catching.", 6, "+1 accuracy, +1% crit", "art_hamstring",
            List.of("minecraft:bow", "minecraft:arrow*48", "minecraft:stone_axe", "minecraft:leather_boots", "minecraft:cooked_beef*8")),
        new Background("rogue", "Rogue", "Strikes fast", "Locked doors were only ever a suggestion.", 7, "+0.08 attack speed", "art_backstep",
            List.of("minecraft:stone_sword", "minecraft:leather_boots", "minecraft:ender_pearl*3", "minecraft:ladder*16", "minecraft:bread*8")),
        new Background("scholar", "Scholar", "Senses magic", "You read about dragons. You had questions.", 6, "+1 accuracy, +1% crit", "magic_sense",
            List.of("eternia_artisans:magic_ink*2", "minecraft:writable_book", "minecraft:book*3", "minecraft:paper*16", "minecraft:lantern", "minecraft:bread*8")),
        new Background("blacksmith", "Blacksmith", "Mines and crafts", "You smelled of coal and nobody dared mention it.", 5, "+5% mining speed", "universal_patient_hands",
            List.of("minecraft:iron_pickaxe", "minecraft:stone_axe", "minecraft:crafting_table", "minecraft:furnace", "minecraft:iron_ingot*8", "minecraft:coal*16", "minecraft:bread*6")),
        new Background("farmer", "Farmer", "Never goes hungry", "Up before the sun, and harder to push over than the ox.", 4, "+5% knockback resistance", "art_meditate",
            List.of("minecraft:iron_hoe", "minecraft:water_bucket", "minecraft:wheat_seeds*16", "minecraft:carrot*8", "minecraft:potato*8", "minecraft:bone_meal*16", "minecraft:bread*12")));
    /** For anyone who can't learn their background's scroll yet, such as a halfling Scholar with almost no mana. */
    static final String SPARE_SCROLL = "art_meditate";

    /** One line of a kit, such as "minecraft:bread*8". Empty if the item doesn't exist. */
    static ItemStack stack(String spec) {
        String[] parts = spec.split("\\*");
        var item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(parts[0])).orElse(null);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
    }

    /** Launch test: every kit is real and fits its stacks, and every scroll can be learned from a scroll. */
    public static String smokeBackgrounds(ServerPlayer p) {
        var bad = new StringBuilder();
        if (BACKGROUNDS.stream().map(Background::id).distinct().count() != BACKGROUNDS.size()) bad.append(" same id twice");
        for (var b : BACKGROUNDS) {
            for (String spec : b.items()) {
                var s = stack(spec);
                if (s.isEmpty() || s.getCount() > s.getMaxStackSize()) bad.append(' ').append(b.id()).append(": ").append(spec);
            }
            if (!eternia.progress.Skills.universal().contains(b.book())) bad.append(' ').append(b.id()).append(": scroll ").append(b.book());
        }
        if (!eternia.progress.Skills.universal().contains(SPARE_SCROLL) || eternia.progress.Skills.requirement(p, SPARE_SCROLL) != null) bad.append(" spare scroll");
        String human = scroll(p, "magic_sense");
        if (!human.equals("magic_sense")) bad.append(" a human can't learn Magic Sense");
        var j = PlayerPoints.journal(p);
        String born = eternia.race.Birth.as(p);
        try {
            j.putString(eternia.race.Birth.AS, eternia.race.Birth.HALFLING);
            if (!scroll(p, "magic_sense").equals(SPARE_SCROLL)) bad.append(" a halfling gets a scroll it can't learn");
        } finally { j.putString(eternia.race.Birth.AS, born); }
        return bad.isEmpty() ? "backgrounds OK, " + BACKGROUNDS.size() : "backgrounds FAILED:" + bad;
    }

    /** The background's scroll, or the spare one if this player can't learn it. */
    private static String scroll(ServerPlayer p, String book) { return eternia.progress.Skills.requirement(p, book) == null ? book : SPARE_SCROLL; }

    private static final Set<UUID> OPEN = new HashSet<>();
    /** Players whose client said it is in control (arrival cutscene over). Others wait, at most a minute. */
    private static final Set<UUID> READY = new HashSet<>();

    public static void ready(ClientReady r, net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer p) READY.add(p.getUUID());
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && pending(p)) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
            TICKETS.remove(e.getEntity().getUUID()); OPEN.remove(e.getEntity().getUUID()); READY.remove(e.getEntity().getUUID()); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent event) ->
            event.getDispatcher().register(net.minecraft.commands.Commands.literal("gifts").executes(c -> {
                shop(c.getSource().getPlayerOrException()); return 1;
            })));
        WhiteRoom.register();
    }

    /** True while this player still has to make their wishes (only when Systemus is active). */
    public static boolean pending(ServerPlayer p) { return PlayerPoints.systemus(p) && !PlayerPoints.journal(p).getBooleanOr("created", false); }

    /** Begin a fresh incarnation at world spawn rather than returning to the old character's death site. */
    public static void rebirth(ServerPlayer p) {
        var id=p.getUUID(); OPEN.remove(id); READY.remove(id); TICKETS.remove(id);
        WhiteRoom.VISITORS.remove(id); WhiteRoom.resetVisit(p);
        var world=p.level().getServer().overworld();var spawn=world.getRespawnData().pos();
        p.teleportTo(world,spawn.getX()+.5,spawn.getY()+1,spawn.getZ()+.5,Set.of(),0,0,false);
        tick(p);
    }

    /**
     * Once a second: an uncreated soul is sent to the walkable White Room (the wishes open when it walks to the
     * figure). If the room cannot be reached, the wishes open once, in place. A made soul left in the room is sent back.
     * The wishes are opened once per visit, never re-sent on a timer (that reopened them after confirming).
     */
    public static void tick(ServerPlayer p) {
        if (!pending(p)) { if (WhiteRoom.in(p) && !WhiteRoom.VISITORS.contains(p.getUUID())) WhiteRoom.back(p); return; }
        if (WhiteRoom.in(p)) return;
        if (!WhiteRoom.send(p) && OPEN.add(p.getUUID())) {
            p.addEffect(new MobEffectInstance(eternia.power.Status.PARALYSIS, 40, 0, false, false));
            open(p);
        }
    }

    private record Ticket(int number, boolean creation, List<String> ids) {}
    private static final java.util.Map<UUID,Ticket> TICKETS = new java.util.HashMap<>();

    public static void shop(ServerPlayer p) {
        if (pending(p) || PlayerPoints.journal(p).getBooleanOr("created", false)) open(p);
        else Voice.SYSTEMUS.say("Not yet", "**Finish making your character first.** Then the gift exchange opens.").to(p);
    }

    public static void open(ServerPlayer p) { open(p, ""); }
    private static void open(ServerPlayer p, String notice) {
        boolean exchange = !pending(p);
        var names = new ArrayList<String>(); var desc = new ArrayList<String>();
        var shown = GiftRolls.current(p);
        if (notice.isEmpty() && PlayerPoints.journal(p).getBooleanOr("worldOrderReplacement", false))
            notice = "{+Your retired Time, Space or Reality gift can be replaced free of charge.}";
        for (var pk : shown) {
            names.add(pk.name() + "  •  " + pk.rarity());
            desc.add(pk.preview());
        }
        int ticket = p.getRandom().nextInt();
        TICKETS.put(p.getUUID(), new Ticket(ticket, !exchange, shown.stream().map(o -> o.id()).toList()));
        int coins = (int) Math.min(Integer.MAX_VALUE, com.eternia.glory.shop.Purse.total(p));
        PacketDistributor.sendToPlayer(p, new CreationOpen(names, desc, exchange ? 0 : rerollsLeft(p),
            exchange ? eternia.race.Demon.shown(p) : eternia.race.Birth.offered(p), coins, ticket, exchange, notice, eternia.progress.GiftTheme.line(shown),
            "demon:1:" + eternia.race.Demon.offered(p).id()));
    }

    static int rerollsLeft(ServerPlayer p) { return Math.max(0, REROLLS - PlayerPoints.journal(p).getIntOr("creationRerolls", 0)); }

    /** Dedicated launch-test player only. Check the actual wallet and saved offers. */
    public static String smokeRolls(ServerPlayer p) {
        var inv = p.getInventory();
        var before = inv.getItem(0);
        var second = inv.getItem(1);
        var coin = com.eternia.glory.GloryMod.GOD_COIN.get();
        var totals = new java.util.EnumMap<eternia.progress.PowerRarity,Integer>(eternia.progress.PowerRarity.class);
        for (var path : eternia.progress.Packages.ALL.values()) {
            if (!path.id().startsWith("path_") || !PlayerWord.rollable(path.word())) continue;
            for (var skill : path.skills()) if (!eternia.progress.Abilities.ALL.containsKey(skill.cast()))
                throw new IllegalStateException("Missing skill " + skill.cast());
            totals.merge(path.rarity().rarity(), 1, Integer::sum);
        }
        if (totals.size() != 6 || totals.values().stream().anyMatch(n -> n < 50))
            throw new IllegalStateException("Gift path counts " + totals);
        try {
            inv.setItem(0, new ItemStack(coin, 4));
            inv.setItem(1, new ItemStack(coin, 14));
            int free = rerollsLeft(p), left = 18;
            for (int cost : new int[]{2,6,10}) {
                if (!buy(p, cost).isEmpty()) throw new IllegalStateException("Purchase failed " + cost);
                var cards = GiftRolls.current(p);
                left -= cost;
                if (cards.stream().map(o -> o.id()).distinct().count() != 3 || !cards.equals(GiftRolls.current(p))
                        || free != rerollsLeft(p) || inv.getItem(0).getCount() + inv.getItem(1).getCount() != left)
                    throw new IllegalStateException("Gift purchase mismatch " + cost);
                if (cost == 10 && cards.stream().anyMatch(o -> !List.of("Mythic","Transcendent").contains(o.rarity())))
                    throw new IllegalStateException("Guaranteed gift below floor");
            }
            var hand = GiftRolls.saved(p);
            if (buy(p, -1).isEmpty() || buy(p, 2).isEmpty() || !hand.equals(GiftRolls.saved(p)))
                throw new IllegalStateException("Invalid purchase changed offers");
            var copy = PlayerPoints.journal(p).copy();
            var slots = new ArrayList<>(p.getData(eternia.progress.Progress.SLOTTED));
            var next = hand.stream().filter(o -> o.pack() != null).findFirst().orElse(hand.getFirst());
            try {
                GiftRolls.replace(p, next);
                if (!GiftRolls.saved(p).isEmpty() || !eternia.progress.Progress.owned(p).contains(next.first()))
                    throw new IllegalStateException("Gift replacement failed");
            } finally {
                var journal = PlayerPoints.journal(p);
                for (String key : List.copyOf(journal.keySet())) journal.remove(key);
                journal.merge(copy);
                p.setData(eternia.progress.Progress.SLOTTED, slots);
            }
            return "gift rolls OK " + totals + "; " + GiftRolls.test(p);
        } finally {
            inv.setItem(0, before); inv.setItem(1, second);
            GiftRolls.clear(p);
            PlayerPoints.save(p);
        }
    }

    static String buy(ServerPlayer p, int price) {
        if (price != 2 && price != 6 && price != 10) return "Unknown price.";
        if (PlayerPoints.journal(p).getBooleanOr("worldOrderReplacement", false)) return "Choose your free replacement first.";
        if (com.eternia.glory.shop.Purse.total(p) < price) return "Not enough God Coins.";
        var cards = GiftRolls.draw(p, price, List.of());
        if (cards.size() != 3) return "Too few new compatible gifts. No coins spent.";
        if (!com.eternia.glory.shop.Purse.spend(p, price)) return "Not enough God Coins.";   // bank first, then carried
        GiftRolls.save(p, cards, price);
        return "";
    }

    /** What a race reroll costs. PROVISIONAL (Claude's draft). */
    static final int RACE_PRICE = 4;

    /** Pays for a new birth and gives it. Always returns what happened, for the reroll page. */
    static String buyRace(ServerPlayer p) {
        boolean made = !pending(p);
        boolean demon = made && eternia.race.Demon.is(p);
        if (made && !demon && !eternia.race.Birth.humankind(eternia.race.Physiology.race(p))) return "{-Only demons and living humankind can reroll. No coins spent.}";
        if (!com.eternia.glory.shop.Purse.spend(p, RACE_PRICE)) return "{-Not enough God Coins.}";
        var kind = demon || !made ? eternia.race.Demon.reroll(p) : null;
        if (demon) {
            eternia.race.Demon.give(p, kind);
            eternia.progress.Progress.sync(p);
            return "{+You are now " + kind.named() + ".} Your tier stays.\n" + kind.power + "\n" + kind.shared();
        }
        String birth = eternia.race.Birth.again(p, made);
        if (made) eternia.progress.Progress.sync(p);
        String result = (made ? "You are now " : "Choose Humankind and you are born ") + (birth.equals("human") ? "a human" : eternia.race.Birth.name(birth)) + "." + (made ? "" : " Choose Demonkind and you are born " + kind.named() + ".");
        if (made) Voice.SYSTEMUS.line(result).to(p);
        return "{+" + result + "}" + (birth.equals("human") ? "" : "\n" + eternia.race.Birth.traits(birth));
    }

    /** Launch test, once the test character is made: a paid race reroll changes the race and nothing else. */
    public static String smokeRace(ServerPlayer p) {
        var inv = p.getInventory();
        var before = inv.getItem(0);
        var j = PlayerPoints.journal(p);
        String gift = j.getStringOr("gift", ""), background = j.getStringOr("background", "");
        var races = new java.util.TreeSet<String>();
        try {
            for (int i = 0; i < 60; i++) {
                inv.setItem(0, new ItemStack(com.eternia.glory.GloryMod.GOD_COIN.get(), RACE_PRICE));
                long had = com.eternia.glory.shop.Purse.total(p);
                String said = buyRace(p), race = eternia.race.Physiology.race(p);
                races.add(race);
                if (!said.startsWith("{+") || had - com.eternia.glory.shop.Purse.total(p) != RACE_PRICE || !race.equals(eternia.race.Birth.as(p))
                    || !gift.equals(j.getStringOr("gift", "")) || !background.equals(j.getStringOr("background", "")))
                    throw new IllegalStateException("Race reroll went wrong: " + said);
            }
            inv.setItem(0, ItemStack.EMPTY);
            if (com.eternia.glory.shop.Purse.total(p) < RACE_PRICE && !buyRace(p).startsWith("{-")) throw new IllegalStateException("Free race reroll");
            inv.setItem(0, new ItemStack(com.eternia.glory.GloryMod.GOD_COIN.get(), RACE_PRICE));
            long had = com.eternia.glory.shop.Purse.total(p);
            j.putString("race", "demon");
            if (!buyRace(p).startsWith("{+") || com.eternia.glory.shop.Purse.total(p) != had - RACE_PRICE || !eternia.race.Demon.is(p)) throw new IllegalStateException("A demon could not reroll its birth");
            inv.setItem(0, new ItemStack(com.eternia.glory.GloryMod.GOD_COIN.get(), RACE_PRICE));
            j.putString("race", "dragon");
            if (!buyRace(p).startsWith("{-") || com.eternia.glory.shop.Purse.total(p) != had) throw new IllegalStateException("A dragon paid for a human birth");
            return "race reroll OK " + races;
        } finally {
            inv.setItem(0, before);
            j.putInt("leaning", 50);
            eternia.race.Birth.give(p, "human");
        }
    }

    public static void choice(CreationChoice c, net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) return;
        Ticket ticket = TICKETS.get(p.getUUID());
        if (ticket == null || ticket.number() != c.ticket()) return;
        TICKETS.remove(p.getUUID());
        boolean creating = pending(p);
        if (creating != ticket.creation()) return;
        if (!ticket.ids().equals(GiftRolls.saved(p).stream().map(o -> o.id()).toList())) {
            open(p, "{-A gift became unavailable. No coins spent.}");
            return;
        }
        if (!creating && !PlayerPoints.journal(p).getBooleanOr("created", false)) return;
        if (c.action() == CreationChoice.BUY) { String wrong = buy(p, c.ability()); open(p, wrong.isEmpty() ? "" : "{-" + wrong + "}"); return; }
        if (c.action() == CreationChoice.RACE) { open(p, buyRace(p)); return; }
        if (!creating) {
            var hand = GiftRolls.saved(p);
            if (c.action() == CreationChoice.REPLACE && c.ability() >= 0 && c.ability() < hand.size()
                    && (hand.get(c.ability()).name() + "  •  " + hand.get(c.ability()).rarity()).equals(c.background())) {
                var pick = hand.get(c.ability());
                GiftRolls.replace(p, pick);
                Voice.SYSTEMUS.say("Your new gift: " + pick.name(), "No returns. I checked.").to(p);
            } else open(p);
            return;
        }
        if (c.action() == CreationChoice.REROLL) { reroll(p); open(p); }
        else if (c.action() == CreationChoice.CONFIRM) {
            var seal = FirstBreath.decode(c.background(), rerollsLeft(p));
            if (seal == null || !finish(p, c.ability(), seal)) open(p);
        }
    }

    /** Spends a reroll: a new rarity roll, a different ability and a different hidden Word. False if none are left. */
    public static boolean reroll(ServerPlayer p) {
        if (!pending(p) || rerollsLeft(p) <= 0) return false;
        var d = PlayerPoints.journal(p);
        var hand = GiftRolls.draw(p, 0, List.of());
        if (hand.size() != 3) return false;
        d.putInt("creationRerolls", d.getIntOr("creationRerolls", 0) + 1);
        if (!GiftRolls.fixed(p)) PlayerWord.reroll(p);
        eternia.race.Birth.reroll(p);
        eternia.race.Demon.reroll(p);
        GiftRolls.save(p, hand, 0);
        PlayerPoints.save(p);
        return true;
    }

    /** Makes the character: validates the choices, saves them once, and gives the background's gifts. */
    public static boolean complete(ServerPlayer p, int ability, String backgroundId) {
        var human = FirstBreath.KINDS.get(0);
        return finish(p, ability, new FirstBreath.Seal(human, human.answers().get(0), backgroundId));
    }

    /** A child carries on where a parent's story ended: no wishes, but the parent's gift if it can still be had. */
    public static boolean inherit(ServerPlayer p, String race, String blood, String gift, String background) {
        if (!pending(p)) return false;
        eternia.race.Blood.give(p, race, blood);
        GiftRolls.save(p, List.of(), 0);
        var theirs = eternia.progress.Packages.resolve(gift);
        var hand = GiftRolls.draw(p, 0, GiftRolls.legal(p, theirs) ? List.of(theirs) : List.of());
        GiftRolls.save(p, hand, 0);
        var kind = FirstBreath.KINDS.stream().filter(x -> x.id().equals(race)).findFirst().orElse(FirstBreath.KINDS.get(0));
        return finish(p, 0, new FirstBreath.Seal(kind, kind.answers().get(0), background));
    }

    private static boolean finish(ServerPlayer p, int ability, FirstBreath.Seal seal) {
        if (!pending(p)) return false;
        var kind = seal.kind();
        String backgroundId = seal.memory();
        if (!eternia.progress.Abilities.ALL.containsKey(kind.innate())
            || !eternia.progress.Skills.universal().contains(seal.answer().scroll())) return false;
        var offers = GiftRolls.current(p);
        var bg = BACKGROUNDS.stream().filter(b -> b.id().equals(backgroundId)).findFirst().orElse(null);
        if (bg == null || ability < 0 || ability >= offers.size()) return false;
        var pack = offers.get(ability);
        var d = PlayerPoints.journal(p);
        GiftRolls.align(p, pack);
        GiftRolls.clear(p);
        TICKETS.remove(p.getUUID());
        String gift = pack.first();
        if (pack.pack() != null) eternia.progress.Packages.choose(p, pack.pack());
        d.putBoolean("created", true);
        d.putString("race", kind.id());
        String born = kind.id().equals("human") ? eternia.race.Birth.offered(p) : kind.id();
        if (kind.id().equals("human")) eternia.race.Birth.give(p, born);
        d.putString("firstLesson", seal.answer().scroll());
        d.putInt("lessonMask", 0);
        PlayerPoints.settleGranted(p);
        d.putString("background", bg.id());
        d.putString("gift", gift);
        PlayerPoints.save(p);
        PlayerPoints.grantRank(p, bg.stat());
        PlayerPoints.grantRank(p, kind.rank());
        PlayerPoints.learn(p, kind.innate());
        eternia.race.Physiology.grant(p);
        for (String spec : bg.items()) give(p, spec);
        grantScroll(p, scroll(p, bg.book()));
        grantScroll(p, seal.answer().scroll());
        eternia.progress.Progress.autoSlot(p, gift);
        eternia.progress.Progress.autoSlot(p, kind.innate());
        if (kind.id().equals("demon")) eternia.race.Demon.give(p, eternia.race.Demon.offered(p));
        if (pack.mythic() != null) eternia.mythic.Mythic.grant(p, pack.mythic());
        p.removeEffect(eternia.power.Status.PARALYSIS);
        OPEN.remove(p.getUUID());
        if (WhiteRoom.in(p)) WhiteRoom.back(p);
        eternia.progress.Progress.sync(p);
        Voice.SYSTEMUS.say("Your wishes are granted", "**" + (born.equals("demon") ? eternia.race.Demon.offered(p).full() : born.equals(kind.id()) ? kind.name() : eternia.race.Birth.title(born)) + "**, **" + bg.name() + "**, bearer of **" + pack.name() + "**. Your first skill is **" + eternia.progress.Abilities.ALL.get(gift).name() + "**. **Use it, and the others wake.**").to(p);
        Voice.SYSTEMUS.say("First lesson", "Cast your **gift**, your **innate technique** and your **scroll skill** once each {+for a reward}. " + seal.answer().lesson()).to(p);
        return true;
    }

    /** A non-blocking lesson in the actual world. Old saves without a lesson have no pending reward. */
    public static void practice(ServerPlayer p, String cast) {
        var d = PlayerPoints.journal(p);
        int before = d.getIntOr("lessonMask", 0);
        if (before == 7 || !d.getBooleanOr("created", false) || WhiteRoom.in(p)) return;
        String race = eternia.race.Undeath.kind(p);
        String reward = FirstBreath.reward(race);
        if (reward.isEmpty()) return;
        int after = FirstBreath.mark(before, race, d.getStringOr("gift", ""), d.getStringOr("firstLesson", ""), cast);
        if (before == after) return;
        d.putInt("lessonMask", after);
        PlayerPoints.save(p);
        if (after == 7) {
            grantScroll(p, reward);
            Voice.SYSTEMUS.say("First lesson complete", "You earned a scroll of **" + eternia.progress.Abilities.ALL.get(reward).name() + "**. You may survive after all.").to(p);
        } else {
            String next = (after & 1)==0 ? "Use your innate technique." : (after & 2)==0 ? "Cast your starting gift." : "Learn and cast your first lesson scroll.";
            Voice.SYSTEMUS.say("First lesson: " + Integer.bitCount(after) + " of 3", next).to(p);
        }
    }

    private static void grantScroll(ServerPlayer p, String skill) {
        var stack = eternia.progress.Skills.book(skill);
        if (!p.getInventory().add(stack)) p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
    }

    private static void give(ServerPlayer p, String spec) {
        var stack = stack(spec);
        if (stack.isEmpty()) return;
        if (!p.getInventory().add(stack)) p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
    }
}
