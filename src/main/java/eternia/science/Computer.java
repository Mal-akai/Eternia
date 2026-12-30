package eternia.science;

import com.mojang.authlib.GameProfile;
import eternia.progress.Abilities;
import eternia.progress.Ability;
import eternia.progress.Skills;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * The Rune Computer. A magic circle is a sum that shapes arcana. A mage does it by feel; this does it in switches. It
 * reads the sum off a spell scroll, takes the Mana for it out of charged iron beside it, and casts at whatever comes in
 * front of its lens.
 */
final class Computer extends Machines.Working {
    /** Watts it takes, joules of sums for each point of Mana it shapes, and how far to the side it can bend its aim. */
    static final double WATTS = 1000, SUMS = 50, CONE = Math.cos(Math.toRadians(45));
    /** Spells that hit something in front of the caster. The rest are shaped round the caster's own body, and a machine has none. */
    static final Set<String> AIMS = Set.of("aimed", "aimed_area", "cone", "line", "area");
    static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final UUID NOBODY = UUID.fromString("7a1e0c52-3f5b-4d0e-9a39-6d5c1f0e4242");

    /** Stands where the machine is, for a spell needs a caster. It spares whoever loaded it, and players where they can't fight. */
    private static final class Caster extends FakePlayer {
        String owner = "";
        Caster(ServerLevel l) { super(l, new GameProfile(NOBODY, "RuneComputer")); }
        @Override public boolean canHarmPlayer(Player p) { return prey(p, owner); }
    }
    private static final Map<ServerLevel, Caster> CASTERS = new WeakHashMap<>();

    Computer(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(POWERED, false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, POWERED); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()).setValue(POWERED, c.getLevel().hasNeighborSignal(c.getClickedPos()));
    }
    @Override protected void neighborChanged(BlockState s, Level l, BlockPos at, Block by, net.minecraft.world.level.redstone.Orientation o, boolean moved) {
        boolean on = l.hasNeighborSignal(at);
        if (!l.isClientSide() && on != s.getValue(POWERED)) l.setBlock(at, s.setValue(POWERED, on), 2);
    }

    // ---- the spell ----

    static String scroll(ItemStack s) { return s.is(Skills.BOOK.get()) ? s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("skill", "") : ""; }
    private static String target(String id) { var j = Abilities.DATA_SKILLS.get(id); return j != null && j.has("target") ? j.get("target").getAsString() : ""; }
    /** Why it can't run this scroll, or null. */
    static String refuse(String id) {
        var a = Abilities.ALL.get(id);
        if (a == null || a.fuel() != Ability.Fuel.MANA) return "{-This is not a spell.} A computer only shapes **Mana**.";
        var magic = eternia.magic.Magic.of(id);
        if (magic == eternia.magic.Magic.DRACONIC || magic == eternia.magic.Magic.DEMONIC) return "{-It needs " + magic.title + ".} Iron only holds **natural Mana**.";
        return AIMS.contains(target(id)) ? null : "{-This spell works on the caster's own body.} A machine has none. Use one that **hits enemies**.";
    }
    static double reach(String id) {
        var j = Abilities.DATA_SKILLS.get(id);
        String t = target(id), key = t.equals("cone") || t.equals("area") ? "radius" : "range";
        return j.has(key) ? j.get(key).getAsDouble() : key.equals("range") ? 16 : 5;
    }
    static double sums(Ability a) { return Math.max(a.cost() * SUMS, WATTS * a.cooldownTicks() / 20); }

    /** Someone holds a scroll to it. */
    static String load(ServerPlayer p, ItemStack held, BlockPos at) {
        String id = scroll(held), no = refuse(id);
        if (no != null) return no;
        var works = Works.of(p.level());
        eject(p.level(), at, works);
        works.program(at, new Works.Program(id, p.getStringUUID()));
        works.cut(at, 0);
        held.consume(1, p);
        p.level().playSound(null, at, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, 1.4f);
        return "{+Loaded " + Abilities.ALL.get(id).name() + ".} Put **charged iron** beside it, **cable** to it, and give it a **redstone signal**.";
    }
    private static void eject(ServerLevel l, BlockPos at, Works works) {
        var old = works.program(at);
        if (old != null) popResource(l, at.above(), Skills.book(old.spell()));
        works.program(at, null);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) {
        if (!l.getBlockState(at).is(this)) eject(l, at, Works.of(l));
        super.affectNeighborsAfterRemoval(s, l, at, moved);
    }

    // ---- running ----

    static double iron(BlockPos at, ManaField f) { double n = 0; for (var d : Direction.values()) n += f.get(at.relative(d)); return n; }
    static boolean prey(LivingEntity e, String owner) {
        return e.isAlive() && !e.isSpectator() && (e instanceof Enemy || e instanceof ServerPlayer p && p.level().isPvpAllowed() && !p.isCreative() && !p.getStringUUID().equals(owner));
    }
    /** The nearest enemy in front of the lens that nothing hides. */
    static LivingEntity find(ServerLevel l, BlockPos at, Direction front, double reach, String owner) {
        var eye = eye(at, front);
        var ahead = front.getUnitVec3();
        return l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(eye, eye).inflate(reach), e -> prey(e, owner)).stream().filter(e -> {
            var to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            return d <= reach && to.dot(ahead) >= CONE * d && l.clip(new ClipContext(eye, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == HitResult.Type.MISS;
        }).min(Comparator.comparingDouble(e -> e.distanceToSqr(eye))).orElse(null);
    }
    private static Vec3 eye(BlockPos at, Direction front) { return Vec3.atCenterOf(at).add(front.getUnitVec3().scale(.7)); }

    @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, s.getValue(FACING), s.getValue(POWERED), Works.of(l), ManaField.of(l)); }
    /** One second. Returns whether it cast. */
    static boolean run(ServerLevel l, BlockPos at, Direction front, boolean on, Works works, ManaField field) {
        works.saw(at, 0);
        var program = works.program(at);
        var a = program == null ? null : Abilities.ALL.get(program.spell());
        if (a == null || refuse(a.id()) != null || !on) return false;
        double done = works.cut(at), need = sums(a), used = Math.min(Math.min(works.stored(at), WATTS), need - done);
        if (used > 0) {
            works.charge(at, works.stored(at) - used);
            works.saw(at, used);
            works.cut(at, done += used);
            l.sendParticles(ParticleTypes.ENCHANT, at.getX() + .5, at.getY() + 1.3, at.getZ() + .5, 6, .3, .2, .3, .2);
        }
        if (done < need - .5 || iron(at, field) < a.cost()) return false;
        var prey = find(l, at, front, reach(a.id()), program.owner());
        if (prey == null) return false;
        double left = a.cost();
        for (var d : Direction.values()) if (left > 1e-6) left -= field.spend(l, at.relative(d), left);
        works.cut(at, 0);
        cast(l, at, front, a, prey, program.owner());
        return true;
    }
    static void cast(ServerLevel l, BlockPos at, Direction front, Ability a, LivingEntity prey, String owner) {
        var by = CASTERS.computeIfAbsent(l, Caster::new);
        by.owner = owner;
        var eye = eye(at, front);
        by.setPos(eye.x, eye.y - by.getEyeHeight(), eye.z);
        var to = prey.getBoundingBox().getCenter().subtract(eye);
        by.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
        by.setYHeadRot(by.getYRot());
        by.setXRot((float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
        a.cast().apply(by);
        l.playSound(null, at, SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.BLOCKS, .8f, 1.5f);
    }

    @Override String report(BlockState s, ServerLevel l, BlockPos at) {
        var works = Works.of(l);
        var program = works.program(at);
        var a = program == null ? null : Abilities.ALL.get(program.spell());
        if (a == null) return "{-No spell.} Use a **Spell Scroll** on it.";
        double iron = iron(at, ManaField.of(l));
        return "**" + a.name() + "** • " + (iron < a.cost() ? "{-" + Math.round(iron) + " of " + a.cost() + " Mana.} Put **charged iron beside it**" : "{+" + Math.round(iron) + " Mana}, " + a.cost() + " a cast")
            + " • " + (!s.getValue(POWERED) ? "**off**: give it a **redstone signal**" : works.cut(at) >= sums(a) - .5 ? "{+ready}, waiting for an enemy within **" + Math.round(reach(a.id())) + " blocks**"
            : works.watts(at) < 1 ? "{-no power}: run **Copper Cable** to it" : "working it out, **" + Math.round(100 * works.cut(at) / sums(a)) + "%**");
    }
}
