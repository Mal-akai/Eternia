package eternia.science;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.race.Birth;
import eternia.race.Physiology;
import eternia.race.Undeath;
import eternia.text.Emphasis;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Gene Lab. A syringe takes a sample, the lab copies one gene out of it, and the serum carries that gene into a body.
 * A body has room for one borrowed gene; the next one takes its place.
 */
final class Lab extends Machines.Working {
    static final double WATTS = 4000, JOULES = 240e3;
    /** One gene from a creature: what it does in words, and to the body. */
    record Gene(String name, String does, Holder<Attribute> what, double by, AttributeModifier.Operation how) {}
    static final Map<String, Gene> GENES = new LinkedHashMap<>();
    private static void gene(String kinds, String name, String does, Holder<Attribute> what, double by, boolean share) {
        for (String k : kinds.split(",")) GENES.put("minecraft:" + k, new Gene(name, does, what, by, share ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE : AttributeModifier.Operation.ADD_VALUE));
    }
    static {
        gene("cat,ocelot", "Cat's landing", "half damage from falls", Attributes.FALL_DAMAGE_MULTIPLIER, -.5, true);
        gene("horse,donkey,camel", "Horse's heart", "10% faster on foot", Attributes.MOVEMENT_SPEED, .1, true);
        gene("rabbit,goat,frog", "Rabbit's legs", "jump half a block higher", Attributes.JUMP_STRENGTH, .08, false);
        gene("dolphin,squid,cod,salmon", "Dolphin's skin", "swim as fast as you walk", Attributes.WATER_MOVEMENT_EFFICIENCY, .6, false);
        gene("turtle,axolotl", "Turtle's lungs", "hold your breath 4 times as long", Attributes.OXYGEN_BONUS, 3, false);
        gene("armadillo", "Armadillo's hide", "3 more armour", Attributes.ARMOR, 3, false);
        gene("cow,mooshroom,hoglin,ravager,iron_golem", "Bull's weight", "blows push you 40% less", Attributes.KNOCKBACK_RESISTANCE, .4, false);
        gene("strider,magma_cube,blaze", "Strider's blood", "you stop burning 3 times as fast", Attributes.BURNING_TIME, -.66, true);
        gene("wolf,fox", "Wolf's jaw", "10% stronger blows", Attributes.ATTACK_DAMAGE, .1, true);
    }
    /** What an edited sample of a person's own blood can become. */
    static final String SELF = "self", ELF = "elf", HALFLING = "halfling", MAGIKA = "magika";
    static final int GROWN = 40, MOST = 3;
    static final Identifier GENE = Identifier.fromNamespaceAndPath("eternia", "borrowed_gene");

    Lab(Properties p) { super(p); }

    static String held(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("eterniaGene", ""); }
    static ItemStack holding(Item i, String gene) { var s = new ItemStack(i); CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putString("eterniaGene", gene)); return s; }
    static String title(String g) {
        return switch (g) {
            case "" -> "empty"; case SELF -> "Healthy blood"; case ELF -> "Elf genes"; case HALFLING -> "Halfling genes"; case MAGIKA -> "Grown magikas";
            default -> GENES.containsKey(g) ? GENES.get(g).name : "unknown";
        };
    }
    static String does(String g) {
        return switch (g) {
            case SELF -> "{+Cures} radiation, every bad effect and **ghouls**, and takes a borrowed gene out again.";
            case ELF -> "Humans and halflings become **elves**."; case HALFLING -> "Humans and elves become **halflings**.";
            case MAGIKA -> "{+" + GROWN + " more max Mana}, for good. Works **" + MOST + " times**.";
            default -> GENES.containsKey(g) ? "{+" + Character.toUpperCase(GENES.get(g).does.charAt(0)) + GENES.get(g).does.substring(1) + "}, until you borrow another gene." : "";
        };
    }

    /** Someone puts a sample in, or edits the one that is there. Null when the item is of no use to it. */
    static String load(ServerPlayer p, ItemStack held, BlockPos at) {
        var l = p.level();
        var works = Works.of(l);
        var now = works.program(at);
        if (held.is(Science.SYRINGE.get())) {
            String g = held(held);
            if (g.isEmpty()) return "{-The syringe is empty.} Use it on an **animal**, or **sneak and use** it for your own blood.";
            if (now != null) return "{-There is a sample in it already.}";
            works.program(at, new Works.Program(g, p.getStringUUID()));
            works.cut(at, 0);
            held.remove(DataComponents.CUSTOM_DATA);
            l.playSound(null, at, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1, 1.5f);
            return "{+" + title(g) + "} is growing in the dish." + (g.equals(SELF) ? " Edit it with an **Amethyst Block** (elf), a **Golden Carrot** (halfling) or an **Echo Shard** (magikas), or leave it as a **cure**." : "");
        }
        String into = held.is(Items.AMETHYST_BLOCK) ? ELF : held.is(Items.GOLDEN_CARROT) ? HALFLING : held.is(Items.ECHO_SHARD) ? MAGIKA : null;
        if (into == null) return null;
        if (now == null || !now.spell().equals(SELF)) return "{-Only your own blood can be edited.} Put a **syringe of it** in first.";
        works.program(at, new Works.Program(into, now.owner()));
        works.cut(at, 0);
        held.consume(1, p);
        l.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1.3f);
        return "{+Edited.} It grows into **" + title(into) + "**.";
    }
    @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
    static ItemStack run(ServerLevel l, BlockPos at, Works works) {
        var g = works.program(at);
        double used = g == null ? 0 : Math.min(works.stored(at), WATTS), done = works.cut(at) + used;
        works.charge(at, works.stored(at) - used);
        works.saw(at, used);
        works.cut(at, done);
        if (used > 0) l.sendParticles(ParticleTypes.BUBBLE_POP, at.getX() + .5, at.getY() + 1.05, at.getZ() + .5, 3, .25, .05, .25, .01);
        if (g == null || done < JOULES) return null;
        works.program(at, null);
        works.cut(at, 0);
        var serum = holding(Science.SERUM.get(), g.spell());
        popResource(l, at.above(), serum);
        l.playSound(null, at, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, .6f, 1.7f);
        return serum;
    }
    @Override String report(BlockState s, ServerLevel l, BlockPos at) {
        var works = Works.of(l);
        var g = works.program(at);
        if (g == null) return "{-No sample.} Fill a **Syringe** from an animal or yourself, and use it here.";
        return "**" + title(g.spell()) + "** • " + (works.watts(at) < 1 ? "{-no power}: run **Copper Cable** to it" : "growing, **" + Math.round(100 * works.cut(at) / JOULES) + "%**");
    }

    // ---- the body ----

    /** Sets the borrowed gene of a player's body again, after death or a new game. */
    static void settle(ServerPlayer p) {
        String now = PlayerPoints.journal(p).getStringOr("labGene", "");
        for (var g : GENES.values()) { var a = p.getAttribute(g.what); if (a != null) a.removeModifier(GENE); }
        var g = GENES.get(now);
        if (g == null) return;
        var a = p.getAttribute(g.what);
        if (a != null) a.addTransientModifier(new AttributeModifier(GENE, g.by, g.how));
    }
    /** Returns what happened, or what is in the way with a {- in front; then nothing is used up. */
    static String take(ServerPlayer p, String g) {
        var j = PlayerPoints.journal(p);
        String race = Physiology.race(p);
        switch (g) {
            case SELF -> {
                Atom.dose(p, 0);
                for (var x : List.copyOf(p.getActiveEffects())) if (!x.getEffect().value().isBeneficial()) p.removeEffect(x.getEffect());
                j.remove("labGene");
                PlayerPoints.save(p);
                settle(p);
                if (race.equals(Undeath.GHOUL)) { Undeath.become(p, Undeath.HUMAN); }
                return "{+Your blood is as it was.} Radiation, sickness and borrowed genes are gone.";
            }
            case ELF, HALFLING -> {
                if (!Birth.humankind(race)) return "{-Only humankind can take this.}";
                if (race.equals(g)) return "{-You already are one.}";
                Birth.set(p, g);
                return "{+You are " + Birth.name(g) + " now.}";
            }
            case MAGIKA -> {
                int n = j.getIntOr("labMana", 0);
                if (n >= GROWN * MOST) return "{-Your body has no room for more.}";
                if (n < 0) {   // what a Decaying Field killed grows back first, and faster
                    int back = Math.max(5 * GROWN, PlayerPoints.manaMax(p) / 4);
                    j.putInt("labMana", Math.min(0, n + back));
                    PlayerPoints.save(p);
                    return "{+Your magikas grow back.} " + (n + back < 0 ? "**" + -(n + back) + " max Mana** is still missing." : "You are whole again.");
                }
                j.putInt("labMana", n + GROWN);
                PlayerPoints.save(p);
                return "{+" + GROWN + " more max Mana.} " + (MOST - 1 - n / GROWN) + " more can take hold.";
            }
            default -> {
                if (!GENES.containsKey(g)) return "{-It does nothing.}";
                if (j.getStringOr("labGene", "").equals(g)) return "{-You already carry it.}";
                j.putString("labGene", g);
                PlayerPoints.save(p);
                settle(p);
                return "{+" + title(g) + "}: " + GENES.get(g).does + ".";
            }
        }
    }

    static final class Syringe extends Item {
        Syringe(Properties p) { super(p); }
        /** Takes a sample. Returns what to say. */
        static String draw(ServerPlayer p, ItemStack s, LivingEntity from) {
            if (!held(s).isEmpty()) return "{-It is full.} It holds **" + title(held(s)) + "**.";
            String g = from == p ? SELF : from instanceof Player ? null : BuiltInRegistries.ENTITY_TYPE.getKey(from.getType()).toString();
            if (g == null) return "{-Only they can take their own blood.}";
            if (from != p && !GENES.containsKey(g)) return "Nothing in **" + from.getName().getString() + "** that a person could use. Try a **cat, horse, rabbit, dolphin, turtle, armadillo, cow, strider or wolf**.";
            CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putString("eterniaGene", g));
            from.hurtServer(p.level(), p.damageSources().generic(), 1);
            p.level().playSound(null, from.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, .8f, 1.5f);
            return "{+Sample taken}: **" + title(g) + "**. Use it on a **Gene Lab**.";
        }
        @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
            if (!p.isShiftKeyDown()) return InteractionResult.PASS;
            if (p instanceof ServerPlayer sp) sp.sendOverlayMessage(Emphasis.CHAT.of(draw(sp, p.getItemInHand(hand), sp)));
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            out.accept(Emphasis.CHAT.of(held(s).isEmpty() ? "Use it on an **animal**, or **sneak and use** for your own blood." : "Holds **" + title(held(s)) + "**. Use it on a **Gene Lab**."));
        }
    }
    static final class Serum extends Item {
        Serum(Properties p) { super(p); }
        @Override public Component getName(ItemStack s) { return held(s).isEmpty() ? super.getName(s) : Component.literal("Serum: " + title(held(s))); }
        @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
            if (!(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
            var s = p.getItemInHand(hand);
            String g = held(s), said = take(sp, g);
            Voice.SCIENCE.line(said).from("Laboratory").to(sp);
            if (said.startsWith("{-")) return InteractionResult.FAIL;
            s.consume(1, p);
            if (!g.equals(SELF)) p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200));   // the body needs a moment with it
            sp.level().playSound(null, p.blockPosition(), SoundEvents.HONEY_DRINK.value(), SoundSource.PLAYERS, .8f, 1.4f);
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { out.accept(Emphasis.CHAT.of(does(held(s)))); }
    }
}
