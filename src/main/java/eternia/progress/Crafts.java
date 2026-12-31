package eternia.progress;

import eternia.artisans.PlayerPoints;
import java.util.ArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What every ability gives beyond the fight (GOD/Noxys, 30 Dec 2026: "abilitys should tie into other systems we make ...
 * being better at forging or enchanting like everything should work together"). One from level 1, chosen by the Word in
 * {@code ability_buffs.json} ("craft"), growing with rarity and level as the {@link Buffs} do. PROVISIONAL: every number.
 */
public final class Crafts {
    private Crafts() {}

    public enum Kind {
        FORGE(1, 4, "Forging is easier, as if you were %d smith rank(s) higher"),
        INK(10, 40, "Enchanting leaves your magic ink unused %d%% of the time"),
        ORE(6, 30, "Ores and fallen stars give one more %d%% of the time"),
        HUNT(8, 35, "Monsters leave one more of a part %d%% of the time"),
        HARVEST(10, 50, "Ripe crops and wild plants give one more %d%% of the time"),
        GROWTH(40, 200, "Crops, saplings and wild plants near you grow %d%% faster"),
        CLIMATE(15, 60, "Extreme heat and cold tire you %d%% slower"),
        SOUL(15, 75, "Gear you use grows its soul %d%% faster");

        final int least, most; private final String text;
        Kind(int least, int most, String text) { this.least = least; this.most = most; this.text = text; }
        public String text(int n) { return text.formatted(n).replace("rank(s)", n == 1 ? "rank" : "ranks"); }
    }

    /** How much of this kind the player's ability gives now, plus what their Great House adds. */
    static int of(ServerPlayer p, Kind kind) {
        var pack = Packages.owned(p); var set = Buffs.set(pack);
        return (set == null || set.craft() != kind || Buffs.off(p) ? 0 : Buffs.craftAt(pack, Packages.level(p))) + eternia.folk.Civic.craft(p, kind.name());
    }
    public static double part(ServerPlayer p, Kind kind) { return of(p, kind) / 100.0; }

    // ---- the forge ----
    private static final String HOT = "forgeHot";
    static final int HOT_RANKS = 5;
    /** Smith ranks on top of the player's own. */
    public static int smith(ServerPlayer p) { return of(p, Kind.FORGE) + (hot(p) ? HOT_RANKS : 0); }
    public static boolean hot(ServerPlayer p) { return PlayerPoints.journal(p).getLongOr(HOT, 0) > System.currentTimeMillis(); }
    /** The next piece begun within these minutes is forged with {@link #HOT_RANKS} more ranks. */
    public static void heat(ServerPlayer p, int minutes) { PlayerPoints.journal(p).putLong(HOT, System.currentTimeMillis() + minutes * 60_000L); PlayerPoints.save(p); }
    public static void forged(ServerPlayer p) { PlayerPoints.journal(p).remove(HOT); }

    /** Perfect Form: a single non-stackable opportunity. Failed writes and creative writes do not spend it. */
    private static final String INK_GIFT="formInkUntil";
    public static void grantInk(ServerPlayer p){PlayerPoints.journal(p).putLong(INK_GIFT,System.currentTimeMillis()+300_000L);PlayerPoints.save(p);}
    public static boolean hasInkGift(ServerPlayer p){var path=Packages.owned(p);return path!=null&&path.id().split("@")[0].equals("path_shape_transcendent")&&PlayerPoints.journal(p).getLongOr(INK_GIFT,0L)>System.currentTimeMillis();}
    public static boolean consumeInkGift(ServerPlayer p){if(!hasInkGift(p))return false;PlayerPoints.journal(p).remove(INK_GIFT);PlayerPoints.save(p);return true;}

    /** Half of the drops in a pile would be lost to rounding, so the chance is rolled for each pile on its own. */
    private static void more(ServerLevel l, ServerPlayer p, java.util.Collection<ItemEntity> drops, double chance, java.util.function.Predicate<ItemStack> which) {
        if (chance <= 0 || p.isCreative()) return;
        var extra = new ArrayList<ItemEntity>();
        for (var d : drops) if (d.getItem().getMaxStackSize() > 1 && which.test(d.getItem()) && l.getRandom().nextDouble() < chance)
            extra.add(new ItemEntity(l, d.getX(), d.getY(), d.getZ(), d.getItem().copyWithCount(1)));
        drops.addAll(extra);
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((BlockDropsEvent e) -> {
            if (!(e.getBreaker() instanceof ServerPlayer p) || e.getDrops().isEmpty()) return;
            var s = e.getState(); var self = s.getBlock().asItem();
            boolean star = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString().equals("eternia:star_fragment");
            // Never the block itself: Silk Touch would let one ore be placed and mined for ever.
            if (s.is(Tags.Blocks.ORES) || star) more(e.getLevel(), p, e.getDrops(), part(p, Kind.ORE), x -> !x.is(self));
            else if (s.getBlock() instanceof CropBlock c && c.isMaxAge(s) || eternia.world.Flora.ripe(s)) more(e.getLevel(), p, e.getDrops(), part(p, Kind.HARVEST), x -> true);
        });
        NeoForge.EVENT_BUS.addListener((LivingDropsEvent e) -> {
            if (e.getEntity().level() instanceof ServerLevel l && !(e.getEntity() instanceof ServerPlayer) && e.getSource().getEntity() instanceof ServerPlayer p)
                more(l, p, e.getDrops(), part(p, Kind.HUNT), eternia.hunt.Parts::is);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0 && !p.isSpectator()) { double more = part(p, Kind.GROWTH); if (more > 0) eternia.world.Cataclysm.tend(p, more); }
        });
    }
}
