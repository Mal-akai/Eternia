package eternia.folk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import eternia.family.Kin;
import eternia.life.Folk;
import eternia.life.Souls;
import eternia.look.Gene;
import eternia.power.Stats;
import eternia.power.Vitals;
import eternia.race.BeastKind;
import eternia.race.Births;
import eternia.race.Blood;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * What a villager is (GOD/Noxys, 2 Jan 2027: the villagers should "count as a race within the mod", with "there own stats
 * and mana and tao", and "replace all the other villagers that spawn"). Minecraft's villagers stay what they are
 * underneath, so trades, jobs, raids and cures work as ever; this gives each of them a race, the six scores of D&D, a face
 * and a body, and everybody sees a person. The same for people of the cities, travelling traders and zombie villagers.
 * It goes with them through undeath and back. Their Tao is their soul, see {@link Souls}. Numbers: docs/PEOPLE.md. PROVISIONAL.
 *
 * @param blood   which beast, dragon or demon; empty for everybody else
 * @param scores  six scores from 3 to 20, five bits each
 * @param look    a packed {@link Look}; people of the cities keep their own
 */
public record Being(String race, String blood, int scores, int look, int genes, float size) {
    public static final Being NOBODY = new Being("", "", 0, 0, 0, 1);
    private static final MapCodec<Being> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("race").forGetter(Being::race), Codec.STRING.optionalFieldOf("blood", "").forGetter(Being::blood),
        Codec.INT.fieldOf("scores").forGetter(Being::scores), Codec.INT.fieldOf("look").forGetter(Being::look), Codec.INT.optionalFieldOf("genes", 0).forGetter(Being::genes), Codec.FLOAT.fieldOf("size").forGetter(Being::size)).apply(i, Being::new));
    private static final StreamCodec<io.netty.buffer.ByteBuf, Being> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Being::race, ByteBufCodecs.STRING_UTF8, Being::blood, ByteBufCodecs.INT, Being::scores, ByteBufCodecs.INT, Being::look, ByteBufCodecs.INT, Being::genes, ByteBufCodecs.FLOAT, Being::size, Being::new);
    private static final Supplier<AttachmentType<Being>> TYPE = Souls.ATTACHMENTS.register("being", () -> AttachmentType.builder(() -> NOBODY).serialize(CODEC, b -> !b.nobody()).sync(STREAM).copyOnDeath().build());
    private static final Identifier BODY = Identifier.fromNamespaceAndPath("eternia", "being");

    /** In a hundred villagers born to nobody, and the last of a thousand. Everybody else is human. */
    static final int ELVES = 9, HALFLINGS = 9, BEASTS = 4;
    /** What a spell of healing costs, how far it reaches, and the Intelligence that is enough to teach yourself. */
    static final int SPELL = 15, REACH = 8, GIFT = 14;

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOW, (EntityJoinLevelEvent e) -> { if (e.getLevel() instanceof ServerLevel && e.getEntity() instanceof LivingEntity v && is(v)) settle(v); });
        bus.addListener(EventPriority.LOWEST, (LivingConversionEvent.Post e) -> { if (is(e.getOutcome()) && !e.getOutcome().level().isClientSide()) settle(e.getOutcome()); });
        bus.addListener((EntityTickEvent.Post e) -> { if (e.getEntity() instanceof AbstractVillager v && (v.tickCount + v.getId()) % 20 == 0 && v.isAlive() && v.level() instanceof ServerLevel l) second(l, v); });
    }

    public static boolean is(LivingEntity e) { return e instanceof AbstractVillager || e instanceof ZombieVillager; }
    public boolean nobody() { return race.isEmpty(); }
    /** What is known of them already. On a player's screen too. */
    public static Being seen(LivingEntity e) { return e.getData(TYPE.get()); }
    /** Who they are, decided the first time anybody asks. */
    public static Being of(LivingEntity e) {
        var b = seen(e); if (!b.nobody()) return b;
        b = e instanceof Citizen c ? city(c) : e instanceof Villager v && v.isBaby() && parents(v) instanceof Being[] two ? child(two[0], two[1], v.getRandom()) : roll(seeded(e), Folk.birth(e));
        e.setData(TYPE.get(), b); return b;
    }
    public static void set(LivingEntity e, Being b) { e.setData(TYPE.get(), b); body(e, b); }

    private static void settle(LivingEntity e) { boolean fresh = seen(e).nobody(); body(e, of(e)); if (fresh) e.setHealth(e.getMaxHealth()); }
    private static RandomSource seeded(LivingEntity e) { return RandomSource.create(e.getUUID().getMostSignificantBits() * 31 ^ e.getUUID().getLeastSignificantBits()); }

    // ---- who is born ----

    static Being roll(RandomSource r, Folk.Birth birth) {
        int n = r.nextInt(1000); String race = n < ELVES * 10 ? "elf" : n < (ELVES + HALFLINGS) * 10 ? "halfling" : n < (ELVES + HALFLINGS + BEASTS) * 10 ? "beast" : n == 998 ? "dragon" : n == 999 ? "demon" : "human";
        String blood = switch (race) { case "beast" -> pick(r); case "dragon" -> new String[] {"fire", "water", "ice", "air"}[r.nextInt(4)]; default -> ""; };
        boolean elf = race.equals("elf");
        return new Being(race, blood, pack(scores(r, race, birth)), Look.roll(r, new String[] {"tunic", "gown", "patched", "tunic"}[r.nextInt(4)], -1, elf, false, r.nextInt(7) == 0).pack(), r.nextInt(8) == 0 ? Gene.roll(r) : 0, tall(race, r));
    }
    /** One of the beasts this world still has on its wheel. */
    private static String pick(RandomSource r) { int n = r.nextInt(100); for (var x : Births.chances(BeastKind.RACE).entrySet()) if ((n -= x.getValue()) < 0) return x.getKey(); return BeastKind.CATFOLK.id(); }
    private static float tall(String race, RandomSource r) { return (race.equals("halfling") ? .72f : race.equals("elf") ? .99f : .92f) + r.nextInt(7) / 100f; }

    /** Common people are common in everything: 7 to 13. The gifted and the heroes are not. Then what their race is known for. */
    static int[] scores(RandomSource r, String race, Folk.Birth birth) {
        int[] s;
        if (birth == Folk.Birth.COMMONER) { s = new int[6]; for (int i = 0; i < 6; i++) s[i] = Math.clamp(3 + r.nextInt(6) + r.nextInt(6) + r.nextInt(6), 7, 13); }
        else { s = Kin.scores(r); for (int i = 0; i < 6; i++) s[i] = Math.max(birth == Folk.Birth.HERO ? 13 : 9, s[i] + (birth == Folk.Birth.HERO ? 4 : 1)); }
        int[] more = switch (race) { case "elf" -> new int[] {0, 2, 0, 1, 0, 0}; case "halfling" -> new int[] {0, 2, 0, 0, 0, 1}; case "beast" -> new int[] {2, 0, 1, 0, 0, 0}; case "dragon" -> new int[] {2, 0, 0, 0, 0, 1}; case "demon" -> new int[] {0, 0, 0, 1, 0, 2}; default -> new int[6]; };
        for (int i = 0; i < 6; i++) s[i] = Math.clamp(s[i] + more[i], 3, 20);
        return s;
    }
    /** A child of two villagers, told apart from any other baby by the two standing over it who have just had one. */
    private static Being[] parents(Villager baby) {
        for (var a : baby.level().getEntitiesOfClass(Villager.class, baby.getBoundingBox().inflate(1), a -> a != baby && a.getAge() > 5900))
            if (a.getBrain().getMemory(MemoryModuleType.BREED_TARGET).orElse(null) instanceof Villager b && b.getAge() > 5900) return new Being[] {of(a), of(b)};
        return null;
    }
    static Being child(Being a, Being b, RandomSource r) {
        boolean mixed = (a.race + b.race).matches("elfhalfling|halflingelf") && r.nextInt(5) == 0; var from = r.nextBoolean() ? a : b; String race = mixed ? "human" : from.race;
        return new Being(race, mixed ? "" : from.blood, pack(Kin.scores(a.all(), b.all(), r)), Kin.look(a.look, b.look, race.equals("elf"), r), Gene.child(a.genes, b.genes, r), tall(race, r));
    }
    /** Somebody of a city: their body already shows what they are. */
    private static Being city(Citizen c) { var l = Look.of(c.look()); return city(c, l.ears() ? "elf" : c.getScale() < .85 && !c.who().role().equals("child") ? "halfling" : "human", RandomSource.create(c.who().key().hashCode() * 0x9E3779B97F4A7C15L)); }
    private static Being city(Citizen c, String race, RandomSource r) { return new Being(race, "", pack(scores(r, race, Folk.birth(c))), 0, 0, c.getScale()); }
    /** A relative, whose family keeps the rest. */
    public static Being kin(String race, String blood, int[] scores, double size) { return new Being(race, blood, pack(scores), 0, 0, (float) size); }
    /** For those who make people up and know what they made. */
    static void city(Citizen c, String race) { set(c, city(c, race, RandomSource.create(c.who().key().hashCode() * 0x9E3779B97F4A7C15L))); }

    // ---- the six scores ----

    static int pack(int[] s) { int n = 0; for (int i = 0; i < 6; i++) n |= s[i] << i * 5; return n; }
    public int[] all() { var s = new int[6]; for (int i = 0; i < 6; i++) s[i] = scores >> i * 5 & 31; return s; }
    public int score(Kin.Score s) { return scores >> s.ordinal() * 5 & 31; }
    public int mod(Kin.Score s) { return Math.floorDiv(score(s) - 10, 2); }

    /** "an elf", "a catfolk", "a human". */
    public String called() { String t = title(); return ("aeiou".indexOf(t.charAt(0)) >= 0 ? "an " : "a ") + t; }
    public String title() { return switch (race) { case "beast" -> BeastKind.of(blood) == null ? "beastkind" : BeastKind.of(blood).title.toLowerCase(Locale.ROOT); case "dragon" -> "half-dragon"; case "demon" -> "cambion"; default -> race; }; }
    /** What their race shows on them, as {@link Citizen#marks}. */
    public String marks() { return race.equals("dragon") || race.equals("demon") || race.equals("beast") ? race + ":" + Blood.element(blood) : ""; }

    // ---- what it does ----

    static int mana(Being b, Folk.Birth birth) { int base = 30 + 5 * b.mod(Kin.Score.INT) + switch (b.race) { case "elf" -> 20; case "dragon", "demon" -> 40; default -> 0; }; return Math.round(Math.max(10, base) * strong(birth)); }
    static int stamina(Being b, Folk.Birth birth) { return Math.round(Math.max(20, 50 + 5 * b.mod(Kin.Score.CON) + (b.race.equals("beast") ? 15 : 0)) * strong(birth)); }
    private static float strong(Folk.Birth birth) { return switch (birth) { case COMMONER -> 1; case GIFTED -> 2.5f; case HERO -> 6; }; }

    private static void body(LivingEntity e, Being b) {
        if (!(e instanceof Citizen)) e.getAttribute(Attributes.SCALE).setBaseValue(b.size);
        var birth = Folk.birth(e);
        base(e, Stats.MAX_MANA, mana(b, birth)); base(e, Stats.MAX_STAMINA, stamina(b, birth));
        if (e instanceof Citizen c && !c.kin().isEmpty()) return;   // their family gives them their health
        mod(e, Attributes.MAX_HEALTH, 2 * b.mod(Kin.Score.CON), AttributeModifier.Operation.ADD_VALUE);
        mod(e, Attributes.ATTACK_DAMAGE, .5 * b.mod(Kin.Score.STR), AttributeModifier.Operation.ADD_VALUE);
        mod(e, Attributes.MOVEMENT_SPEED, .02 * b.mod(Kin.Score.DEX), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (e.getHealth() > e.getMaxHealth()) e.setHealth(e.getMaxHealth());
    }
    private static void base(LivingEntity e, Holder<Attribute> a, double v) { if (e.getAttribute(a) != null) e.getAttribute(a).setBaseValue(v); }
    private static void mod(LivingEntity e, Holder<Attribute> a, double v, AttributeModifier.Operation op) { if (e.getAttribute(a) != null) e.getAttribute(a).addOrReplacePermanentModifier(new AttributeModifier(BODY, v, op)); }

    /** Clerics learn healing; whoever is clever enough has taught it to themselves. */
    public static boolean heals(AbstractVillager v) { return v instanceof Villager w && !v.isBaby() && (w.getVillagerData().profession().is(VillagerProfession.CLERIC) || of(v).score(Kin.Score.INT) >= GIFT); }

    static void second(ServerLevel l, AbstractVillager v) {
        var pool = Vitals.of(v);
        if (pool.stamina() < pool.maxStamina()) pool.setStamina(pool.stamina() + 2);
        if (pool.mana() < pool.maxMana()) pool.setMana(pool.mana() + .5);
        if (!(v instanceof Villager w) || v.isSleeping() || v.isTrading() || pool.mana() < SPELL || (v.tickCount + v.getId()) % 60 != 0 || !heals(v)) return;
        LivingEntity hurt = null;
        for (var t : l.getEntitiesOfClass(LivingEntity.class, v.getBoundingBox().inflate(REACH), t -> t.isAlive() && needs(w, t))) if (hurt == null || t.getHealth() / t.getMaxHealth() < hurt.getHealth() / hurt.getMaxHealth()) hurt = t;
        if (hurt == null || !pool.spendMana(SPELL)) return;
        hurt.heal(4 + Math.max(0, of(v).mod(Kin.Score.WIS)));
        v.getLookControl().setLookAt(hurt, 60, 30);
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER, hurt.getX(), hurt.getY() + hurt.getBbHeight() * .6, hurt.getZ(), 12, .35, .5, .35, 0);
        l.playSound(null, hurt.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, .8f, 1.3f);
    }
    /** Neighbours with any real wound, and players they have nothing against once it is serious. */
    private static boolean needs(Villager v, LivingEntity t) {
        if (t instanceof ServerPlayer p) return p.getHealth() < p.getMaxHealth() * .5f && !p.isCreative() && !p.isSpectator() && v.getPlayerReputation(p) >= 0 && v.hasLineOfSight(p);
        return t instanceof AbstractVillager && t.getHealth() < t.getMaxHealth() - 2 && v.hasLineOfSight(t);
    }

    // ---- what others see ----

    /** What they wear: their trade's clothes, or what the land they live in asks for. */
    public static int dressed(int look, VillagerData data, boolean baby) {
        var l = Look.of(look); var key = BuiltInRegistries.VILLAGER_PROFESSION.getKey(data.profession().value()); String land = data.type().unwrapKey().map(k -> k.identifier().getPath()).orElse("plains");
        String suit = switch (baby || key == null ? "none" : key.getPath()) {
            case "farmer" -> "farmer"; case "fisherman" -> "sailor"; case "fletcher" -> "hunter"; case "librarian" -> "scholar"; case "cleric" -> "healer"; case "cartographer" -> "clerk"; case "armorer", "toolsmith", "weaponsmith" -> "smith"; case "butcher", "leatherworker" -> "aproned"; case "mason" -> "forgecoat"; case "shepherd" -> land.equals("snow") || land.equals("taiga") ? "winterwool" : "merchant"; case "nitwit" -> "patched";
            default -> switch (land) { case "snow" -> "winterwool"; case "taiga" -> "coat"; case "desert" -> "robe"; case "swamp" -> "oilcoat"; default -> Look.SUITS[l.suit()]; }; };
        return new Look(l.skin(), baby && l.hair() == 6 ? 0 : l.hair(), l.colour(), l.eyes(), baby ? 0 : l.beard(), Look.suit(suit), l.dye(), l.ears(), 0).pack();
    }

    /** What they say when somebody asks who they are. */
    static String about(AbstractVillager v) {
        var b = of(v); var pool = Vitals.of(v); var soul = Souls.of(v); var birth = Folk.birth(v); var out = new StringBuilder();
        out.append("I'm **").append(b.called()).append("**, ").append(switch (birth) { case COMMONER -> "and nobody special. I like it that way."; case GIFTED -> "and {+stronger than most}. I was born like this."; case HERO -> "and... {+people tell stories about me.} Most of them are true."; });
        if (heals(v)) out.append(" I know **a little healing**.");
        out.append("\n**Health** ").append(Math.round(v.getMaxHealth())).append("  **Mana** ").append(Math.round(pool.mana())).append("/").append(Math.round(pool.maxMana())).append("  **Stamina** ").append(Math.round(pool.maxStamina())).append("  **Tao** ").append(soul.current()).append("\n");
        for (var s : Kin.Score.values()) out.append("**").append(s.title.substring(0, 3)).append("** ").append(b.score(s)).append(s == Kin.Score.CHA ? "" : "  ");
        return out.toString();
    }
}
