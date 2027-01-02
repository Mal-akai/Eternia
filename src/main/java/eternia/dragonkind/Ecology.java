package eternia.dragonkind;

import java.nio.file.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

final class Ecology {
    static final class Settings {
        boolean natural=true,breeding=true,steal=true,breathTerrain=true,lairActions=true;
        /** wildMinutes: average wait for a wild dragon. wildSpacing: blocks between them. safeRadius: none this close to world spawn. */
        int wildMinutes=45,wildSpacing=400,safeRadius=500,loadedLimit=12,denDistance=112,
            incubationSeconds=1200,breedingSeconds=3600,mealTicks=2400,raidSeconds=90;
    }
    static Settings cfg=new Settings();
    static final Map<String,Supplier<? extends Block>> shells=new LinkedHashMap<>();
    static final DeferredRegister<Block> blocks=DeferredRegister.create(Registries.BLOCK,Dragonkind.ID);
    static void register(IEventBus bus){
        FormEgg.register();
        for(String id:Profiles.SPECIES)shells.put(id,blocks.register(id+"_nest_egg",key->new Shell(BlockBehaviour.Properties.of().setId(net.minecraft.resources.ResourceKey.create(Registries.BLOCK,key)))));
        blocks.register(bus);
        NeoForge.EVENT_BUS.addListener(Ecology::tick);
        NeoForge.EVENT_BUS.addListener(Ecology::start);
    }
    static void start(net.neoforged.neoforge.event.server.ServerStartedEvent event){
        Path file=Profiles.DIR.getParent().resolve("ecology.json");
        try{
            Files.createDirectories(file.getParent());
            if(!Files.exists(file))Files.writeString(file,Profiles.JSON.toJson(new Settings()));
            cfg=Objects.requireNonNull(Profiles.JSON.fromJson(Files.readString(file),Settings.class));
            cfg.loadedLimit=Math.clamp(cfg.loadedLimit,1,128);
            cfg.wildMinutes=Math.clamp(cfg.wildMinutes,1,100000);
            cfg.wildSpacing=Math.clamp(cfg.wildSpacing,64,10000);
            cfg.safeRadius=Math.clamp(cfg.safeRadius,0,100000);
            cfg.denDistance=Math.clamp(cfg.denDistance,40,512);
            Files.writeString(file,Profiles.JSON.toJson(cfg));   // shows settings added since the file was written
        }catch(Exception e){
            cfg=new Settings();cfg.natural=cfg.breeding=cfg.steal=false;
            System.err.println("Dragonkind ecology disabled due to "+e);
        }
    }
    static int seconds(int value){return 20*Math.clamp(value,5,86400);}
    static InteractionResult placeEgg(UseOnContext ctx,String id){
        Player player=ctx.getPlayer();
        if(player==null||!player.mayBuild())return InteractionResult.FAIL;
        if(!(ctx.getLevel() instanceof ServerLevel w))return InteractionResult.SUCCESS;
        var species=Profiles.live.get(id);
        if(species==null)return InteractionResult.FAIL;
        var pos=new BlockPlaceContext(ctx).getClickedPos().immutable();
        if(Territories.of(w).eggs.containsKey(pos)||!open(w,pos)||!w.mayInteract(player,pos)||!player.mayUseItemAt(pos,ctx.getClickedFace(),ctx.getItemInHand()))
            return InteractionResult.FAIL;
        String shell=shells.containsKey(species.art())?species.art():"inferno";
        int form=0;
        var state=shells.get(shell).get().defaultBlockState().setValue(Shell.FORM,form);
        if(!w.setBlock(pos,state,3)||w.getBlockState(pos)!=state)
            return InteractionResult.FAIL;
        var tag=ctx.getItemInHand().getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        tag.putString("type",id);tag.putString("shell",shell);if(!tag.contains("test"))tag.putBoolean("test",player.isCreative());
        tag.putInt("stage",0);
        if(!tag.contains("left"))tag.putInt("left",seconds(cfg.incubationSeconds)/20);
        if(!player.isCreative()||tag.read("mother",net.minecraft.core.UUIDUtil.CODEC).isPresent())ctx.getItemInHand().shrink(1);
        var db=Territories.of(w);db.eggs.put(pos,tag);db.setDirty();
        w.playSound(null,pos,SoundEvents.STONE_PLACE,SoundSource.BLOCKS,.8f,.75f);
        return InteractionResult.CONSUME;
    }
    static final class Shell extends Block {
        static final IntegerProperty FORM=IntegerProperty.create("form",0,14);
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(level instanceof ServerLevel w){
                var egg=Territories.of(w).eggs.get(pos);
                if(egg==null)return InteractionResult.PASS;
                int left=egg.getIntOr("left",0);
                String sex=egg.contains("female")?(egg.getBooleanOr("female",false)?"female":"male"):"unknown sex";
                String when=left>0?String.format(Locale.ROOT,"%d:%02d",left/60,left%60):"ready • needs space and population room";
                player.sendOverlayMessage(Component.literal(egg.getStringOr("type","")+" • "+sex+" • "+TaoRank.WYRMLING.label+" • "+when));
            }
            return InteractionResult.SUCCESS;
        }
        Shell(BlockBehaviour.Properties p){super(p.strength(3,8).noOcclusion().noLootTable().pushReaction(PushReaction.IMMOVEABLE));}
        @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos p,CollisionContext ctx){
            return Block.box(1,0,1,15,16,15);
        }
        @Override protected void attack(BlockState state,Level level,BlockPos pos,Player who){
            if(level instanceof ServerLevel w&&w.mayInteract(who,pos)&&!who.isSpectator()&&who.mayBuild()){
                var db=Territories.of(w);
                var tag=db.eggs.get(pos);
                if(tag!=null){
                    tag.putBoolean("forced",true);tag.store("breaker",net.minecraft.core.UUIDUtil.CODEC,who.getUUID());tag.putInt("left",0);db.setDirty();
                    hatch(w,db,pos,tag,true);
                }
            }
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState old,ServerLevel w,BlockPos pos,boolean piston){
            {
                var db=Territories.of(w);var tag=db.eggs.get(pos);
                if(tag!=null){
                    tag.putBoolean("broken",true);tag.putInt("left",0);db.setDirty();
                    hatch(w,db,pos,tag,false);
                }
            }
            super.affectNeighborsAfterRemoval(old,w,pos,piston);
        }
    }
    static boolean loaded(ServerLevel w,BlockPos p){
        return !w.isOutsideBuildHeight(p)&&w.getWorldBorder().isWithinBounds(p)&&eternia.world.Loaded.column(w, p);
    }
    static boolean open(ServerLevel w,BlockPos p){
        if(!loaded(w,p))return false;
        var here=w.getBlockState(p);   // grass and thin snow don't count: they give way
        return (here.isAir()||here.canBeReplaced()&&here.getFluidState().isEmpty())&&w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP);
    }
    static BlockPos surface(ServerLevel w,BlockPos p){
        if(!loaded(w,p))return null;
        if(w.dimensionType().hasCeiling())return Wilds.cavern(w,p);
        BlockPos top=w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p);
        return open(w,top)&&w.getFluidState(top.below()).isEmpty()?top:null;
    }
    static int population(ServerLevel w){return w.getEntities(Dragonkind.INFERNO.get(),LivingEntity::isAlive).size();}
    static int local(ServerLevel w,BlockPos p,int r){
        return w.getEntitiesOfClass(InfernoDragon.class,new AABB(p).inflate(r),LivingEntity::isAlive).size();
    }
    static InfernoDragon born(ServerLevel w,BlockPos p,String id,int age,CompoundTag egg){
        if(!loaded(w,p)||!loaded(w,p.above(4)))return null;
        for(int x:new int[]{-4,4})for(int z:new int[]{-4,4})if(!loaded(w,p.offset(x,0,z)))return null;
        var d=Dragonkind.INFERNO.get().create(w,net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if(d==null)return null;
        d.snapTo(p.getX()+.5,p.getY(),p.getZ()+.5,w.getRandom().nextFloat()*360,0);
        d.noReward=egg!=null&&egg.getBooleanOr("test",false);
        if(egg!=null&&egg.contains("female")){d.life.known=true;d.life.female=egg.getBooleanOr("female",false);}
        if(egg!=null&&egg.read("mother",net.minecraft.core.UUIDUtil.CODEC).isPresent()&&egg.read("father",net.minecraft.core.UUIDUtil.CODEC).isPresent()){
            d.life.mother=egg.read("mother",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();d.life.father=egg.read("father",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();
            d.life.clutch=egg.getIntOr("size",0);d.family=d.life.mother;
        }
        Body body=egg==null?null:Body.find(egg.getStringOr("body",""));
        if(body!=null)d.setBody(body);
        d.configure(Profiles.live.get(id),age);
        if(!w.noCollision(d)||w.containsAnyLiquid(d.getBoundingBox())||!w.addFreshEntity(d))return null;
        d.configure(d.profile,age);d.maintainExistence();return d;
    }
    static int activeEggs(ServerLevel w,Territories db){
        int n=0;
        for(var egg:db.eggs.keySet())if(w.isPositionEntityTicking(egg))n++;
        return n;
    }
    static void tick(LevelTickEvent.Post e){
        if(!(e.getLevel() instanceof ServerLevel w)||w.getGameTime()%20!=0||w.getDifficulty()==Difficulty.PEACEFUL)return;
        var db=Territories.of(w);
        if(!db.eggs.isEmpty())incubate(w,db);
        if(cfg.natural)Wilds.tick(w);
    }
    static boolean hatch(ServerLevel w,Territories db,BlockPos p,CompoundTag egg,boolean intact){
        if(w.getDifficulty()==Difficulty.PEACEFUL||!Profiles.live.containsKey(egg.getStringOr("type",""))
           ||!loaded(w,p)||!w.isPositionEntityTicking(p)||db.eggs.get(p)!=egg)return false;
        for(int i=intact?1:0;i<=5;i++){
            var child=born(w,p.above(i),egg.getStringOr("type",""),0,egg);
            if(child==null)continue;
            if(egg.getBooleanOr("forced",false)){child.setHealth(child.getMaxHealth()*.5f);var existence=eternia.power.Vitals.of(child);if(existence!=null){existence.setSpirit(existence.spirit()*.5);existence.markDirty();}child.premature=egg.read("breaker",net.minecraft.core.UUIDUtil.CODEC).isPresent()?egg.read("breaker",net.minecraft.core.UUIDUtil.CODEC).orElseThrow():null;child.sated=0; if(child.premature!=null&&w.getEntity(child.premature) instanceof LivingEntity enemy&&child.eligible(enemy))child.setTarget(enemy);}
            db.forget(p);
            if(intact)w.destroyBlock(p,false);
            w.playSound(null,p,SoundEvents.TURTLE_EGG_HATCH,SoundSource.BLOCKS,1,egg.getBooleanOr("forced",false)?1.35f:.8f);
            return true;
        }
        return false;
    }
    static void incubate(ServerLevel w,Territories db){
        int count=-1;
        for(var p:List.copyOf(db.eggs.keySet())){
            if(!w.isPositionEntityTicking(p)||!loaded(w,p))continue;
            var egg=db.eggs.get(p);
            if(egg==null)continue;
            String id=egg.getStringOr("type","");
            if(egg.getBooleanOr("broken",false)){
                if(w.getGameTime()%100==0&&hatch(w,db,p,egg,false)&&count>=0)count++;
                continue;
            }
            String shell=egg.contains("shell")?egg.getStringOr("shell",""):id;
            if(!shells.containsKey(shell)||!w.getBlockState(p).is(shells.get(shell).get())){db.forget(p);continue;}
            if(!egg.getBooleanOr("forced",false)&&fallEgg(w,db,p,egg))continue;
            if(!Profiles.live.containsKey(id))continue;
            int left=egg.getIntOr("left",0);
            if(left==30||left==10||left==3||left==1)
                w.playSound(null,p,SoundEvents.TURTLE_EGG_CRACK,SoundSource.BLOCKS,.65f,.7f+w.getRandom().nextFloat()*.22f);
            if(left>0){
                egg.putInt("left",left-1);db.setDirty();
                if(left>1)continue;
            }
            if(w.getGameTime()%100!=0)continue;
            if(count<0)count=population(w);
            if(count>=cfg.loadedLimit||local(w,p,48)>=12)continue;
            if(hatch(w,db,p,egg,true))count++;
        }
    }
    static boolean fallEgg(ServerLevel w,Territories db,BlockPos p,CompoundTag egg){
        BlockPos below=p.below();if(!loaded(w,below))return false;
        var support=w.getBlockState(below);
        boolean torch=support.is(Blocks.TORCH)||support.is(Blocks.SOUL_TORCH)||support.is(Blocks.REDSTONE_TORCH);
        if(!torch&&!support.isAir())return false;
        if(!torch&&db.eggs.containsKey(below))return false;
        var state=w.getBlockState(p);
        db.forget(p);
        if(torch){
            var item=Engine.eggs.get(egg.getStringOr("type","")+"_nest");
            if(item==null){db.eggs.put(p,egg);db.setDirty();return false;}
            var stack=new net.minecraft.world.item.ItemStack(item.get());
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(egg.copy()));
            if(!w.addFreshEntity(new ItemEntity(w,p.getX()+.5,p.getY()+.15,p.getZ()+.5,stack))){db.eggs.put(p,egg);db.setDirty();return false;}
            w.removeBlock(p,false);return true;
        }
        if(w.setBlock(below,state,3)){db.eggs.put(below,egg);db.setDirty();w.removeBlock(p,false);return true;}
        db.eggs.put(p,egg);db.setDirty();return false;
    }
    static CompoundTag ownedEgg(net.minecraft.world.item.ItemStack stack,InfernoDragon d){
        if(stack.isEmpty()||!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(Dragonkind.ID)||!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_nest_egg"))return null;
        var tag=stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        return tag.read("mother",net.minecraft.core.UUIDUtil.CODEC).isPresent()&&tag.read("mother",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(d.getUUID())?tag:null;
    }
    static boolean maternal(ServerLevel w,InfernoDragon d){
        if(!d.life.female||d.life.laid<=0||d.life.den==null)return false;
        if(d.tickCount%10!=0)return d.eggThief!=null||d.life.task.equals("recover egg");
        var previous=d.eggThief;d.eggThief=null;
        if(d.life.recoveredEgg!=null){
            d.setTarget(null);
            if(!d.life.den.closerToCenterThan(d.position(),10))return fly(w,d,d.life.den.above(3),"recover egg");
            var egg=d.life.recoveredEgg;
            for(int n=0;n<24;n++){
                var q=ring(w,d.life.den,3,n);
                if(q==null||Territories.of(w).eggs.containsKey(q)||!shells.containsKey(egg.getStringOr("type","")))continue;
                if(!put(w,d,q,shells.get(egg.getStringOr("type","")).get()))continue;
                egg.remove("broken");egg.remove("forced");egg.remove("breaker");
                var db=Territories.of(w);db.eggs.put(q,egg);db.setDirty();d.life.recoveredEgg=null;d.life.task="roam";return true;
            }
            return true;
        }
        for(var player:w.players()){
            if(!d.eligible(player)||d.distanceToSqr(player)>128*128)continue;
            for(int i=0;i<player.getInventory().getContainerSize();i++)if(ownedEgg(player.getInventory().getItem(i),d)!=null){
                d.eggThief=player.getUUID();d.setTarget(player);return true;
            }
        }
        var drop=w.getEntitiesOfClass(ItemEntity.class,d.getBoundingBox().inflate(64),it->ownedEgg(it.getItem(),d)!=null).stream().min(Comparator.comparingDouble(d::distanceToSqr)).orElse(null);
        if(drop==null){if(previous!=null&&d.getTarget()!=null&&previous.equals(d.getTarget().getUUID()))d.setTarget(null);if(d.life.task.equals("recover egg"))d.life.task="roam";return false;}
        d.setTarget(null);
        if(d.distanceTo(drop)>3+d.getBbWidth()*.5)return fly(w,d,drop.blockPosition(),"recover egg");
        d.life.recoveredEgg=ownedEgg(drop.getItem(),d);drop.discard();d.life.task="recover egg";return true;
    }

    static void eat(InfernoDragon d,LivingEntity prey){
        if(!d.isAlive()||prey==d||!(prey instanceof Mob||prey instanceof Player)||
            prey instanceof InfernoDragon o&&d.kin(o))return;
        d.settleTicks=60;
        d.searchFood=160;
        // Only a finishing bite is a meal at a distance from the dropped food.
        if(d.biting==prey&&d.life.feedDelay<=0)nourish(d,Life.calories(prey.getMaxHealth()),false);
    }
    static void nourish(InfernoDragon d,int food,boolean restore){
        d.life.feedDelay=200;d.sated=d.age<2?500:1200;d.chewing=36;
        d.settleTicks=70;d.getNavigation().stop();
        int prior=d.life.meals;d.life.meals=Math.min(40,prior+food);
        if(d.age<4)d.elapsed=(int)Math.min(Integer.MAX_VALUE-1L,(long)d.elapsed+Math.clamp(cfg.mealTicks,0,72000)*food);
        if(prior!=d.life.meals)d.configure(d.profile,d.age);
        if(restore)d.heal(d.getMaxHealth()*(d.fleeing()?.12f:.02f));
        d.playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(),1,.65f);
    }
    static boolean meat(ItemEntity item){
        var stack=item.getItem();
        return item.isAlive()&&item.tickCount>=20&&!stack.isEmpty()&&(stack.is(Items.COOKED_BEEF)||stack.is(Items.COOKED_CHICKEN)||stack.is(Items.COOKED_MUTTON)||
            stack.is(Items.COOKED_PORKCHOP)||stack.is(Items.COOKED_RABBIT)||stack.is(Items.BEEF)||stack.is(Items.PORKCHOP)
            ||stack.is(Items.MUTTON)||stack.is(Items.CHICKEN)||stack.is(Items.RABBIT)||stack.is(Items.COD)||stack.is(Items.SALMON));
    }
    static boolean scavenge(ServerLevel w,InfernoDragon d){return scavenge(w,d,null);}
    static boolean scavenge(ServerLevel w,InfernoDragon d,Vec3 threat){
        if(d.life.feedDelay>0||!grief(w,d)||d.sated>0&&d.getHealth()>=d.getMaxHealth()*.98)return false;
        var food=w.getEntitiesOfClass(ItemEntity.class,d.getBoundingBox().inflate(threat==null?12:24),
            it->meat(it)&&(threat==null||it.position().subtract(threat).horizontalDistanceSqr()>14400)&&d.hasLineOfSight(it)).stream().min(Comparator.comparingDouble(it->d.distanceToSqr(it))).orElse(null);
        if(food==null)return false;
        d.getLookControl().setLookAt(food,35,40);
        if(d.distanceTo(food)>2+d.getBbWidth()*.6){
            if(!d.isNoGravity()&&d.getNavigation().moveTo(food,1.08)){d.life.task="feed";return true;}
            return fly(w,d,food.blockPosition(),"feed");
        }
        var stack=food.getItem().copy();stack.shrink(1);
        if(stack.isEmpty())food.discard();else food.setItem(stack);
        nourish(d,1,true);d.life.task="eat";return true;
    }
    static void death(ServerLevel w,InfernoDragon d){
        if(d.life.recoveredEgg!=null){var egg=d.life.recoveredEgg;d.life.recoveredEgg=null;var item=Engine.eggs.get(egg.getStringOr("type","")+"_nest");if(item!=null){var stack=new net.minecraft.world.item.ItemStack(item.get());stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(egg));d.spawnAtLocation((net.minecraft.server.level.ServerLevel)d.level(),stack);}}
        var db=Territories.of(w);
        if(db.claims.remove(d.getUUID())!=null|db.wild.remove(d.getUUID())!=null)db.setDirty();
        if(d.life.mate!=null&&w.getEntity(d.life.mate) instanceof InfernoDragon other&&d.getUUID().equals(other.life.mate)){
            other.life.mate=null;other.life.rest=1200;
        }
    }
    static boolean compatible(InfernoDragon d,InfernoDragon o){
        return cfg.breeding&&d!=o&&d.profile.id().equals(o.profile.id())&&d.age>=2&&o.age>=2&&d.life.known&&o.life.known&&d.life.female!=o.life.female
            &&d.life.mate==null&&o.life.mate==null&&!d.kin(o)&&d.isAlive()&&o.isAlive()
            &&Profiles.SPECIES.contains(d.profile.id())&&Profiles.SPECIES.contains(o.profile.id());
    }
    static boolean foraging(ServerLevel w,InfernoDragon d){
        var l=d.life;
        if(d.chewing>0){l.task="eat";return true;}
        if(l.cargo!=null||l.ore!=null||l.task.equals("court")||l.task.equals("settle"))return false;
        if((l.task.equals("approach")||d.searchFood>0||d.getHealth()<d.getMaxHealth()*.9||(d.tickCount+d.getId())%40==0)&&scavenge(w,d))return true;
        if(!d.profile.power().equals("radiance")&&l.den!=null&&cfg.steal&&grief(w,d)&&(d.tickCount+d.getId())%60==0){
            var loot=w.getEntitiesOfClass(ItemEntity.class,d.getBoundingBox().inflate(10),
                it->it.isAlive()&&it.tickCount>=40&&it.getItem().getItem() instanceof net.minecraft.world.item.BlockItem b
                &&metal(b.getBlock())&&it.getItem().getComponentsPatch().isEmpty()&&d.hasLineOfSight(it))
                .stream().min(Comparator.comparingDouble(d::distanceToSqr)).orElse(null);
            if(loot!=null){
                if(d.distanceTo(loot)>2+d.getBbWidth()*.6)return fly(w,d,loot.blockPosition(),"salvage");
                var stack=loot.getItem().copy();
                l.cargo=((net.minecraft.world.item.BlockItem)stack.getItem()).getBlock();
                stack.shrink(1);if(stack.isEmpty())loot.discard();else loot.setItem(stack);
                l.task="haul";return true;
            }
        }
        if(d.settleTicks>0){l.task="guard meal";d.getNavigation().stop();return true;}
        return false;
    }
    static void hunt(ServerLevel w,InfernoDragon d){
        if(d.profile.power().equals("radiance")||d.sated>0||d.searchFood>0||d.life.cargo!=null||d.life.task.equals("court")||d.life.task.equals("settle"))return;
        double min=25*25;LivingEntity best=null;
        for(var v:w.getEntitiesOfClass(LivingEntity.class,d.getBoundingBox().inflate(24),x->x instanceof Mob||x instanceof Player)){
            double ds=d.distanceToSqr(v);
            if(d.age>=2&&!(v instanceof Player||v instanceof InfernoDragon||v instanceof net.minecraft.world.entity.animal.Animal||v instanceof net.minecraft.world.entity.npc.villager.AbstractVillager))continue;
            if(ds<min&&d.eligible(v)&&d.canAttack(v)&&d.hasLineOfSight(v)){best=v;min=ds;}
        }
        if(best!=null)d.setTarget(best);
    }
    static boolean grief(ServerLevel w,InfernoDragon d){
        return w.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING)&&EventHooks.canEntityGrief(w,d);
    }
    static boolean put(ServerLevel w,InfernoDragon d,BlockPos p,Block b){
        if(!open(w,p)||!w.getFluidState(p).isEmpty()||!grief(w,d)||!w.getEntities(null,new AABB(p)).isEmpty())return false;
        var snapshot=BlockSnapshot.create(w.dimension(),w,p);
        if(!w.setBlock(p,b.defaultBlockState(),2))return false;
        if(EventHooks.onBlockPlace(d,snapshot,Direction.UP)){snapshot.restore();return false;}
        w.updateNeighborsAt(p,b);
        return w.getBlockState(p).is(b);
    }
    static void update(ServerLevel w,InfernoDragon d){
        Brood l=d.life;
        if(l.mate!=null&&l.den!=null&&!Territories.of(w).claims.containsKey(l.mate))l.mate=null;
        if(l.den!=null&&l.mate!=null&&w.getEntity(l.mate) instanceof InfernoDragon partner&&
           !d.getUUID().equals(partner.life.mate))l.mate=null;
        if(cfg.breeding&&d.age>=1&&d.getTarget()==null&&grief(w,d)){
            if(l.den==null&&l.mate==null){
                var db=Territories.of(w);
                // A wild dragon looks for its den around the place it arrived; others wherever they happen to be.
                BlockPos arrival=db.wild.get(d.getUUID()),from=arrival==null?d.blockPosition():arrival;
                int reach=arrival==null?8:Math.min(40,8+l.looked);
                boolean plain=arrival!=null&&l.looked++>=30;   // nowhere to dig here: a nest in the open will do
                for(int i=0;i<5;i++){
                    var p=surface(w,from.offset(w.getRandom().nextInt(2*reach+1)-reach,0,w.getRandom().nextInt(2*reach+1)-reach));
                    if(p==null&&d.profile.power().equals("water")&&Wilds.reef(w,d,from))break;
                    if(p==null||arrival==null&&Math.abs(p.getY()-d.getY())>24||db.near(p,cfg.denDistance)||!nestable(w.getBlockState(p.below())))continue;
                    if(DeepDen.supported(w)&&!plain){
                        if(DeepDen.begin(w,d,p))break;
                        continue;
                    }
                    if(!put(w,d,p,Blocks.ROOTED_DIRT))continue;
                    l.den=p;l.build=0;db.claims.put(d.getUUID(),p);db.setDirty();break;
                }
            }
            if(l.mouth==null&&l.den!=null&&l.den.closerToCenterThan(d.position(),26)&&loaded(w,l.den))
                for(int i=0;i<3&&l.build<24;i++)build(w,d);
        }
        if(l.den!=null){d.home=DeepDen.digging(l)?l.mouth:l.den;return;}
        BlockPos arrived=Territories.of(w).wild.get(d.getUUID());
        if(arrived!=null&&cfg.breeding&&grief(w,d)&&l.looked<600){d.home=arrived;return;}   // stays close until it has a den
        if(!l.dispersed&&(d.age>0||d.elapsed>=2400)){
            l.dispersed=true;l.goal=null;
        }
        if(l.dispersed)d.home=d.blockPosition();
    }
    /** Natural ground a dragon will nest on. */
    static boolean nestable(BlockState floor){
        return DeepDen.ore(floor)||floor.is(net.minecraft.tags.BlockTags.DIRT)||floor.is(net.minecraft.tags.BlockTags.SAND)
            ||floor.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)||floor.is(net.minecraft.tags.BlockTags.BASE_STONE_NETHER)
            ||floor.is(net.minecraft.tags.BlockTags.NYLIUM)||floor.is(net.minecraft.tags.BlockTags.TERRACOTTA)||floor.is(Blocks.END_STONE)
            ||floor.is(Blocks.SNOW_BLOCK)||floor.is(Blocks.PACKED_ICE)||floor.is(Blocks.GRAVEL)||floor.is(Blocks.CALCITE)||floor.is(Blocks.SOUL_SOIL);
    }
    static boolean fly(ServerLevel w,InfernoDragon d,BlockPos to,String task){
        if(!task.equals("excavate")&&!task.equals("court")&&DeepDen.slope(d.life)||task.equals("return")||task.equals("carry")||task.equals("recover egg"))to=DeepDen.waypoint(d,to);
        if(!loaded(w,to))return false;
        Vec3 route=Vec3.atBottomCenterOf(to).subtract(d.position());
        if(route.length()>24)to=BlockPos.containing(d.position().add(route.normalize().scale(24)));
        if(!loaded(w,to))return false;
        d.life.task=task;
        if(!d.isNoGravity())d.launch();
        var dest=d.getNavigation().getTargetPos();
        if(!d.getNavigation().isDone()&&dest!=null&&dest.distSqr(to)<25)return true;
        if(!d.getNavigation().moveTo(to.getX()+.5,to.getY()+.5,to.getZ()+.5,1.12)
            &&(task.equals("excavate")||task.equals("court")||d.life.mouth!=null))
            d.getMoveControl().setWantedPosition(to.getX()+.5,to.getY()+.5,to.getZ()+.5,1.12);
        return true;
    }
    static boolean wander(ServerLevel w,InfernoDragon d){
        var l=d.life;
        if(l.goal==null||l.goal.closerToCenterThan(d.position(),7)||--l.goalTime<=0||!loaded(w,l.goal)){
            l.goal=null;
            for(int i=0;i<6;i++){
                double angle=w.getRandom().nextDouble()*Math.PI*2;
                var at=surface(w,d.blockPosition().offset((int)(44*Math.cos(angle)),0,(int)(44*Math.sin(angle))));
                if(at==null)continue;
                int canopy=w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,at).getY();
                int y=Cruise.target(at.getY(),canopy,w.getMaxY(),
                    (int)Math.ceil(d.getBbHeight()),Cruise.height(d.art(),d.age,l.cruiseLeg));
                BlockPos next=at.above(y-at.getY());
                if(y<=canopy||!loaded(w,next)||!w.isEmptyBlock(next))continue;
                l.goal=next;l.goalTime=18;l.cruiseLeg++;break;
            }
        }
        if(l.goal==null)return false;
        if(!fly(w,d,l.goal,"forage")||d.getNavigation().isDone()){
            l.goal=null;
            return false;
        }
        return true;
    }
    static boolean idle(ServerLevel w,InfernoDragon d){
        Brood l=d.life;
        if(DeepDen.digging(l)&&cfg.breeding&&grief(w,d))return true;
        if((d.tickCount+d.getId())%20!=0)return !l.task.equals("patrol");
        if(d.chewing>0||d.settleTicks>0||l.task.equals("feed")||l.task.equals("salvage")){
            if(l.task.equals("feed")||l.task.equals("salvage"))l.task="approach";
            return true;
        }
        boolean courting=l.task.equals("court");
        l.task="patrol";
        if(l.cargo!=null&&l.den!=null)return haul(w,d);
        if(l.mate==null&&d.age>=2&&cfg.breeding&&((d.tickCount+d.getId())%80==0||courting)){
            var partner=w.getEntitiesOfClass(InfernoDragon.class,d.getBoundingBox().inflate(144),
                o->compatible(d,o)&&!o.isNoAi()&&o.getTarget()==null).stream()
                .min(Comparator.comparingDouble(o->d.distanceToSqr(o))).orElse(null);
            if(partner!=null){
                if(!DeepDen.digging(partner.life)&&(l.mouth!=null||partner.life.mouth!=null)){
                    InfernoDragon owner=l.mouth!=null&&(partner.life.mouth==null||l.female)?d:partner;
                    InfernoDragon guest=owner==d?partner:d;
                    if(owner.distanceToSqr(guest)>16*16){
                        if(guest==d){
                            var entry=owner.life.mouth;
                            if(l.mouth!=null&&d.getY()<l.mouth.getY()-2&&!entry.equals(l.mouth)&&d.blockPosition().atY(l.mouth.getY()).distSqr(l.mouth)<400)
                                return fly(w,d,DeepDen.waypoint(d,l.mouth.above(5)),"court");
                            var dest=d.blockPosition().atY(entry.getY()).distSqr(entry)>9?entry.above(4):owner.life.den.above(3);
                            return fly(w,d,DeepDen.slope(owner.life)?DeepDen.ramp(d,owner.life,true,Burrow.RUN):dest,"court");
                        }
                        return fly(w,d,l.den.above(3),"return");
                    }
                    if(!grief(w,owner))return false;
                    var db=Territories.of(w);
                    guest.life.mouth=owner.life.mouth;guest.life.den=owner.life.den;guest.life.cursor=owner.life.cursor;guest.life.hollow=owner.life.hollow;
                    guest.life.build=24;guest.home=guest.life.den;
                    for(var parent:List.of(owner,guest)){
                        parent.life.mate=(parent==owner?guest:owner).getUUID();
                        parent.life.rest=400;parent.life.task="settle";parent.life.ore=null;
                        db.claims.put(parent.getUUID(),parent.life.den);
                    }
                    db.setDirty();return true;
                }
                if(DeepDen.digging(partner.life)||DeepDen.supported(w)&&l.den==null&&partner.life.den==null)return false;
                if(d.distanceToSqr(partner)>16*16)return fly(w,d,partner.blockPosition(),"court");
                if(l.female&&settle(w,d,partner))return true;
                if(l.female&&l.den==null)return wander(w,d);
                if(!l.female)return fly(w,d,partner.blockPosition().offset(5,0,0),"court");
            }
        }
        if(d.revisit(w))return true;
        if(l.den==null)return l.dispersed&&wander(w,d);
        if(l.ore!=null)return haul(w,d);
        if(!l.den.closerToCenterThan(d.position(),15))return fly(w,d,l.den.above(4),"return");
        if(cfg.breeding&&!l.female&&l.mate!=null&&l.build<8&&w.getGameTime()/20%5==0&&grief(w,d))build(w,d);
        if(cfg.breeding&&l.female&&l.mate!=null&&w.getEntity(l.mate) instanceof InfernoDragon male&&male.isAlive()
            &&d.getUUID().equals(male.life.mate)&&l.den.closerToCenterThan(male.position(),22)&&grief(w,d)){
            if(l.mouth==null&&l.build<24&&(l.build<12||w.getRandom().nextInt(5)==0))build(w,d);
            if(l.build>=12&&l.rest==0&&w.getGameTime()/20%10==0)lay(w,d,male);
        }
        if(!d.profile.power().equals("radiance")&&cfg.steal&&grief(w,d)&&(d.tickCount+d.getId())%100==0)scan(w,d);
        return false;
    }
    static boolean settle(ServerLevel w,InfernoDragon female,InfernoDragon male){
        if(!grief(w,female))return false;
        var db=Territories.of(w);
        for(int i=0;i<10;i++){
            var p=surface(w,female.blockPosition().offset(w.getRandom().nextInt(17)-8,0,w.getRandom().nextInt(17)-8));
            if(p==null||Math.abs(female.getY()-p.getY())>24)continue;
            var floor=w.getBlockState(p.below());
            if(!DeepDen.ore(floor)&&!floor.is(net.minecraft.tags.BlockTags.DIRT)&&!floor.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                &&!floor.is(net.minecraft.tags.BlockTags.SAND)&&!floor.is(Blocks.SNOW_BLOCK)&&!floor.is(Blocks.GRAVEL))continue;
            boolean occupied=false;
            for(var entry:db.claims.entrySet()){
                if(entry.getKey().equals(female.getUUID())||entry.getKey().equals(male.getUUID()))continue;
                var q=entry.getValue();
                if(Life.overlap(p.getX(),p.getZ(),q.getX(),q.getZ(),cfg.denDistance)){occupied=true;break;}
            }
            if(occupied||!w.getEntitiesOfClass(InfernoDragon.class,new AABB(p).inflate(40),o->o!=female&&o!=male&&o.isAlive()&&!female.kin(o)&&!male.kin(o)).isEmpty())continue;
            int room=0;
            for(int x=-5;x<=5;x+=2)for(int z=-5;z<=5;z+=2)if(open(w,p.offset(x,0,z)))room++;
            if(room<19||!put(w,female,p,Blocks.ROOTED_DIRT))continue;
            for(var parent:List.of(female,male)){
                var l=parent.life;
                l.den=p;parent.home=p;l.mate=(parent==female?male:female).getUUID();
                l.build=0;l.rest=400;l.goal=null;l.ore=null;l.task="settle";
                db.claims.put(parent.getUUID(),p);parent.getNavigation().stop();
            }
            db.setDirty();return true;
        }
        return false;
    }
    static BlockPos ring(ServerLevel w,BlockPos center,int radius,int n){
        double angle=n*2.39996323;
        var q=center.offset((int)Math.round(radius*Math.cos(angle)),0,(int)Math.round(radius*Math.sin(angle)));
        for(int y=-2;y<=2;y++)if(open(w,q.above(y)))return q.above(y);
        return null;
    }
    static void build(ServerLevel w,InfernoDragon d){
        var l=d.life;
        Block material=switch(d.profile.power()){
            case "fire" -> Blocks.BASALT;
            case "frost" -> Blocks.PACKED_ICE;
            case "gust" -> Blocks.CALCITE;
            case "radiance" -> Blocks.QUARTZ_BLOCK;
            case "quake" -> Blocks.TUFF;
            case "water" -> Blocks.PRISMARINE;
            case "lightning" -> Kit.COPPER;
            case "thunder" -> Blocks.DEEPSLATE;
            case "acid","poison" -> Blocks.MOSS_BLOCK;
            case "psychic" -> Blocks.AMETHYST_BLOCK;
            default -> Blocks.BLACKSTONE;
        };
        for(int i=0;i<6;i++){
            var q=ring(w,l.den,7,w.getRandom().nextInt(300));
            if(q==null||Math.abs(q.getX()-l.den.getX())<=1)continue;
            if(put(w,d,q,l.build%4==0?Blocks.ROOTED_DIRT:material)){
                if(l.build%8==3){var theme=Hoard.of(d.art());if(put(w,d,q.above(),theme.vein()))put(w,d,q.above(2),theme.prize());}
                l.build++;break;}
        }
    }
    static void lay(ServerLevel w,InfernoDragon d,InfernoDragon mate){
        if(!d.profile.id().equals(mate.profile.id()))return;
        var db=Territories.of(w);var l=d.life;
        if(db.eggs.values().stream().anyMatch(e->e.read("mother",net.minecraft.core.UUIDUtil.CODEC).isPresent()&&e.read("mother",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(d.getUUID())))return;
        int count=1+w.getRandom().nextInt(6);
        if(!Life.room(count,population(w),activeEggs(w,db),cfg.loadedLimit)||local(w,l.den,48)+count>12)return;
        var sites=new ArrayList<BlockPos>();
        for(int n=0;n<60&&sites.size()<count;n++){
            var q=ring(w,l.den,3,n);
            if(q!=null&&sites.stream().noneMatch(s->s.distSqr(q)<4)&&w.getEntities(null,new AABB(q)).isEmpty())sites.add(q);
        }
        if(sites.size()!=count)return;
        int laid=0;
        for(var q:sites){
            String id=w.getRandom().nextBoolean()?d.profile.id():mate.profile.id();
            if(!shells.containsKey(id)||!put(w,d,q,shells.get(id).get()))continue;
            var egg=new CompoundTag();
            egg.store("mother",net.minecraft.core.UUIDUtil.CODEC,d.getUUID());egg.store("father",net.minecraft.core.UUIDUtil.CODEC,mate.getUUID());
            egg.putString("body",Body.inherit(w.getRandom(),d.body(),mate.body()).key());
            egg.putString("type",id);egg.putInt("left",seconds(cfg.incubationSeconds)/20);
            egg.putBoolean("test",d.noReward||mate.noReward);
            db.eggs.put(q,egg);laid++;
        }
        if(laid>0){
            for(var p:sites)if(db.eggs.containsKey(p))db.eggs.get(p).putInt("size",laid);
            db.setDirty();l.laid+=laid;l.rest=seconds(cfg.breedingSeconds);
            d.playSound(net.minecraft.sounds.SoundEvents.CHICKEN_EGG,1.5f,.5f);
        }
    }
    static boolean metal(Block b){
        return b==Blocks.GOLD_BLOCK||b==Blocks.IRON_BLOCK||b==Kit.COPPER||
            b==Blocks.RAW_GOLD_BLOCK||b==Blocks.RAW_IRON_BLOCK||b==Blocks.RAW_COPPER_BLOCK;
    }
    static void scan(ServerLevel w,InfernoDragon d){
        var l=d.life;
        if(l.deposit>0){l.deposit-=100;return;}
        // Sweep twelve section palettes per visit, without loading terrain.
        int stride=l.female?0:73;
        for(int k=0;k<12;k++){
            int i=Math.floorMod(stride+l.scan++,147);
            int x=(l.den.getX()>>4)+i%7-3,z=(l.den.getZ()>>4)+i/7%7-3;
            int y=(l.den.getY()>>4)+i/49-1;
            var chunk=w.getChunkSource().getChunkNow(x,z);
            if(chunk==null||w.isOutsideBuildHeight(y*16))continue;
            var section=chunk.getSection(w.getSectionIndex(y*16));
            if(!section.maybeHas(s->metal(s.getBlock())))continue;
            for(int n=0;n<4096;n++){
                int dx=n&15,dz=n>>4&15,dy=n>>8;
                if(!metal(section.getBlockState(dx,dy,dz).getBlock()))continue;
                var p=new BlockPos(x*16+dx,y*16+dy,z*16+dz);
                if(!loaded(w,p)||p.distSqr(l.den)>56*56||Territories.of(w).near(p,11)||
                    !w.isEmptyBlock(p.above())||!w.canSeeSky(p.above()))continue;
                l.ore=p;l.oreTime=40;return;
            }
            break; // bound full block inspections to one occupied section per visit
        }
    }
    static boolean haul(ServerLevel w,InfernoDragon d){
        Brood l=d.life;
        if(l.cargo!=null){
            w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,l.cargo.defaultBlockState()),
                d.getX(),d.getY()+1,d.getZ(),10,.4,.3,.4,.03);
            if(!l.den.closerToCenterThan(d.position(),10))return fly(w,d,l.den.above(4),"carry");
            if(grief(w,d)){
                for(int i=0;i<8;i++){
                    var q=ring(w,l.den,5,w.getRandom().nextInt(300));
                    if(q!=null&&put(w,d,q,l.cargo)){l.cargo=null;l.deposit=seconds(cfg.raidSeconds);return false;}
                }
            }
            d.spawnAtLocation((net.minecraft.server.level.ServerLevel)d.level(),l.cargo);l.cargo=null;return false;
        }
        var p=l.ore;
        if(!cfg.steal||--l.oreTime<=0||!loaded(w,p)||!metal(w.getBlockState(p).getBlock())){l.ore=null;return false;}
        if(!p.closerToCenterThan(d.position(),7))return fly(w,d,p.above(4),"raid");
        l.ore=null;
        var state=w.getBlockState(p);
        if(!grief(w,d)||Territories.of(w).near(p,11)||!w.canSeeSky(p.above())||!w.isEmptyBlock(p.above())||state.hasBlockEntity()||
            !p.equals(w.clip(new ClipContext(d.getEyePosition(),Vec3.atCenterOf(p),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,d)).getBlockPos())
            ||!state.canEntityDestroy(w,p,d)||!EventHooks.onEntityDestroyBlock(d,p,state)||w.getBlockState(p)!=state)return false;
        if(w.removeBlock(p,false)){
            l.cargo=state.getBlock();
            return fly(w,d,l.den.above(4),"carry");
        }
        return false;
    }
}
