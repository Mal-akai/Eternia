package eternia.world;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.building.Building;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.*;

/** Decorative and energy-bearing flora. Auras are sampled per player, never per planted block. */
public final class SpiritGarden {
    private SpiritGarden(){}
    enum Kind {
        GOLD("golden_sun_bush"), TAO("tao_lotus"), MANA("magika_orchid"), VITAL("vital_fern"), MIASMA("miasma_fern"),
        MONSTERA("monstera"), PALM("parlor_palm"), IVY("trailing_ivy"), FLOWER("bougainvillea"), OLIVE("olive_shrub"), CYPRESS("young_cypress"), LAVENDER("lavender"), JASMINE("white_jasmine"), HIBISCUS("hibiscus"), HOSTA("garden_hosta");
        final String id;Kind(String id){this.id=id;}
        boolean energy(){return ordinal()>0&&ordinal()<=4;}
        boolean decorative(){return ordinal()>=5;}
    }
    private static final IntegerProperty FRUIT=IntegerProperty.create("age",0,2);
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("eternia");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,"eternia");
    private static final EnumMap<Kind,DeferredBlock<GardenPlant>> PLANTS=new EnumMap<>(Kind.class);
    private static final DeferredItem<SunDrop> BERRY=ITEMS.registerItem("golden_sun_drop",SunDrop::new,
        ()->new Item.Properties().food(new FoodProperties(2,.5f,true)).rarity(Rarity.RARE));
    public static void register(IEventBus bus){
        for(Kind k:Kind.values()){
            var b=BLOCKS.registerBlock(k.id,p->k==Kind.GOLD?new SunBush(p):new GardenPlant(p,k),
                ()->{var p=BlockBehaviour.Properties.of().noCollision().noOcclusion().instabreak().sound(SoundType.GRASS);return p.randomTicks();});
            PLANTS.put(k,b);ITEMS.registerSimpleBlockItem(b);
        }
        BLOCKS.register(bus);ITEMS.register(bus);
        TABS.register("spirit_garden",()->CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.spirit_garden"))
            .icon(()->new ItemStack(BERRY.get())).displayItems((p,out)->{PLANTS.values().forEach(b->out.accept(b.get()));out.accept(BERRY.get());}).build());
        TABS.register(bus);
        NeoForge.EVENT_BUS.addListener(SpiritGarden::aura);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemTooltipEvent e)->{
            for(Kind k:Kind.values())if(e.getItemStack().is(PLANTS.get(k).get().asItem())){
                String msg=switch(k){
                    case GOLD->"Rare fruit: harvest ripe berries, then allow natural regrowth.";
                    case TAO->"Living aura: restores a little unsealed Tao.";
                    case MANA->"Living aura: restores Mana to those with Monarch access.";
                    case VITAL->"Living aura: restores Stamina.";
                    case MIASMA->"Living aura: absorbs poison from nearby characters.";
                    default->"Decorative foliage. Place on soil or a planter.";
                };
                e.getToolTip().add(Component.literal(msg).withColor(0xffa9d29b));
                if(k.energy())e.getToolTip().add(Component.literal("5-block range, 10-second pulse; same plant types do not stack."));
                break;
            }
        });
    }
    public static BlockState decoration(String id){
        for(Kind k:Kind.values())if(k.id.equals(id)&&k.decorative())return PLANTS.get(k).get().defaultBlockState();
        throw new IllegalArgumentException(id);
    }
    static boolean soil(LevelReader l,BlockPos p){
        var s=l.getBlockState(p.below());return Flora.soil(s)||s.is(Blocks.FARMLAND)||sunk(s)>0;
    }
    /** How far below the top of its block the earth of a planter lies, in sixteenths. Its plant is drawn and outlined that much lower, or it floats. */
    static int sunk(BlockState pot){return pot.is(Building.block("stone_planter"))?7:pot.is(Building.block("ceramic_flower_box"))?10:0;}
    static class GardenPlant extends Block{
        final Kind kind;
        GardenPlant(Properties p,Kind kind){super(p);this.kind=kind;}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){return soil(l,p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){int d=sunk(l.getBlockState(p.below()));return box(2,-d,2,14,15-d,14);}
        @Override protected void randomTick(BlockState s,ServerLevel l,BlockPos p,RandomSource rng){
            if(!soil(l,p))l.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());
        }
    }
    static final class SunBush extends GardenPlant{
        SunBush(Properties p){super(p,Kind.GOLD);registerDefaultState(defaultBlockState().setValue(FRUIT,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FRUIT);}
        @Override protected void randomTick(BlockState s,ServerLevel l,BlockPos p,RandomSource rng){
            if(!soil(l,p)){l.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());return;}
            int age=s.getValue(FRUIT);
            if(age<2&&l.dimension()==Level.OVERWORLD&&l.getMaxLocalRawBrightness(p)>=9
                &&Seasons.temperature(l,p)>=.5f&&SoilMoisture.sample(l,p)>=.35f&&rng.nextInt(8)==0)
                l.setBlockAndUpdate(p,s.setValue(FRUIT,age+1));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(s.getValue(FRUIT)!=2)return InteractionResult.PASS;
            if(player instanceof ServerPlayer p&&level instanceof ServerLevel l){
                if(p.isCreative()||p.isSpectator())return InteractionResult.FAIL;
                // Reset first. Breaking/moving the bush never yields a berry or retains fruit age.
                if(!l.setBlockAndUpdate(pos,s.setValue(FRUIT,0)))return InteractionResult.FAIL;
                var stack=new ItemStack(BERRY.get());p.getInventory().add(stack);if(!stack.isEmpty())p.spawnAtLocation(l,stack);
            }
            return InteractionResult.SUCCESS;
        }
    }
    static final class SunDrop extends Item{
        SunDrop(Properties p){super(p);}
        @Override public InteractionResult use(Level l,Player p,InteractionHand hand){
            if(p instanceof ServerPlayer sp&&!PlayerPoints.canEatSunDrop(sp)){
                sp.sendSystemMessage(Component.literal("Only a living character with room in its point ledger can absorb this berry."),true);return InteractionResult.FAIL;
            }
            return super.use(l,p,hand);
        }
        @Override public ItemStack finishUsingItem(ItemStack s,Level l,LivingEntity who){
            if(who instanceof ServerPlayer p){
                if(!PlayerPoints.canEatSunDrop(p))return s;
                var result=super.finishUsingItem(s,l,who);
                var grant=PlayerPoints.goldenSunDrop(p);
                Voice.SOUL.say("It tastes like summer", "{++"+grant.physical()+" Physical Point}, {++"+grant.magika()+" Magika Point}"+(grant.dormant()?" (stored until you have a Monarch)":"")+".").from("Golden Sun Drop").to(p);
                return result;
            }
            // Only players can receive the benefit.
            return super.finishUsingItem(s,l,who);
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,TooltipDisplay display,java.util.function.Consumer<Component> lines,TooltipFlag flag){
            lines.accept(Component.literal("+1 permanent Physical Point and +1 permanent Magika Point").withColor(0xffe2b957));
            lines.accept(Component.literal("No XP, Tao or training cost. Magika remains dormant without a Monarch."));
        }
    }
    private static final class Sites extends SavedData{
        static final SavedDataType<Sites> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia","golden_sun_sites"),Sites::new,CompoundTag.CODEC.xmap(Sites::load,Sites::save),null);
        final Set<Long> used=new HashSet<>();
        static Sites load(CompoundTag t){var s=new Sites();for(long k:t.getLongArray("used").orElse(new long[0]))s.used.add(k);return s;}
        CompoundTag save(){var t=new CompoundTag();t.putLongArray("used",used.stream().mapToLong(Long::longValue).toArray());return t;}
    }
    static long chunkKey(BlockPos p){return ((long)(p.getX()>>4)<<32)|((p.getZ()>>4)&0xffffffffL);}
    static boolean rareChunk(long seed,long key){
        long h=(key^seed)*0x9e3779b97f4a7c15L;h=(h^(h>>>30))*0xbf58476d1ce4e5b9L;h=(h^(h>>>27))*0x94d049bb133111ebL;return Math.floorMod(h^(h>>>31),48)==0;
    }
    /** Called by the normal budgeted Living World sampler. One found golden bush per eligible chunk. */
    static void wild(ServerLevel l,BlockPos p){
        if(Seasons.RNG.nextInt(1200)!=0||eternia.city.Capital.intersects(l,p,16)||!l.getBlockState(p).isAir()||!Flora.soil(l.getBlockState(p.below())))return;
        if(!Flora.fits(l,p,Flora.Kind.SUNPETAL))return;
        float t=Seasons.temperature(l,p),wet=SoilMoisture.sample(l,p);
        if(t<.5f||wet<.35f)return;
        long key=chunkKey(p);
        if(rareChunk(l.getSeed(),key)){
            var sites=l.getDataStorage().computeIfAbsent(Sites.TYPE);
            if(!sites.used.contains(key)&&l.setBlockAndUpdate(p,PLANTS.get(Kind.GOLD).get().defaultBlockState().setValue(FRUIT,2))){
                sites.used.add(key);sites.setDirty();return;
            }
        }
        for(BlockPos q:BlockPos.betweenClosed(p.offset(-3,-1,-3),p.offset(3,1,3)))if(!Loaded.at(l, q)||l.getBlockState(q).getBlock() instanceof GardenPlant)return;
        Kind k=Kind.values()[1+Seasons.RNG.nextInt(4)];
        l.setBlockAndUpdate(p,PLANTS.get(k).get().defaultBlockState());
    }
    private static void aura(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p.isCreative()||p.isSpectator()||!p.isAlive()||eternia.creation.Creation.pending(p)||p.level().dimension()!=Level.OVERWORLD)return;
        if((p.tickCount+Math.floorMod(p.getUUID().hashCode(),200))%200!=0)return;
        ServerLevel l=p.level();BlockPos center=p.blockPosition();EnumSet<Kind> found=EnumSet.noneOf(Kind.class);
        // Fixed radius: 5 horizontal, 2 vertical, maximum 605 loaded positions every ten seconds per player.
        for(BlockPos q:BlockPos.betweenClosed(center.offset(-5,-2,-5),center.offset(5,2,5))){
            if(center.distSqr(q)>25||!Loaded.at(l, q))continue;
            if(l.getBlockState(q).getBlock() instanceof GardenPlant plant&&plant.kind.energy()&&soil(l,q))found.add(plant.kind);
        }
        if(found.contains(Kind.TAO)&&!PlayerPoints.sealed(p))PlayerPoints.restoreTao(p,.001);
        if(found.contains(Kind.MANA)&&PlayerPoints.monarch(p))PlayerPoints.restoreMana(p,Math.min(12,Math.max(1,PlayerPoints.manaMax(p)/100)));
        if(found.contains(Kind.VITAL))PlayerPoints.restoreStamina(p,4);
        if(found.contains(Kind.MIASMA)&&p.hasEffect(MobEffects.POISON))p.removeEffect(MobEffects.POISON);
    }
    static void testBlock(ServerLevel l,BlockPos p){
        var ripe=PLANTS.get(Kind.GOLD).get().defaultBlockState().setValue(FRUIT,2);
        if(!ripe.canSurvive(l,p)||!l.setBlockAndUpdate(p,ripe))throw new IllegalStateException("golden bush placement");
        var drops=Block.getDrops(ripe,l,p,null,null,ItemStack.EMPTY);
        if(drops.size()!=1||!drops.getFirst().is(PLANTS.get(Kind.GOLD).get().asItem())||drops.getFirst().getCount()!=1
            ||PLANTS.get(Kind.GOLD).get().defaultBlockState().getValue(FRUIT)!=0)
            throw new IllegalStateException("golden bush relocation cannot duplicate fruit");
        if(!new ItemStack(BERRY.get()).has(net.minecraft.core.component.DataComponents.FOOD))throw new IllegalStateException("golden berry food");
        for(Kind k:Kind.values())if(!PLANTS.get(k).get().defaultBlockState().canSurvive(l,p))throw new IllegalStateException("plant soil "+k);
        l.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());
        // In a planter the plant starts on the earth, not a block up.
        var ground=l.getBlockState(p.below());
        for(var pot:java.util.Map.of("stone_planter",9,"ceramic_flower_box",6).entrySet()){
            l.setBlockAndUpdate(p.below(),Building.block(pot.getKey()).defaultBlockState());
            var plant=decoration("hibiscus");
            double foot=1+plant.getShape(l,p).min(net.minecraft.core.Direction.Axis.Y);
            if(!plant.canSurvive(l,p)||Math.abs(foot*16-pot.getValue())>.01)throw new IllegalStateException("plant floats in "+pot.getKey()+": "+foot*16);
        }
        l.setBlockAndUpdate(p.below(),ground);
    }
    static String test(){
        int picked=0;for(int i=0;i<4800;i++)if(rareChunk(31,i))picked++;
        if(picked<60||picked>150||chunkKey(new BlockPos(-1,20,-1))!=chunkKey(new BlockPos(-16,50,-16)))throw new IllegalStateException("golden habitat distribution "+picked);
        var sites=new Sites();sites.used.add(-23L);if(!Sites.load(sites.save()).used.equals(sites.used))throw new IllegalStateException("golden site persistence");
        return PlayerPoints.testSunDrop()+"; rare habitat "+picked+"/4800; site persistence OK";
    }
}
