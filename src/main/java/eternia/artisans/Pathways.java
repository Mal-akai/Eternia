package eternia.artisans;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.commands.arguments.EntityArgument;
import static net.minecraft.commands.Commands.*;

public final class Pathways {
    public static void register(RegisterCommandsEvent e){
        var who=argument("player",EntityArgument.player());
        for(var word:Soul.values()){
            who.then(literal(word.name().toLowerCase(java.util.Locale.ROOT)).executes(c->{
                var p=EntityArgument.getPlayer(c,"player");
                var d=Meditation.journal(p);d.putString("word",word.name());d.remove("wordStage");
                Meditation.get(p).setDirty();
                c.getSource().sendSuccess(()->Component.literal(p.getScoreboardName()+" • "+word+" / "+word.affinity),true);
                return status(p);
            }));
        }
        var subject=argument("player",EntityArgument.player());
        for(var r:Resistance.values())subject.then(literal(r.command())
            .then(literal("grant").executes(c->Resistance.set(EntityArgument.getPlayer(c,"player"),r,true)))
            .then(literal("revoke").executes(c->Resistance.set(EntityArgument.getPlayer(c,"player"),r,false))));
        e.getDispatcher().register(literal("eternia")
            .executes(c->character(c.getSource().getPlayerOrException(),0))
            .then(literal("character").executes(c->character(c.getSource().getPlayerOrException(),0)))
            .then(literal("guide").executes(c->{
                PacketDistributor.sendToPlayer(c.getSource().getPlayerOrException(),new Signal(3,0,0,0,0,0,0,0));
                return 1;
            }))
            .then(AdminCore.commands())
                        .then(literal("systemus")
                .then(literal("return").requires(c->c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).executes(c->{
                    var server=c.getSource().getServer();var db=Meditation.get(server);
                    if(db.systemus)return 0;
                    db.systemus=true;db.setDirty();
                    server.getPlayerList().broadcastSystemMessage(Component.literal("SYSTEMUS • The One has answered. A new age begins. Monarch attachment is now active.").withColor(0xffce71),false);
                    for(var player:server.getPlayerList().getPlayers()){Meditation.journal(player);Energy.sync(player);}return 1;
                }))
                .then(literal("dormant").requires(c->c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).executes(c->{
                    var db=Meditation.get(c.getSource().getServer());
                    if(!db.systemus)return 0;
                    db.systemus=false;db.setDirty();
                    c.getSource().sendSuccess(()->Component.literal("Systemus is dormant in this world (primordial test mode). Existing seals stay until lifted."),true);return 1;
                }))
                .then(literal("shatter").executes(c->Cultivation.shatter(c.getSource().getPlayerOrException())))
                .then(literal("sever").requires(c->c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).then(argument("player",EntityArgument.player()).executes(c->Cultivation.sever(EntityArgument.getPlayer(c,"player"))))))
            .then(literal("cultivate").then(argument("tao",com.mojang.brigadier.arguments.IntegerArgumentType.integer(1,10000)).executes(c->Cultivation.convert(c.getSource().getPlayerOrException(),com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c,"tao"),false))))
            .then(literal("fuse").then(argument("workers",com.mojang.brigadier.arguments.IntegerArgumentType.integer(1,1000000)).executes(c->Cultivation.convert(c.getSource().getPlayerOrException(),com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c,"workers"),true))))
            .then(literal("temper").executes(c->Cultivation.temper(c.getSource().getPlayerOrException())))
            .then(literal("express").executes(c->Runes.express(c.getSource().getPlayerOrException())))
            .then(literal("technique").then(literal("impact").executes(c->Martial.arm(c.getSource().getPlayerOrException()))))
            .then(literal("stats").executes(c->character(c.getSource().getPlayerOrException(),3)))
            .then(literal("resistances").executes(c->character(c.getSource().getPlayerOrException(),2)))
            .then(literal("nullification").requires(c->c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).then(subject))
            .then(literal("status").executes(c->status(c.getSource().getPlayerOrException())))
            .then(literal("soul").requires(c->c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).then(who))
            .then(literal("practice").executes(c->{
                PacketDistributor.sendToPlayer(c.getSource().getPlayerOrException(),new Signal(35,0,0,0,0,0,0,0));
                return 1;
            }))
            .then(literal("attributes").executes(c->character(c.getSource().getPlayerOrException(),0)))
            .then(literal("absorb").executes(c->absorb(c.getSource().getPlayerOrException(),1))
                .then(literal("off").executes(c->absorb(c.getSource().getPlayerOrException(),0)))
                .then(literal("force").executes(c->absorb(c.getSource().getPlayerOrException(),2))))
            .then(literal("infuse").requires(c->c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).then(argument("amount",com.mojang.brigadier.arguments.IntegerArgumentType.integer(1,10000)).executes(c->{
                var p=c.getSource().getPlayerOrException();
                Energy.feed(p,com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c,"amount"),true);
                return status(p);
            })))
            .then(literal("allocation").executes(c->character(c.getSource().getPlayerOrException(),1)))
            .then(literal("enchanting").executes(c->guide(c.getSource().getPlayerOrException())))
            .then(literal("runes").executes(c->guide(c.getSource().getPlayerOrException())))
            .then(literal("stride").executes(c->stride(c.getSource().getPlayerOrException()))));
    }
    record Pool(CompoundTag data,long now) {
        int max(){return Tao.capacity(data.getIntOr("tao",0));}
        int current(){return Tao.current(data);}
        void pay(int cost){
            int before=current();
            if(cost<0||cost>before)throw new IllegalArgumentException("Invalid Tao payment");

            data.putInt("taoLeft",before-cost);

        }
        String label(){return current()+"/"+max();}
    }
    static int status(ServerPlayer p){
        var pool=Runes.pool(p);var word=Soul.of(p);var d=pool.data();
        p.sendSystemMessage(Component.literal((Cultivation.monarch(d)?"Monarch attached":"Native Tao")+" • Stamina "+Cultivation.stamina(d)+"/"+Cultivation.staminaMax(d)+" • Mana "+Cultivation.mana(d)+"/"+Cultivation.manaMax(d)).withColor(0x82dbec));
        p.sendSystemMessage(Component.literal("Physical points "+(Cultivation.natural(d)+Cultivation.fused(d))+" • Aptitude "+Cultivation.aptitudeName(d)+" • Free Magika points "+Cultivation.workers(d)+" • Ambient Magikas "+Ambient.magika(p)).withColor(0xb4e7d9));
        var held=Artisans.tag(p.getMainHandItem());
        if(held.read("bladeSeal",net.minecraft.core.UUIDUtil.CODEC).isPresent()){
            var store=Meditation.get(p).scrolls.getCompoundOrEmpty(held.read("bladeSeal",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().toString());
            Artisans.tell(p,(store.getStringOr("formula","").isBlank()?"Sealed energy":store.getStringOr("formula",""))+" • "+store.getIntOr("paid",0)+" / 20 energy in blade");
        }
        p.sendSystemMessage(Component.literal("Tao "+pool.label()+"   •   "+(word==null?"Unknown Word":word.label(d)+" / "+(word.expression==null?"No native expression":word.expression.title))).withColor(0xffce71));
        p.sendSystemMessage(Component.literal("Ambient Tao "+Ambient.local(p)+"/"+Ambient.CAP+"  •  "+(pool.current()>pool.max()?"Over-saturated":"Stable")).withColor(0xb4e7d9));
        p.sendSystemMessage(Component.literal("/eternia attributes  •  /eternia absorb  •  /eternia allocation  •  /eternia enchanting  •  /eternia practice  •  /eternia stride").withColor(0x82dbec));
        return 1;
    }
    static int character(ServerPlayer p,int tab){
        var pool=Runes.pool(p);var d=pool.data();var word=Soul.of(p);
        Energy.sync(p);
        PacketDistributor.sendToPlayer(p,new Signal(38,tab,d.getIntOr("body",0),pool.max(),d.getIntOr("allocation",0),d.getIntOr("circuits",0),word==null?-1:word.displayId(d),pool.current(),Ambient.local(p)));
        Resistance.sync(p);return 1;
    }
    static void allocateCharacter(ServerPlayer p,Signal s){
        var pool=Runes.pool(p);var d=pool.data();
        if(!p.isAlive()||p.isSpectator())return;
        if(s.tier()==d.getIntOr("body",0)&&s.step()==d.getIntOr("allocation",0)&&s.misses()==d.getIntOr("circuits",0))return;
        if(!Cultivation.invest(d,s.tier(),s.step(),s.misses())){
            Artisans.tell(p,"Investment rejected. Progression is permanent and requires the appropriate reserves.");character(p,Math.clamp(s.token(),0,3));return;
        }
        Meditation.get(p).setDirty();
        Body.apply(p,d);
        Artisans.tell(p,"Character allocation updated.");
        character(p,Math.clamp(s.token(),0,3));
    }
    static int absorb(ServerPlayer p,int mode){
        if(!p.isAlive()||p.isSpectator())return 0;
        var pool=Runes.pool(p);
        pool.data.putInt("absorb",mode);Meditation.get(p).setDirty();
        Artisans.tell(p,mode==0?"Ambient absorption stopped":mode==1?"Absorb until full":"Forced absorption • poisoning possible");
        return 1;
    }
    static int guide(ServerPlayer p){
        status(p);
        for(String line:new String[]{
            "**Enchanting table**: put in your **item** and your **ink**, pick a line, then trace the pattern from gold to blue.",
            "**Better ink, stronger enchantments.** Craft an ink sac and a glass bottle, then add crystal dust.",
            "**Paper** makes a spell scroll. A **book** makes a grimoire or an enchanted book.",
            "Monarch users may cast outside affinity with ambient Magikas. Native users use /eternia express."})
            p.sendSystemMessage(eternia.text.Emphasis.CHAT.of(line));
        var data=Meditation.journal(p);
        for(var f:Formula.values()){
            int n=data.getIntOr("casts_"+f,0);
            p.sendSystemMessage(Component.literal(f.title+" • "+f.element+" • "+f.cost+" Mana • "+
                (Soul.aligned(Soul.of(p),f)?"affinity • "+n+" casts":"ambient supplementation")).withColor(f.color&0xffffff));
        }
        return 1;
    }
    static int stride(ServerPlayer p){
        if(!WordRegistry.enabled("technique_stride"))return 0;
        if(!p.isAlive()||p.isSpectator())return 0;
        var pool=Runes.pool(p);int body=Soul.rank(pool.data,0);
        if(body==0){Artisans.tell(p,"Train Body in /eternia allocation first.");return 0;}
        int cost=body==2?30:20;
        if(Cultivation.stamina(pool.data())<cost){Artisans.tell(p,"You need "+cost+" stamina.");return 0;}
        if(p.hasEffect(MobEffects.SPEED)){Artisans.tell(p,"Speed is already active.");return 0;}
        int ticks=Tao.duration(pool.max(),false);
        if(!p.addEffect(new MobEffectInstance(MobEffects.SPEED,ticks,body-1,false,false,true)))return 0;
        Cultivation.payStamina(pool.data(),cost);pool.data().putLong("lastExertion",Meditation.clock(p));Meditation.get(p).setDirty();Energy.sync(p);
        Artisans.tell(p,"Stride • "+ticks/20+"s • "+Cultivation.stamina(pool.data())+" stamina left");
        return 1;
    }
}
