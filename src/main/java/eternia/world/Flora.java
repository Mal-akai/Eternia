package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

import java.util.EnumMap;
import java.util.Map;

/** Native flora. Existing worlds develop sparse patches without regenerating terrain. */
public final class Flora {
    private Flora() {}
    static final IntegerProperty AGE = IntegerProperty.create("age", 0, 2);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia");
    public enum Kind {
        SUNPETAL("sunpetal", "Sunpetal", .55f, 1.5f, .25f, .85f),
        FROSTBELL("frostbell", "Frostbell", -1.4f, .42f, .15f, .9f),
        RAINREED("rainreed", "Rainreed", .12f, 1.5f, .60f, 1f),
        EMBERBLOOM("emberbloom", "Emberbloom", .95f, 3f, 0f, .55f),
        MOONWORT("moonwort", "Moonwort", .05f, .85f, .25f, .9f),
        SILVERFERN("silverfern", "Silverfern", .22f, 1.1f, .40f, 1f),
        BLOODBERRY("bloodberry", "Bloodberry", .25f, 1.1f, .35f, .85f),
        MISTCAP("mistcap", "Mistcap", .05f, .85f, .65f, 1f),
        SWIFTMINT("swiftmint", "Swiftmint", .35f, 1.3f, .25f, .7f),
        IRONROOT("ironroot", "Ironroot", -.2f, 1.1f, .1f, .55f),
        CLOUDTHISTLE("cloudthistle", "Cloudthistle", -.7f, .5f, .15f, .75f),
        DAWNLOTUS("dawnlotus", "Dawnlotus", .6f, 1.7f, .75f, 1f),
        BITTERLEAF("bitterleaf", "Bitterleaf", .30f, 1.2f, .35f, .8f),
        SILTBULB("siltbulb", "Siltbulb", .15f, 1.3f, .55f, 1f),
        AZUREBLOOM("azurebloom", "Azurebloom", -.25f, .8f, .30f, .85f),
        SOULCLOVER("soulclover", "Soulclover", .15f, .85f, .45f, .9f);
        public final String id, label;
        final float low, high, dry, wet;
        Kind(String id, String label, float low, float high, float dry, float wet) {
            this.id=id; this.label=label; this.low=low; this.high=high; this.dry=dry; this.wet=wet;
        }
        boolean thrives(float temp,float moisture) { return temp>=low && temp<=high && moisture>=dry && moisture<=wet; }
    }
    private static final Map<Kind, DeferredBlock<WildPlant>> PLANTS = new EnumMap<>(Kind.class);
    private static final java.util.List<DeferredItem<Item>> REMEDIES = new java.util.ArrayList<>();
    static void remedy(String id,java.util.function.Supplier<MobEffectInstance> effect){
        REMEDIES.add(ITEMS.registerItem(id,Item::new,()->new Item.Properties().stacksTo(16).usingConvertsTo(Items.GLASS_BOTTLE)
            .component(DataComponents.CONSUMABLE,Consumables.defaultDrink().onConsume(new ApplyStatusEffectsConsumeEffect(effect.get())).build())));
    }
    /** Each prepared herb has a real use and a fixed effect, never a permanent stat increase. */
    enum Preparation {
        BLOODBERRY_JAM("bloodberry_jam","Regeneration I • 8 seconds",false),
        MISTCAP_STEW("mistcap_stew","Night Vision • 90 seconds",false),
        SWIFTMINT_TEA("swiftmint_tea","Speed I • 45 seconds",true),
        IRONROOT_BROTH("ironroot_broth","Haste I • 45 seconds",true),
        CLOUDTHISTLE_TEA("cloudthistle_tea","Slow Falling • 30 seconds",true),
        DAWNLOTUS_DRAUGHT("dawnlotus_draught","Absorption I • 45 seconds",true),
        BITTERLEAF_SALVE("bitterleaf_salve","Clears Poison and Nausea",true),
        SILTBULB_ROAST("siltbulb_roast","Restores 10% max Stamina (up to 30)",false),
        AZUREBLOOM_ESSENCE("azurebloom_essence","Monarch: restores 8% max Mana (up to 40)",true),
        SOULCLOVER_ELIXIR("soulclover_elixir","Free soul: restores 0.5% max Tao (no growth)",true),
        EMBERBLOOM_INFUSION("emberbloom_infusion","Fire Resistance • 45 seconds",true),
        MOONWORT_TEA("moonwort_tea","Invisibility • 20 seconds",true),
        SILVERFERN_SALVE("silverfern_salve","Clears Wither and Blindness",true);
        final String id,description;final boolean drink;
        Preparation(String id,String description,boolean drink){this.id=id;this.description=description;this.drink=drink;}
        MobEffectInstance effect(){return switch(this){
            case BLOODBERRY_JAM->new MobEffectInstance(MobEffects.REGENERATION,160,0);
            case MISTCAP_STEW->new MobEffectInstance(MobEffects.NIGHT_VISION,1800,0);
            case SWIFTMINT_TEA->new MobEffectInstance(MobEffects.SPEED,900,0);
            case IRONROOT_BROTH->new MobEffectInstance(MobEffects.HASTE,900,0);
            case CLOUDTHISTLE_TEA->new MobEffectInstance(MobEffects.SLOW_FALLING,600,0);
            case DAWNLOTUS_DRAUGHT->new MobEffectInstance(MobEffects.ABSORPTION,900,0);
            case EMBERBLOOM_INFUSION->new MobEffectInstance(MobEffects.FIRE_RESISTANCE,900,0);
            case MOONWORT_TEA->new MobEffectInstance(MobEffects.INVISIBILITY,400,0);
            default->null;
        };}
        void apply(net.minecraft.server.level.ServerPlayer p){
            var effect=effect();if(effect!=null)p.addEffect(effect);
            switch(this){
                case BITTERLEAF_SALVE->{p.removeEffect(MobEffects.POISON);p.removeEffect(MobEffects.NAUSEA);}
                case SILVERFERN_SALVE->{p.removeEffect(MobEffects.WITHER);p.removeEffect(MobEffects.BLINDNESS);}
                case SILTBULB_ROAST->eternia.artisans.PlayerPoints.restoreStamina(p,Math.min(30,(int)Math.ceil(eternia.artisans.PlayerPoints.staminaMax(p)*.10)));
                case AZUREBLOOM_ESSENCE->{if(eternia.artisans.PlayerPoints.monarch(p))eternia.artisans.PlayerPoints.restoreMana(p,Math.min(40,(int)Math.ceil(eternia.artisans.PlayerPoints.manaMax(p)*.08)));}
                case SOULCLOVER_ELIXIR->{if(!eternia.artisans.PlayerPoints.sealed(p))eternia.artisans.PlayerPoints.restoreTao(p,.005);}
                default->{}
            }
        }
    }
    private static final Map<Preparation,DeferredItem<Herbal>> PREPARED=new EnumMap<>(Preparation.class);
    static class Herbal extends Item {
        final Preparation preparation;
        Herbal(Properties p,Preparation preparation){super(p);this.preparation=preparation;}
        @Override public ItemStack finishUsingItem(ItemStack stack,Level level,net.minecraft.world.entity.LivingEntity who){
            var result=super.finishUsingItem(stack,level,who);
            if(who instanceof net.minecraft.server.level.ServerPlayer p)preparation.apply(p);
            return result;
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext context,net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> lines,net.minecraft.world.item.TooltipFlag flag){
            lines.accept(Component.literal(preparation.description).withColor(0x9cd7b4));
        }
    }
    static {
        for (Kind kind : Kind.values()) {
            var block = BLOCKS.registerBlock(kind.id, properties -> new WildPlant(properties, kind),
                () -> BlockBehaviour.Properties.of().noCollision().noOcclusion().instabreak().sound(SoundType.GRASS).randomTicks());
            PLANTS.put(kind, block); ITEMS.registerSimpleBlockItem(block);
        }
        remedy("sunpetal_remedy",()->new MobEffectInstance(MobEffects.REGENERATION,120,0));
        remedy("frostbell_tonic",()->new MobEffectInstance(MobEffects.FIRE_RESISTANCE,400,0));
        remedy("rainreed_draught",()->new MobEffectInstance(MobEffects.WATER_BREATHING,600,0));
        for(var prep:Preparation.values())PREPARED.put(prep,ITEMS.registerItem(prep.id,p->new Herbal(p,prep),()->{
            var props=new Item.Properties().stacksTo(16);
            if(prep.drink)return props.usingConvertsTo(Items.GLASS_BOTTLE).component(DataComponents.CONSUMABLE,Consumables.defaultDrink().build());
            props.food(new net.minecraft.world.food.FoodProperties(2,.6f,true));
            if(prep==Preparation.MISTCAP_STEW)props.usingConvertsTo(Items.BOWL);
            return props;
        }));
    }
    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus);
        TABS.register("flora", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.eternia.flora"))
            .icon(() -> new ItemStack(PLANTS.get(Kind.SUNPETAL).get()))
            .displayItems((params,out) -> {PLANTS.values().forEach(b -> out.accept(b.get()));REMEDIES.forEach(item->out.accept(item.get()));PREPARED.values().forEach(item->out.accept(item.get()));}).build());
        TABS.register(bus);
    }
    static ItemStack prepared(Preparation prep){return new ItemStack(PREPARED.get(prep).get());}
    static BlockState state(Kind k,int age) { return PLANTS.get(k).get().defaultBlockState().setValue(AGE,age); }
    static boolean soil(BlockState s) {
        return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.PODZOL) || s.is(Blocks.ROOTED_DIRT) || s.is(BlockTags.DIRT) || s.is(Blocks.SAND) || s.is(Blocks.RED_SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.MUD);
    }
    static boolean fits(ServerLevel l,BlockPos pos,Kind k) {
        if (!Loaded.at(l, pos) || pos.getY() >= l.getMaxY()-1 || !l.getBlockState(pos).isAir()
            || !soil(l.getBlockState(pos.below())) || !l.canSeeSky(pos) || !Seasons.natural(l,pos.below())) return false;
        return k == Kind.EMBERBLOOM || !l.getBlockState(pos.below()).is(Blocks.SAND) && !l.getBlockState(pos.below()).is(Blocks.RED_SAND);
    }
    /** Habitats react to both current climate and moisture accumulated in the region. */
    static boolean habitat(ServerLevel l,BlockPos pos,Kind k,float moisture) {
        float t=Seasons.temperature(l,pos);
        if (!k.thrives(t,moisture)) return false;
        if (k == Kind.RAINREED || k == Kind.DAWNLOTUS || k == Kind.SILTBULB) {
            if (l.getBlockState(pos.below()).is(Blocks.MUD)) return true;
            for (Direction d:Direction.Plane.HORIZONTAL)
                if (Loaded.at(l, pos.below().relative(d)) && l.getBlockState(pos.below().relative(d)).is(Blocks.WATER)) return true;
            return false;
        }
        return true;
    }
    /** Low-rate pioneer growth. Existing plants are not overwritten, and a patch never crowds out the forest. */
    static void column(ServerLevel l,BlockPos pos) {
        SpiritGarden.wild(l,pos);
        if (Seasons.RNG.nextInt(180)!=0 || !l.getBlockState(pos).isAir()) return;
        float moisture = SoilMoisture.sample(l,pos);
        Kind[] kinds = Kind.values();
        int start=Seasons.RNG.nextInt(kinds.length);
        for(int n=0;n<kinds.length;n++){
            Kind k=kinds[(start+n)%kinds.length];
            if (!fits(l,pos,k) || !habitat(l,pos,k,moisture)) continue;
            if((k==Kind.SOULCLOVER||k==Kind.AZUREBLOOM||k==Kind.DAWNLOTUS)&&Seasons.RNG.nextInt(4)!=0)continue;
            int count=0;
            for(BlockPos q:BlockPos.betweenClosed(pos.offset(-3,-1,-3),pos.offset(3,1,3))) {
                if(!Loaded.at(l, q)) return;
                if(l.getBlockState(q).getBlock() instanceof WildPlant) count++;
            }
            if(count<3) l.setBlockAndUpdate(pos,state(k,0));
            return;
        }
    }
    /** A hand-placed mature sample near the tester. No block is overwritten. */
    static BlockPos sample(ServerLevel l,BlockPos center,Kind k) {
        for(int r=2;r<=10;r++) for(int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
            BlockPos q=center.offset(dx,0,dz);
            if(!Loaded.at(l, q))continue;
            BlockPos top=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
            if(Math.abs(top.getY()-center.getY())>5 || !fits(l,top,k))continue;
            if(l.setBlockAndUpdate(top,state(k,2)))return top;
        }
        return null;
    }
    /** A wild plant that can still grow. */
    static boolean ripens(BlockState s) { return s.getBlock() instanceof WildPlant && s.getValue(AGE)<2; }
    static boolean ripen(ServerLevel l,BlockPos p) { var s=l.getBlockState(p); return ripens(s) && l.setBlockAndUpdate(p,s.setValue(AGE,s.getValue(AGE)+1)); }
    /** A ripe wild plant, the only kind that gives anything. */
    public static boolean ripe(BlockState s) { return s.getBlock() instanceof WildPlant && s.getValue(AGE)==2; }
    static class WildPlant extends Block {
        final Kind kind;
        WildPlant(BlockBehaviour.Properties p,Kind kind){super(p);this.kind=kind;registerDefaultState(stateDefinition.any().setValue(AGE,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(AGE);}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){return soil(l.getBlockState(p.below()));}
        // The 26.3 loot registry no longer has block_state_property. Filter maturity here before invoking the table.
        @Override protected java.util.List<ItemStack> getDrops(BlockState s,net.minecraft.world.level.storage.loot.LootParams.Builder params){
            return s.getValue(AGE)==2?super.getDrops(s,params):java.util.List.of();
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
            return switch(s.getValue(AGE)){case 0->Block.box(4,0,4,12,5,12);case 1->Block.box(3,0,3,13,10,13);default->Block.box(2,0,2,14,15,14);};
        }
        @Override protected void randomTick(BlockState s,ServerLevel l,BlockPos p,RandomSource rng){
            if(!s.canSurvive(l,p)){l.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());return;}
            if(l.dimension()!=Level.OVERWORLD)return;
            float moisture=SoilMoisture.sample(l,p);
            int age=s.getValue(AGE);
            if(habitat(l,p,kind,moisture) && l.getMaxLocalRawBrightness(p)>=9) {
                if(age<2 && rng.nextInt(2)==0)l.setBlockAndUpdate(p,s.setValue(AGE,age+1));
            } else if(age>0 && Seasons.natural(l,p.below()) && rng.nextInt(6)==0)
                l.setBlockAndUpdate(p,s.setValue(AGE,age-1));
        }
    }
}
