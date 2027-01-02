package eternia.evolution;

import eternia.life.CreatureSoul;
import eternia.life.Growth;
import eternia.life.LifeStory;
import eternia.life.Souls;
import eternia.progress.Awakened;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.ConversionType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Creatures that change form through how they live (GOD/Noxys, 26 Dec 2026): undead are "more of a species rather than
 * an illness or magic". People left unburied rise, undead that don't eat rot to bone, and Regeneration puts flesh back
 * on bone. What becomes what is data, see {@link Step}. The soul, its growth and its {@link Past} go with it.
 *
 * Hunger is checked once a minute with the creature's growth. Bodies and skeletons that are changing wait in a short
 * list; when it is empty nothing runs.
 */
public final class Evolution {
    private Evolution() {}

    /** More bodies than this waiting in one dimension, or more undead than this around one, and the rest stay dead. */
    static final int BODIES = 32, CROWD = 12;
    /** The past of a zombie villager found already turned: a person, but not one who died in this world. */
    private static final String FOUND = "minecraft:zombie_villager";
    private static final List<String> TRADER = List.of("VillagerData", "VillagerDataFinalized", "Offers", "Gossips", "Xp");

    public static final Supplier<AttachmentType<Past>> PAST = Souls.ATTACHMENTS.register("past_life",
        () -> AttachmentType.builder(() -> Past.NONE).serialize(Past.CODEC, Past::person).copyOnDeath().build());

    /** Something about to change: a body on the ground, or a skeleton growing flesh. */
    private static final class Change {
        final Mob who;
        final Step step;
        final long due;
        BlockPos at;
        BlockState ground;
        Change(Mob who, Step step, long due) { this.who = who; this.step = step; this.due = due; }
    }
    private static final Map<ResourceKey<Level>, List<Change>> WAITING = new HashMap<>();

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> { if (!e.isCanceled()) died(e.getEntity(), e.getSource()); });
        // After NeoForge has carried the soul across.
        bus.addListener(EventPriority.LOWEST, (LivingConversionEvent.Post e) -> { if (e.getEntity() instanceof Mob from && e.getOutcome() instanceof Mob to && to.level() instanceof ServerLevel w) carried(w, from, to); });
        bus.addListener((MobEffectEvent.Applicable e) -> { if (revives(e.getEntity(), e.getEffectInstance())) e.setResult(MobEffectEvent.Applicable.Result.APPLY); });
        bus.addListener((MobEffectEvent.Added e) -> {
            if (e.getEntity() instanceof Mob m && m.level() instanceof ServerLevel w && revives(m, e.getEffectInstance())) regrow(w, m);
        });
        bus.addListener((LevelTickEvent.Post e) -> { if (e.getLevel() instanceof ServerLevel w && w.getGameTime() % 10 == 0) tick(w, w.getGameTime()); });
        bus.addListener((ServerStoppedEvent e) -> WAITING.clear());
        bus.addListener((RegisterCommandsEvent e) -> EvolveCommand.register(e.getDispatcher()));
    }

    static String id(Entity e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(); }

    /** Undead that used to be people, whether they rose here or were found already turned. */
    public static boolean person(Mob m) { return m.typeHolder().is(EntityTypeTags.UNDEAD) && (m instanceof ZombieVillager || past(m).person()); }
    /** Someone who died in this world and rose again. */
    public static boolean risen(Mob m) { return m.typeHolder().is(EntityTypeTags.UNDEAD) && past(m).person() && !past(m).was().equals(FOUND); }
    public static Past past(Mob m) { return m.hasData(PAST) ? m.getData(PAST) : Past.NONE; }
    /** Undead with flesh of their own to feed. */
    public static boolean feeds(Mob m) { return Step.of(id(m), Step.When.STARVED).isPresent(); }

    // ---- rising ------------------------------------------------------------------------------------------------

    private static void died(LivingEntity e, DamageSource how) {
        if (!(e instanceof Mob m) || !(m.level() instanceof ServerLevel w)) return;
        // Fire, explosions and the void leave no body to rise.
        if (how.is(DamageTypeTags.IS_FIRE) || how.is(DamageTypeTags.IS_EXPLOSION) || how.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (m.getPersistentData().getBooleanOr("eternia_judged", false)) return;   // a demon sent this soul on
        Step.of(id(m), Step.When.DEATH).ifPresent(s -> wait(w, m, s));
    }

    private static boolean wait(ServerLevel w, Mob m, Step s) {
        var list = WAITING.computeIfAbsent(w.dimension(), k -> new ArrayList<>());
        if (list.size() >= BODIES) return false;
        for (var c : list) if (c.who == m) return false;
        list.add(new Change(m, s, w.getGameTime() + s.seconds() * 20L));
        return true;
    }

    static void tick(ServerLevel w, long now) {
        var list = WAITING.get(w.dimension());
        if (list == null || list.isEmpty()) return;
        // Changing a creature can add to the list, so work on a copy.
        for (var c : List.copyOf(list)) if (c.step.when() == Step.When.DEATH ? body(w, c, now) : flesh(w, c, now)) list.remove(c);
    }

    /** One look at a body; true when it is finished with. */
    private static boolean body(ServerLevel w, Change c, long time) {
        if (c.who.getRemovalReason() == null) return c.who.isAlive();   // still falling over, or saved after all
        if (c.who.getRemovalReason() != Entity.RemovalReason.KILLED) return true;   // a zombie's bite already turned it
        if (c.at == null) { c.at = c.who.blockPosition(); c.ground = w.getBlockState(c.at); }
        if (!eternia.world.Loaded.at(w, c.at)) return time > c.due + LifeStory.DAY;
        var now = w.getBlockState(c.at);
        if (now != c.ground && !now.getCollisionShape(w, c.at).isEmpty()) return true;   // buried: it rests
        w.sendParticles(ParticleTypes.SOUL, c.at.getX() + 0.5, c.at.getY() + 0.2, c.at.getZ() + 0.5, 1, 0.25, 0.05, 0.25, 0.01);
        if (time < c.due) return false;
        if (w.getDifficulty() == Difficulty.PEACEFUL || !w.isSpawningMonsters()) return true;
        if (w.getEntitiesOfClass(Mob.class, c.who.getBoundingBox().inflate(32), x -> x.typeHolder().is(EntityTypeTags.UNDEAD)).size() >= CROWD) return true;
        rise(w, c.who, c.step);
        return true;
    }

    static Mob rise(ServerLevel w, Mob dead, Step s) {
        if (!(type(s.to()).create(w, EntitySpawnReason.CONVERSION) instanceof Mob up)) return null;
        ConversionType.SINGLE.convert(dead, up, ConversionParams.single(dead, true, true));
        up.hurtTime = 0;
        up.clearFire();
        // What it carried had its chance to drop when it died.
        for (var slot : EquipmentSlot.VALUES) up.setDropChance(slot, 0);
        if (up instanceof ZombieVillager z) {
            z.setVillagerDataFinalized(true);
            if (dead instanceof Villager v) {
                z.setVillagerData(v.getVillagerData());
                z.setGossips(v.getGossips().copy());
                z.setTradeOffers(v.getOffers().copy());
                z.setVillagerXp(v.getVillagerXp());
            } else z.setVillagerData(Villager.createDefaultVillagerData());
        }
        EventHooks.onLivingConvert(dead, up);
        if (!w.addFreshEntity(up)) return null;
        w.sendParticles(ParticleTypes.SOUL, up.getX(), up.getY() + 0.5, up.getZ(), 12, 0.3, 0.4, 0.3, 0.03);
        up.playSound(SoundEvents.ZOMBIE_VILLAGER_AMBIENT, 1, 0.7f);
        return up;
    }

    // ---- rotting -----------------------------------------------------------------------------------------------

    /** Called once a minute with the creature's growth. Creatures a player named and those from a spawner don't rot. */
    public static void hunger(Mob m) {
        if (m.hasCustomName() && Awakened.rank(m) < 0 || m.isBaby() || m instanceof ZombieVillager z && z.isConverting()) return;
        var s = Step.of(id(m), Step.When.STARVED).orElse(null);
        if (s == null || Souls.creature(m).origin() == CreatureSoul.Origin.SPAWNER) return;
        var story = Growth.story(m);
        var fed = Step.of(id(m), Step.When.FED);
        if (fed.isPresent() && story.meals() >= fed.get().meals()) { change(m, fed.get()); return; }
        if (story.unwritten() || m.level().getGameTime() - story.fedAt() < s.days() * LifeStory.DAY) return;
        change(m, s);
    }

    // ---- flesh back on bone ------------------------------------------------------------------------------------

    private static boolean revives(LivingEntity e, net.minecraft.world.effect.MobEffectInstance effect) {
        if (effect == null || !(e instanceof AbstractSkeleton m)) return false;
        var s = Step.of(id(m), Step.When.EFFECT);
        return s.isPresent() && effect.getEffect().is(Identifier.parse(s.get().effect()));
    }

    private static void regrow(ServerLevel w, Mob m) {
        var s = Step.of(id(m), Step.When.EFFECT).orElseThrow();
        if (wait(w, m, s)) m.playSound(SoundEvents.ZOMBIE_VILLAGER_CURE, 1, 1.4f);
    }

    private static boolean flesh(ServerLevel w, Change c, long time) {
        if (!c.who.isAlive() || c.who.isRemoved()) return true;
        w.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.who.getX(), c.who.getY() + 1, c.who.getZ(), 3, 0.3, 0.6, 0.3, 0);
        if (time < c.due) return false;
        change(c.who, c.step);
        return true;
    }

    // ---- changing form -----------------------------------------------------------------------------------------

    static EntityType<?> type(String id) { return BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElseThrow(() -> new IllegalStateException("evolutions.json names an unknown creature: " + id)); }

    /** Turns a living creature into its next form. Null when something stopped it. */
    @SuppressWarnings("unchecked")
    static Mob change(Mob m, Step s) {
        if (!(m.level() instanceof ServerLevel w)) return null;
        var to = (EntityType<? extends Mob>) type(person(m) ? s.personTo() : s.to());
        if (!EventHooks.canLivingConvert(m, to, t -> {})) return null;
        var out = m.convertTo(to, ConversionParams.single(m, true, true), n -> {
            if (n instanceof ZombieVillager && !past(m).villager().isEmpty()) restore(w, n, past(m).villager());
            if (n instanceof AbstractSkeleton && n.getMainHandItem().isEmpty()) n.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            else if (m instanceof AbstractSkeleton && n.getMainHandItem().is(Items.BOW) && !n.getMainHandItem().isEnchanted()) n.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            EventHooks.onLivingConvert(m, n);
        });
        if (out == null) return null;
        boolean bone = out instanceof AbstractSkeleton, ghoul = s.when() == Step.When.FED;
        w.sendParticles(bone ? ParticleTypes.ASH : ghoul ? ParticleTypes.SOUL : ParticleTypes.HAPPY_VILLAGER, out.getX(), out.getY() + 1, out.getZ(), 25, 0.3, 0.6, 0.3, 0.02);
        out.playSound(bone ? SoundEvents.SKELETON_AMBIENT : ghoul ? SoundEvents.HUSK_CONVERTED_TO_ZOMBIE : SoundEvents.ZOMBIE_VILLAGER_CONVERTED, 1, 0.8f);
        return out;
    }

    /** Runs for every change of form, Minecraft's own included. */
    private static void carried(ServerLevel w, Mob from, Mob to) {
        Awakened.carry(from, to);
        if (!to.typeHolder().is(EntityTypeTags.UNDEAD)) { to.removeData(PAST); return; }   // cured
        var past = past(from);
        if (from instanceof ZombieVillager) past = new Past(past.person() ? past.was() : id(from), to instanceof ZombieVillager ? new CompoundTag() : trader(w, from));
        else if (Step.of(id(from), Step.When.DEATH).isPresent()) past = new Past(id(from), new CompoundTag());
        else if (to instanceof ZombieVillager) past = past.remembering(new CompoundTag());
        if (past.person()) to.setData(PAST, past);
        // New flesh is not hungry yet; a zombie that merely drowned still is.
        if (feeds(to) && !feeds(from)) {
            var story = Growth.story(to);
            if (!story.unwritten()) to.setData(Growth.STORY, story.sated(w.getGameTime()));
        }
        Growth.handOver(w, from, to);
    }

    static CompoundTag save(ServerLevel w, Mob m) {
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, w.registryAccess());
        m.saveWithoutId(out);
        return out.buildResult();
    }
    private static CompoundTag trader(ServerLevel w, Mob m) {
        var all = save(w, m);
        var out = new CompoundTag();
        for (var k : TRADER) if (all.contains(k)) out.put(k, all.get(k).copy());
        return out;
    }
    static void restore(ServerLevel w, Mob n, CompoundTag trader) {
        var all = save(w, n);
        all.merge(trader);
        n.load(TagValueInput.create(ProblemReporter.DISCARDING, w.registryAccess(), all));
    }

    /** What a trained eye reads about its past; empty for most creatures. */
    public static String describe(Mob m) {
        if (!m.typeHolder().is(EntityTypeTags.UNDEAD)) return "";
        String was = past(m).was(), out = "";
        if (!was.isEmpty() && !was.equals(FOUND)) {
            String name = Component.translatable(type(was).getDescriptionId()).getString().toLowerCase(java.util.Locale.ROOT);
            out = ("aeiou".indexOf(name.charAt(0)) >= 0 ? "once an " : "once a ") + name;
        }
        else if (person(m)) out = "it was a person once";
        var s = Step.of(id(m), Step.When.STARVED);
        var story = Growth.story(m);
        if (s.isPresent() && !story.unwritten() && m.level().getGameTime() - story.fedAt() > (s.get().days() - 1) * LifeStory.DAY) out += (out.isEmpty() ? "" : ", ") + "starving, its flesh is falling away";
        return out;
    }

    static Optional<Step> next(Mob m) { return Step.of(id(m), Step.When.STARVED).or(() -> Step.of(id(m), Step.When.EFFECT)); }
}
