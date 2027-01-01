package eternia.science;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.artisans.PlayerWord;
import eternia.life.Souls;
import eternia.progress.Abilities;
import eternia.progress.Packages;
import eternia.race.Demon;
import eternia.race.Lineage;
import eternia.race.Possession;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;

/**
 * The Soul Reader. Its magnet draws a thin stream of Mana through whoever stands on the block in front of it. Their soul
 * bends the stream, and the shape that comes out the other side is written down. The Word is deeper than it can see.
 */
class Reader extends Machines.Working {
    static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final double WATTS = 4000, MANA = 10;
    static final int SECONDS = 8;
    Reader(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }

    /** Who is being read, and who was read last and must step off first. */
    private static final class Look { int id = -1, seconds, last = -1; }
    private static final Map<BlockPos, Look> LOOKS = new HashMap<>();

    static LivingEntity seat(ServerLevel l, BlockPos at, Direction front) {
        return l.getEntitiesOfClass(LivingEntity.class, new AABB(at.relative(front)).inflate(-.05, 0, -.05).expandTowards(0, 1, 0), e -> e.isAlive() && !e.isSpectator() && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)).stream().findFirst().orElse(null);
    }
    @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, s.getValue(FACING), Works.of(l), ManaField.of(l), deep()); }
    /** Whether it reaches below the soul, where the Word is. */
    boolean deep() { return false; }
    /** One second. Returns the record once it is done, or null. */
    static ItemStack run(ServerLevel l, BlockPos at, Direction front, Works works, ManaField field) { return run(l, at, front, works, field, false); }
    static ItemStack run(ServerLevel l, BlockPos at, Direction front, Works works, ManaField field, boolean deep) {
        var look = LOOKS.computeIfAbsent(at.immutable(), k -> new Look());
        var who = seat(l, at, front);
        works.saw(at, 0);
        if (who == null) { look.id = look.last = -1; look.seconds = 0; return null; }
        if (who.getId() != look.id) { look.id = who.getId(); look.seconds = 0; }
        if (who.getId() == look.last || Computer.iron(at, field) < MANA || works.stored(at) < WATTS) return null;
        works.charge(at, works.stored(at) - WATTS);
        works.saw(at, WATTS);
        l.sendParticles(ParticleTypes.SOUL, who.getX(), who.getY() + who.getBbHeight() / 2, who.getZ(), 5, .3, .5, .3, .02);
        l.playSound(null, at, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, .8f, .6f + look.seconds * .1f);
        if (deep && look.seconds == 1) {   // nothing can be measured without disturbing it
            who.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA, 200));
            if (who instanceof ServerPlayer p) Voice.DANGER.say("Something reaches below your soul", "It is about to read **your Word**. {+Step off if you don't want that.}").from("Nth Reader").to(p);
        }
        if (++look.seconds < SECONDS) {
            if (who instanceof ServerPlayer p) p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of("**Reading your soul.** Stand still for **" + (SECONDS - look.seconds) + "**. {-Step off if you don't want it.}"));
            return null;
        }
        look.last = look.id;
        if (deep && who instanceof ServerPlayer p && !eternia.dev.Mock.is(p)) Research.quest(p, "s8");
        double left = MANA;
        for (var d : Direction.values()) if (left > 1e-6) left -= field.spend(l, at.relative(d), left);
        var record = book(who.getName().getString(), deep ? deeper(l, who) : read(l, who));
        popResource(l, at.above(), record);
        l.playSound(null, at, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, .8f);
        return record;
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) { LOOKS.remove(at); super.affectNeighborsAfterRemoval(s, l, at, moved); }

    // ---- what it sees ----

    record Line(String what, String is) {}
    static List<Line> read(ServerLevel l, LivingEntity e) {
        var out = new ArrayList<Line>();
        var soul = Souls.of(e);
        if (e instanceof ServerPlayer p) {
            String race = Demon.shown(p);
            out.add(new Line("Species", Lineage.subrace(race) + " (" + Lineage.species(race) + ")"));
            out.add(new Line("Tao", soul.current() + " of " + soul.capacity() + (PlayerPoints.sealed(p) ? ", sealed" : "")));
            out.add(new Line("Mana", PlayerPoints.mana(p) + " of " + PlayerPoints.manaMax(p)));
            out.add(new Line("Stamina", PlayerPoints.stamina(p) + " of " + PlayerPoints.staminaMax(p)));
            String near = PlayerWord.affinity(PlayerWord.held(p));
            out.add(new Line("Affinity", near.isEmpty() ? "none found" : near));
            var own = Packages.owned(p);
            out.add(new Line("Born with", own == null ? "nothing yet" : own.name()));
            var known = PlayerPoints.skills(p).stream().map(Abilities.ALL::get).filter(java.util.Objects::nonNull).map(a -> a.name()).toList();
            out.add(new Line("Learned", known.isEmpty() ? "nothing" : String.join(", ", known.subList(0, Math.min(12, known.size()))) + (known.size() > 12 ? " and " + (known.size() - 12) + " more" : "")));
            double dose = Atom.dose(p);
            if (dose > 0) out.add(new Line("Radiation", Atom.sieverts(dose)));
        } else {
            var c = Souls.creature(e);
            out.add(new Line("Species", e.getType().getDescription().getString()));
            out.add(new Line("Tao", soul.current() + " of " + (c != null && c.unbounded() ? "no limit" : soul.capacity())));
            out.add(new Line("Potential", Math.round(soul.potential() * 100) + "% of its kind" + (c != null && c.anomaly() ? ", an anomaly" : "")));
            if (c != null) out.add(new Line("Origin", c.origin().name().toLowerCase(java.util.Locale.ROOT)));
        }
        var bad = new ArrayList<String>();
        for (var x : e.getActiveEffects()) if (!x.getEffect().value().isBeneficial()) bad.add(x.getEffect().value().getDisplayName().getString());
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            var s = e.getItemBySlot(slot);
            for (var x : s.getEnchantments().keySet()) if (x.is(net.minecraft.tags.EnchantmentTags.CURSE)) bad.add(x.value().description().getString() + " on " + s.getHoverName().getString());
        }
        out.add(new Line("Curses", bad.isEmpty() ? "none" : String.join(", ", bad)));
        out.add(new Line("Possessed", Possession.within(e) ? "YES, there are two souls here" : "no"));
        out.add(new Line("Word", "▒▒▒▒▒▒▒"));
        return out;
    }
    /** What an Nth Reader sees: the same, and the Word with what it means. */
    static List<Line> deeper(ServerLevel l, LivingEntity e) {
        var out = new ArrayList<>(read(l, e));
        out.removeLast();
        String word = e instanceof ServerPlayer p ? PlayerWord.held(p) : "";
        if (!(e instanceof ServerPlayer p)) { out.add(new Line("Word", "none of its own")); return out; }
        out.add(new Line("Word", word.isEmpty() ? "none yet" : word));
        if (word.isEmpty()) return out;
        out.add(new Line("It means", PlayerWord.meaning(word)));
        if (!PlayerWord.affinity(word).isEmpty()) out.add(new Line("It leans to", PlayerWord.affinity(word).toLowerCase(java.util.Locale.ROOT).replace('_', ' ')));
        out.add(new Line("Awakened", List.of("not yet, it sleeps", "it is awake", "it is one with them").get(Math.min(2, PlayerWord.stage(p)))));
        return out;
    }
    static ItemStack book(String name, List<Line> lines) {
        var pages = new ArrayList<Filterable<Component>>();
        var page = Component.literal("SOUL RECORD\n").append(Component.literal(name + "\n\n").withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
        int room = 10;
        for (var x : lines) {
            int need = 1 + (x.what.length() + x.is.length() + 2) / 20;
            if (need > room) { pages.add(Filterable.passThrough(page)); page = Component.empty(); room = 13; }
            room -= need;
            page.append(Component.literal(x.what + ": ").withStyle(net.minecraft.ChatFormatting.BOLD)).append(Component.literal(x.is + "\n"));
        }
        pages.add(Filterable.passThrough(page));
        var s = new ItemStack(Items.WRITTEN_BOOK);
        String title = "Soul of " + name;
        s.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title.substring(0, Math.min(32, title.length()))), "Soul Reader", 0, pages, true));
        return s;
    }

    @Override String report(BlockState s, ServerLevel l, BlockPos at) {
        double iron = Computer.iron(at, ManaField.of(l));
        if (iron < MANA) return "{-" + Math.round(iron) + " of 10 Mana.} Put **charged iron** beside it.";
        if (Works.of(l).stored(at) < WATTS) return "{-No power.} Run **Copper Cable** to it: 4 kW.";
        return "{+Ready.} **Stand on the block in front of it** for **8 seconds**. It writes a **Soul Record** of anyone, player or creature" + (deep() ? ", {+with their Word}." : ".");
    }

    /** The Nth Reader. */
    static final class Deep extends Reader {
        Deep(Properties p) { super(p); }
        @Override boolean deep() { return true; }
    }
}
