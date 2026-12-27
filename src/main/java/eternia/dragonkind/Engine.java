package eternia.dragonkind;

import net.minecraft.commands.*;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.bus.api.IEventBus;
import java.util.*;
import java.util.function.Supplier;
import static net.minecraft.commands.Commands.*;
import static com.mojang.brigadier.arguments.StringArgumentType.*;
import static eternia.dragonkind.Profiles.*;

final class Engine {
    static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(Dragonkind.ID);
    static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,Dragonkind.ID);
    static final Map<String,Supplier<? extends Item>> eggs=new LinkedHashMap<>();
    static final List<Supplier<? extends Item>> materials=new ArrayList<>();
    static final List<Supplier<? extends Item>> relics=new ArrayList<>();
    static void register(IEventBus bus){
        Armory.register();
        ITEMS.registerItem("dragon_wings", p -> new DragonWings(p,"inferno"));
        for(String affinity:TYPES)materials.add(ITEMS.registerItem(affinity+"_wings",p->new DragonWings(p,affinity)));
        for(String id:LEGACY){
            relics.add(ITEMS.registerItem(id+"_talisman",p->new Relic(p,id)));
            materials.add(ITEMS.registerItem(id+"_greatsword",p->new DragonSword(p,id)));
            for(String part:List.of("heart","eye","scale","claw","blood"))
                materials.add(ITEMS.registerItem(id+"_"+part,p->WingPresentation.Part.of(p,id,part)));
        }

        for(String id:TYPES){
            var armor=Kit.armor(id,14,22,18,10,8F,.15F,true);
            for(var slot:List.of(net.minecraft.world.item.equipment.ArmorType.HELMET,net.minecraft.world.item.equipment.ArmorType.CHESTPLATE,net.minecraft.world.item.equipment.ArmorType.LEGGINGS,net.minecraft.world.item.equipment.ArmorType.BOOTS)){
                String name=slot.name().toLowerCase(Locale.ROOT);
                materials.add(ITEMS.registerItem(id+"_"+name,p->new DragonArmor(p,armor,slot,id,q->q.durability(2400).fireResistant().rarity(Rarity.EPIC))));
            }
            if(!LEGACY.contains(id))Arsenal.armor(id);
            if(!LEGACY.contains(id))for(String part:List.of("heart","eye","scale","claw","blood"))materials.add(ITEMS.registerItem(id+"_"+part,p->WingPresentation.Part.of(p,id,part)));
            for(int age=0;age<5;age++){
                int n=age;
                String key=id+"_"+AGES.get(n);
                eggs.put(key,ITEMS.registerItem(key+"_egg",p->new Egg(p,id,n)));
            }
        }
        TABS.register("dragons",()->CreativeModeTab.builder()
            .title(Component.literal("Eternia • Dragonkind"))
            .icon(()->new ItemStack(eggs.values().iterator().next().get()))
            .displayItems((params,out)->{
                for(String affinity:TYPES) materials.forEach(m->{var item=m.get();String path=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();if(path.startsWith(affinity+"_"))out.accept(item);});
                relics.forEach(relic->out.accept(relic.get()));
                eggs.values().forEach(e->out.accept(e.get()));
            }).build());
        ITEMS.register(bus); TABS.register(bus);
        NeoForge.EVENT_BUS.addListener(Engine::start);
        NeoForge.EVENT_BUS.addListener(Engine::commands);
        // The field notes live in the Codex Bestiary; no book is handed out on join (/dragonbook still gives one).
    }
    private static boolean isDragonPart(Item item){
        String path=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
        return java.util.List.of("_heart","_eye","_scale","_claw","_blood").stream().anyMatch(path::endsWith);
    }
    static void start(ServerStartingEvent e){
        live=defaults();
        try{load(DIR,true);}catch(Exception ex){System.err.println("[Dragonkind] using defaults: "+ex);}
    }
    /** body: the build, or null for a random one. */
    static InfernoDragon spawn(ServerLevel level,Vec3 pos,Species p,int age,Body body){
        var d=Dragonkind.INFERNO.get().create(level,net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if(d==null)return null;
        d.snapTo(pos.x,pos.y,pos.z,0,0);
        if(body!=null)d.setBody(body);
        d.configure(p,age);
        if(!level.getWorldBorder().isWithinBounds(d.blockPosition())||!level.noCollision(d)||!level.addFreshEntity(d))return null;
        d.configure(p,age);d.maintainExistence();return d;
    }
    static final class Egg extends Item {
        final String type;
        final int age;
        Egg(Item.Properties p,String type,int age){super(p.stacksTo(1));this.type=type;this.age=age;}
        String id(ItemStack stack){
            var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
            return tag.contains("species")?tag.getStringOr("species",""):type;
        }
        @Override public Component getName(ItemStack stack){
            return WingPresentation.tint(Component.literal(Profiles.displayName(id(stack))+" • "+TaoRank.forBand(age).label+" Spawn Egg"),TaoAffinity.profileId(id(stack)));
        }
        @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,net.minecraft.world.item.component.TooltipDisplay tooltipDisplay,java.util.function.Consumer<Component> tooltipOut,TooltipFlag flag){java.util.List<Component> lines=new Lines(tooltipOut);

        }
        @Override public InteractionResult useOn(UseOnContext ctx){
            return FormEgg.spawn(ctx,id(ctx.getItemInHand()),age,null);
        }
    }
    static int msg(CommandSourceStack s,String text){s.sendSuccess(()->Component.literal(text),false);return 1;}
    static int fail(CommandSourceStack s,String text){s.sendFailure(Component.literal(text));return 0;}
    /** The summon, hunt and egg commands. body: the build, or null for a random one. */
    private static int create(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c,String op,Body body) throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        var s=c.getSource(); var p=live.get(TaoAffinity.profileId(getString(c,"species"))); int n=TaoRank.bandFor(getString(c,"stage"));
        if(p==null||n<0)return fail(s,"Unknown species or stage");
        if(!op.equals("egg")){
            var dragon=spawn(s.getLevel(),s.getPosition().add(0,2,0),p,n,body);
            if(dragon==null)return fail(s,"Spawn obstructed");
            if(op.equals("hunt"))dragon.authorizeHunt();
            return msg(s,"Spawned "+p.name()+" • "+dragon.body().label()+(op.equals("hunt")?" • player kill loot enabled, EP suppressed":" • no rewards"));
        }
        String base=SPECIES.contains(p.art())?p.art():"inferno";
        var item=new ItemStack(eggs.get(base+"_"+AGES.get(n)).get());
        var tag=new CompoundTag();tag.putString("species",p.id());item.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        return s.getPlayerOrException().addItem(item)?1:fail(s,"Inventory full");
    }
    static void commands(RegisterCommandsEvent e){
        e.getDispatcher().register(literal("dragonbook").executes(c->FieldGuide.issue(c.getSource().getPlayerOrException())));
        var root=literal("dragonkind").requires(net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS));
        root.then(literal("list").executes(c->msg(c.getSource(),String.join(", ",Profiles.commandSpecies()))));
        for(String op:List.of("reload","validate"))root.then(literal(op).executes(c->{
            try{return msg(c.getSource(),op+" OK • "+load(DIR,op.equals("reload")));}
            catch(Exception ex){return fail(c.getSource(),ex.toString());}
        }));
        for(String op:List.of("summon","egg","hunt")){
            var stage=argument("stage",word()).suggests((c,b)->SharedSuggestionProvider.suggest(TaoRank.commandNames(),b))
                .executes(c->create(c,op,null));
            if(!op.equals("egg"))stage.then(argument("build",word())
                .suggests((c,b)->SharedSuggestionProvider.suggest(java.util.Arrays.stream(Body.values()).map(Body::key),b)).executes(c->{
                    var body=Body.find(getString(c,"build"));
                    return body==null?fail(c.getSource(),"Unknown build"):create(c,op,body);
                }));
            root.then(literal(op).then(argument("species",word())
                .suggests((c,b)->SharedSuggestionProvider.suggest(Profiles.commandSpecies(),b)).then(stage)));
        }
        for(String op:List.of("inspect","remove","stage","rank","attack","launch","signature")) {
            var target=argument("dragon",EntityArgument.entity());
            if(op.equals("stage")||op.equals("rank"))target.then(argument("age",word()).suggests((c,b)->SharedSuggestionProvider.suggest(TaoRank.commandNames(),b)).executes(c->{
                int n=TaoRank.bandFor(getString(c,"age"));
                if(n<0||!(EntityArgument.getEntity(c,"dragon") instanceof InfernoDragon d))return fail(c.getSource(),"Invalid stage or dragon");
                d.configure(d.profile,n);return msg(c.getSource(),d.inspect());
            }));
            else target.executes(c->{
                if(!(EntityArgument.getEntity(c,"dragon") instanceof InfernoDragon d))return fail(c.getSource(),"Select one Dragonkind dragon");
                if(op.equals("remove"))d.discard();
                if(op.equals("launch"))d.launch();
                if(op.equals("signature"))d.requestArt();
                if(op.equals("attack"))d.requestBreath();
                return msg(c.getSource(),d.inspect());
            });
            root.then(literal(op).then(target));
        }
        root.then(literal("adopt").then(argument("parent",EntityArgument.entity()).then(argument("young",EntityArgument.entity()).executes(c->{
            if(EntityArgument.getEntity(c,"parent") instanceof InfernoDragon parent
                &&EntityArgument.getEntity(c,"young") instanceof InfernoDragon young&&parent.adopt(young))
                return msg(c.getSource(),"Family linked");
            return fail(c.getSource(),"Use a Prime or older and a young dragon of the same species within 32 blocks");
        }))));
        root.then(literal("loot").then(argument("species",word()).suggests((c,b)->SharedSuggestionProvider.suggest(Profiles.commandSpecies(),b))
            .then(argument("stage",word()).suggests((c,b)->SharedSuggestionProvider.suggest(TaoRank.commandNames(),b)).executes(c->{
                var p=live.get(TaoAffinity.profileId(getString(c,"species")));int n=TaoRank.bandFor(getString(c,"stage"));
                if(p==null||n<0)return fail(c.getSource(),"Invalid profile");
                var result=new StringBuilder("Potential drops");
                for(var d:p.drops()){
                    var key=net.minecraft.resources.Identifier.parse(d.item());
                    result.append("\n").append(key).append(" ").append(d.min()<<n).append("–").append(d.max()<<n)
                        .append(" @ ").append(Math.round(d.chance()*100)).append("%");
                    if(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(key))result.append(" (missing)");
                }
                return msg(c.getSource(),result.toString());
            }))));
        root.then(literal("move").then(argument("dragon",EntityArgument.entity()).then(argument("move",word())
            .suggests((c,b)->SharedSuggestionProvider.suggest(InfernoDragon.MOVES.subList(1,10),b))
            .executes(c->{
                int n=InfernoDragon.MOVES.indexOf(getString(c,"move"));
                if(n<1||n>9||!(EntityArgument.getEntity(c,"dragon") instanceof InfernoDragon d))return fail(c.getSource(),"Invalid attack or dragon");
                d.queue(n);return msg(c.getSource(),"Queued for next target in range");
            }))));
        root.then(literal("wild").executes(c->Wilds.command(c.getSource(),null)).then(argument("species",word())
            .suggests((c,b)->SharedSuggestionProvider.suggest(SPECIES.stream().map(id->TaoAffinity.find(id).key()),b))
            .executes(c->Wilds.command(c.getSource(),TaoAffinity.profileId(getString(c,"species"))))));
        root.then(literal("lair").then(argument("dragon",EntityArgument.entity()).executes(c->
            EntityArgument.getEntity(c,"dragon") instanceof InfernoDragon d?msg(c.getSource(),Lair.command(d)):fail(c.getSource(),"Select one Dragonkind dragon"))));
        for(String op:List.of("nest","den"))root.then(literal(op).then(argument("species",word())
            .suggests((c,b)->SharedSuggestionProvider.suggest(Profiles.commandSpecies(),b)).executes(c->{
                var p=live.get(TaoAffinity.profileId(getString(c,"species")));var source=c.getSource();
                if(p==null)return fail(source,"Unknown species");
                String result=Nest.create(source.getLevel(),net.minecraft.core.BlockPos.containing(source.getPosition()),p,op.equals("den"));
                return result.startsWith("ERROR:")?fail(source,result):msg(source,result);
            })));
        e.getDispatcher().register(root);
    }
}
