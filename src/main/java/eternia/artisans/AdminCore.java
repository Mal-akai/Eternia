package eternia.artisans;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import static net.minecraft.commands.Commands.*;

// Fundamentals-only operator tools. No character creator, item editor, or public respec.
final class AdminCore {
    static LiteralArgumentBuilder<CommandSourceStack> commands(){
        return literal("admin").requires(src->src.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
            .then(literal("words").executes(c->{
                var cat=WordRegistry.DATA; c.getSource().sendSuccess(()->Component.literal("Word registry: "+cat.words().size()+" records • "+cat.rollingPool().size()+" test Words • "+cat.abilities().size()+" abilities"),false);return 1;
            }))
            .then(literal("wordinfo").then(argument("word",com.mojang.brigadier.arguments.StringArgumentType.word()).suggests((c,b)->{
                for(String key:WordRegistry.DATA.words().keySet())if(key.toLowerCase(java.util.Locale.ROOT).startsWith(b.getRemainingLowerCase()))b.suggest(key);return b.buildFuture();
            }).executes(c->wordInfo(c.getSource(),com.mojang.brigadier.arguments.StringArgumentType.getString(c,"word")))))
            .then(literal("wordstage").then(argument("player",EntityArgument.player())
                .then(literal("latent").executes(c->stage(c.getSource(),EntityArgument.getPlayer(c,"player"),WordRegistry.Stage.LATENT)))
                .then(literal("true_soul").executes(c->stage(c.getSource(),EntityArgument.getPlayer(c,"player"),WordRegistry.Stage.TRUE_SOUL)))
                .then(literal("enlightened").executes(c->stage(c.getSource(),EntityArgument.getPlayer(c,"player"),WordRegistry.Stage.ENLIGHTENED)))))

            .then(literal("inspect").then(argument("player",EntityArgument.player()).executes(c->inspect(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(literal("reset").then(argument("player",EntityArgument.player())
                .then(literal("progression").then(literal("confirm").executes(c->reset(c.getSource(),EntityArgument.getPlayer(c,"player"),false))))
                .then(literal("character").then(literal("confirm").executes(c->reset(c.getSource(),EntityArgument.getPlayer(c,"player"),true))))))
            .then(literal("reroll").then(argument("player",EntityArgument.player()).then(literal("confirm").executes(c->reset(c.getSource(),EntityArgument.getPlayer(c,"player"),true)))))
            .then(literal("tao").then(argument("player",EntityArgument.player())
                .then(argument("maximum",IntegerArgumentType.integer(1,Tao.CAP)).then(argument("current",IntegerArgumentType.integer(0,Tao.STORE)).executes(c->{
                    var p=EntityArgument.getPlayer(c,"player");var d=Meditation.journal(p);
                    d.putInt("tao",IntegerArgumentType.getInteger(c,"maximum"));d.putInt("taoLeft",IntegerArgumentType.getInteger(c,"current"));
                    d.remove("overAge");d.remove("assimilation");d.remove("assimilateAge");
                    Meditation.get(p).setDirty();Body.apply(p,d);Energy.sync(p);return inspect(c.getSource(),p);
                })))))
            // Playtest (GOD/Noxys, 22 Dec: "how can i test all the abilities max out"): everything on, for yourself.
            .then(literal("maxout").executes(c->maxout(c.getSource(),c.getSource().getPlayerOrException())))
            // Lift or restore the Systemus seal and nothing else: the points stay. Players do it by ascending (below).
            .then(literal("unseal").then(argument("player",EntityArgument.player()).executes(c->{
                var p=EntityArgument.getPlayer(c,"player");var d=Meditation.journal(p);
                if(!Tao.unseal(d)){c.getSource().sendFailure(Component.literal("That soul is not sealed"));return 0;}
                Meditation.get(p).setDirty();Body.apply(p,d);Energy.sync(p);
                p.sendSystemMessage(Component.literal("SYSTEMUS • The seal on your soul lifts. Your Tao may grow again.").withColor(0xffce71));
                return inspect(c.getSource(),p);
            })))
            // The real thing: /eternia admin ascend ready <player> gives what it takes, /eternia admin ascend now <player> does it.
            .then(literal("ascend")
                .then(literal("ready").then(argument("player",EntityArgument.player()).executes(c->eternia.progress.Ascension.prepare(EntityArgument.getPlayer(c,"player")))))
                .then(literal("now").then(argument("player",EntityArgument.player()).executes(c->{
                    if(eternia.progress.Ascension.force(EntityArgument.getPlayer(c,"player")))return 1;
                    c.getSource().sendFailure(Component.literal("That soul has already ascended"));return 0;
                }))))
            .then(literal("seal").then(argument("player",EntityArgument.player()).executes(c->{
                var p=EntityArgument.getPlayer(c,"player");var d=Meditation.journal(p);
                d.putBoolean("sealed",true);d.remove("ascended");if(Tao.current(d)>Tao.SEAL)d.putInt("taoLeft",Tao.SEAL);
                Meditation.get(p).setDirty();Body.apply(p,d);Energy.sync(p);return inspect(c.getSource(),p);
            })))
            .then(literal("points").then(argument("player",EntityArgument.player())
                .then(argument("amount",IntegerArgumentType.integer(1,Cultivation.POINT_CAP)).executes(c->
                    grantTestingBalance(c.getSource(),EntityArgument.getPlayer(c,"player"),IntegerArgumentType.getInteger(c,"amount"),false)))))
            .then(literal("workers").then(argument("player",EntityArgument.player())
                .then(argument("amount",IntegerArgumentType.integer(1,Cultivation.POINT_CAP)).executes(c->
                    grantTestingBalance(c.getSource(),EntityArgument.getPlayer(c,"player"),IntegerArgumentType.getInteger(c,"amount"),true)))))
            .then(literal("monarch").then(argument("player",EntityArgument.player())
                .then(literal("standard").then(literal("confirm").executes(c->policy(c.getSource(),EntityArgument.getPlayer(c,"player"),Cultivation.MonarchPolicy.STANDARD))))
                .then(literal("blocked").then(literal("confirm").executes(c->policy(c.getSource(),EntityArgument.getPlayer(c,"player"),Cultivation.MonarchPolicy.BLOCKED))))
                .then(literal("destroyable").then(literal("confirm").executes(c->policy(c.getSource(),EntityArgument.getPlayer(c,"player"),Cultivation.MonarchPolicy.DESTROYABLE))))));
    }
    /**
     * Operator test: unseals the soul and fills Tao to the cap, puts every physical stat at rank 10, fills every
     * circuit (with a Monarch), owns the whole Soul Tree and learns every ability. Your own character only. Not undoable
     * by command, so use a test world.
     */
    static int maxout(CommandSourceStack source,ServerPlayer p){
        var d=Meditation.journal(p);
        Tao.unseal(d);
        d.putInt("tao",Tao.CAP);d.putInt("taoLeft",Tao.CAP);
        d.putInt("soulPeak",Math.max(d.getIntOr("soulPeak",0),Tao.CAP));
        d.putInt("naturalPP",Cultivation.POINT_CAP);
        d.putInt("body",0xAAAAAAAA);
        if(Cultivation.monarch(d)){int m=0;for(int i=0;i<6;i++)m|=Circuits.cap(i)<<(4*i);d.putInt("circuits",m);}
        d.putString("soulNodes",String.join(",",eternia.progress.TreeData.NODES.keySet()));
        int learned=0;
        for(String k:eternia.progress.Abilities.ALL.keySet())if(!eternia.mythic.Mythic.is(k)&&PlayerPoints.learn(p,k))learned++;
        Meditation.get(p).setDirty();Body.apply(p,d);Energy.sync(p);eternia.progress.Progress.sync(p);
        int n=learned;
        source.sendSuccess(()->Component.literal("MAXED • Tao "+Tao.max(d)+" • all physical stats rank 10 • "
            +(Cultivation.monarch(d)?"all circuits full":"circuits need a Monarch")+" • "+eternia.progress.TreeData.NODES.size()
            +" Soul Tree nodes • "+n+" abilities learned (put them on keys in the Codex)").withColor(0xffce71),false);
        return 1;
    }
    // Explicit operator-only playtest grants. Normal training and worker conversion remain unchanged.
    static int grantTestingBalance(CommandSourceStack source,ServerPlayer p,int amount,boolean workers){
        var d=Meditation.journal(p);
        if(workers&&!Cultivation.monarch(d)){
            source.sendFailure(Component.literal("Workers require an attached Monarch. Native souls use natural physical points."));
            return 0;
        }
        if(Tao.ascended(d)){source.sendFailure(Component.literal("That soul has ascended: points mean nothing to it. Use /eternia admin tao."));return 0;}
        int before=workers?Cultivation.workers(d):Cultivation.natural(d);
        int added=Math.min(amount,Cultivation.POINT_CAP-before);
        if(added<=0){source.sendFailure(Component.literal("Testing balance is already at the safety cap."));return 0;}
        d.putInt(workers?"workers":"naturalPP",before+added);
        Meditation.get(p).setDirty();Body.apply(p,d);Energy.sync(p);
        source.sendSuccess(()->Component.literal("Playtest grant: "+added+(workers?" free workers":" natural physical points")+" to "+p.getScoreboardName()+". No normal progression cost was charged."),true);
        if(source.getEntity()!=p)Artisans.tell(p,"An operator granted "+added+(workers?" test workers.":" test physical points."));
        return 1;
    }
    static CompoundTag resetData(CompoundTag old,boolean reroll,long now){
        var next=new CompoundTag();
        var previous=Soul.read(old);
        if(reroll){
            next.putString("word",Soul.reroll(previous).name());
            // New provisional incarnation can have another aptitude.
            int prior=Cultivation.aptitude(old);
            next.putInt("aptitude",(prior+1+java.util.concurrent.ThreadLocalRandom.current().nextInt(2))%3);
        }else{
            next.putString("word",previous==null?Soul.assign(old).name():old.getStringOr("word",""));
            next.putInt("aptitude",Cultivation.aptitude(old));
            if(old.contains("monarchPolicy"))next.putString("monarchPolicy",Cultivation.policy(old).name());
            next.putBoolean("monarchDestroyed",Cultivation.destroyed(old));
        }
        next.putString("deeds",""); // a fresh start: old kills and wins are not counted again
        Tao.migrate(next,now);Cultivation.init(next);
        return next;
    }
    static int reset(CommandSourceStack source,ServerPlayer p,boolean reroll){
        var next=resetData(Meditation.journal(p),reroll,Meditation.clock(p));
        Meditation.cancel(p);Artisans.sessions.remove(p.getUUID());Cultivation.positions.remove(p);
        Meditation.replaceJournal(p,next);
        // Journal reconciles SYSTEMUS immediately. No onboarding GUI or character-selection state.
        var d=Meditation.journal(p);Body.apply(p,d);Energy.sync(p);Resistance.sync(p);
        source.sendSuccess(()->Component.literal("Eternia "+(reroll?"character rerolled":"core progression reset")+" for "+p.getScoreboardName()+". Inventory and external seals were left intact."),true);
        Artisans.tell(p,"An administrator reset your Eternia "+(reroll?"identity and progression.":"progression; identity was preserved."));
        return 1;
    }
    static int policy(CommandSourceStack source,ServerPlayer p,Cultivation.MonarchPolicy policy){
        var d=Meditation.journal(p);
        d.putString("monarchPolicy",policy.name());
        if(policy==Cultivation.MonarchPolicy.BLOCKED&&Cultivation.monarch(d))Cultivation.sever(d);
        if(policy==Cultivation.MonarchPolicy.STANDARD)d.putBoolean("monarchDestroyed",false);
        Meditation.get(p).setDirty();
        Body.apply(p,Meditation.journal(p));Energy.sync(p);Resistance.sync(p);
        source.sendSuccess(()->Component.literal(p.getScoreboardName()+" • Monarch policy "+policy),true);
        return inspect(source,p);
    }
    static int wordInfo(CommandSourceStack source,String key){
        var s=Soul.byName(key);
        if(s==null){source.sendFailure(Component.literal("Unknown Word record"));return 0;}
        var w=s.definition;
        source.sendSuccess(()->Component.literal(w.key()+" • "+w.status()+" • "+(w.rollable()?"TEST ROLL":"NOT ROLLABLE")),false);
        source.sendSuccess(()->Component.literal("Owner: "+(w.owner().isBlank()?"Unconfirmed / unassigned":w.owner())+" • Affinity: "+w.affinity()),false);
        source.sendSuccess(()->Component.literal(w.meaning()),false);
        source.sendSuccess(()->Component.literal("Domains: "+w.domains()+" • ability links: "+w.nativeAbilities()),false);return 1;
    }
    static int stage(CommandSourceStack source,ServerPlayer p,WordRegistry.Stage stage){
        var d=Meditation.journal(p);Soul.of(p);d.putString("wordStage",stage.name());Meditation.get(p).setDirty();
        source.sendSuccess(()->Component.literal(p.getScoreboardName()+" • test Word stage "+stage+"; no conceptual power or spirit form granted"),true);
        return 1;
    }
    static int inspect(CommandSourceStack source,ServerPlayer p){
        var d=Meditation.journal(p);var word=Soul.of(p);
        source.sendSuccess(()->Component.literal(p.getScoreboardName()+" • Word "+word+" • stage "+Soul.stage(d)+" • affinity "+word.affinity+" • "+Cultivation.aptitudeName(d)+" aptitude"),false);
        source.sendSuccess(()->Component.literal("Systemus "+(Meditation.get(p).systemus?"ACTIVE":"DORMANT")+" • "+(Cultivation.monarch(d)?"ATTACHED":"ABSENT")+" • policy "+Cultivation.policy(d)+" • destroyed "+Cultivation.destroyed(d)),false);
        source.sendSuccess(()->Component.literal("Tao "+Tao.current(d)+"/"+Tao.max(d)+(Tao.sealed(d)?" (sealed by Systemus)":"")+" • Mana "+Cultivation.mana(d)+"/"+Cultivation.manaMax(d)+" • Stamina "+Cultivation.stamina(d)+"/"+Cultivation.staminaMax(d)),false);
        source.sendSuccess(()->Component.literal("Natural PP "+Cultivation.natural(d)+" • fused PP "+Cultivation.fused(d)+" • free workers "+Cultivation.workers(d)+" • circuits "+(5*Circuits.used(d.getIntOr("circuits",0)))+"/200"),false);
        return 1;
    }
}
