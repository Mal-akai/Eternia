package eternia.progress;

import eternia.artisans.PlayerPoints;
import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import static eternia.progress.Abilities.*;

/** Player journals retain charges. Reactions, rests and manifestations end with the session. */
public final class Campaign {
    private Campaign() {}
    private record Move(String id, String name, String text, int charges, int stress, int seconds, int tier) {}
    private static final Map<String,Move> moves = new LinkedHashMap<>();
    static void install() {
        add("zero","Déjà Vu","ECHO",
            new Move("foresee","Déjà Vu","For 3s the next enemy hit has a second chance to miss (50%).",1,1,3,0),
            new Move("repeat","Do That Again","Loop a visible mob in place for 2s on a failed save.",2,2,5,0),
            new Move("second","Give Me a Second","Accelerate movement and work for 6s.",1,1,6,0),
            new Move("undo","Undo","Recover the last hit within 3s, capped at your former health.",2,3,10,1));
        var escape = new Move("escape","Quick Getaway","Leave smoke and shake off pursuers within 6 blocks. Run faster for 5s.",1,1,6,0);
        add("origin","Escape","PULL",escape);
        add("aion","Personal Space","PULL",
            new Move("space","Personal Space","Read target distance and repel visible foes within 3 blocks.",1,1,4,0),
            new Move("blink","Physics Is Optional","Blink up to 4.5 blocks through clear space.",1,1,3,0),
            new Move("draw","Get Over Here","Pull a nearby foe. Crouch to draw a loose item within 6 blocks.",1,1,4,0),escape);
        add("navar","BULLSHIT","SHAPE",
            new Move("doubt","Calling Bullshit","Challenge the next enemy hit within 3s. A second roll can erase it.",1,1,3,0),
            new Move("pretend","Trust Me Bro","Conjure a springboard for 8s. Crouch to make a wall instead. Step onto your own spring to test belief.",1,1,3,0),
            new Move("plot","Plot Armour","For 3s absorb 1d10 + 3 + mastery tier from the next hit.",2,2,5,0));
    }
    static void add(String key, String name, String word, Move... set) {
        var list = new ArrayList<Packages.Skill>();
        for (Move m : set) {
            String id = "campaign_" + m.id();
            moves.put(id,m);
            ALL.putIfAbsent(id,new Ability(id,m.name(),m.text(),Ability.Fuel.STAMINA,0,m.seconds()*20,p -> perform(p,m.id())));
            list.add(new Packages.Skill(id,m.name(),id,m.tier()));
        }
        String id = "campaign_" + key;
        Packages.ALL.put(id,new Packages.Pack(id,name,set[0].text(),word,List.copyOf(list)));
    }

    static class State {
        long nextCheck, overclockEnd, reactionEnd, hitTime, crisisEnd, restStart, formEnd;
        float before, lost;
        boolean plot, wall;
        Vec3 rest, form;
        Object dimension;
    }
    private static final Map<UUID,State> sessions = new HashMap<>();
    static State state(ServerPlayer p) { return sessions.computeIfAbsent(p.getUUID(), k -> new State()); }
    static long now(ServerPlayer p) { return p.level().getGameTime(); }
    static void tell(ServerPlayer p,String s) { p.sendOverlayMessage(Component.literal(s)); }
    static int roll(ServerPlayer p,int sides) { return p.getRandom().nextInt(sides)+1; }
    static int charges(ServerPlayer p) { return PlayerPoints.journal(p).getIntOr("giftCharges",4); }
    static int risk(ServerPlayer p) { return PlayerPoints.journal(p).getIntOr("giftRisk",0); }
    static String meter(ServerPlayer p) {
        var pack = Packages.owned(p);
        String label = pack == null ? "Risk" : switch(pack.id()) {
            case "campaign_zero" -> "Instability";
            case "campaign_aion" -> "Displacement";
            case "campaign_navar" -> "Rejection";
            default -> "Risk";
        };
        return charges(p)+"/4 charges • "+label+" "+risk(p)+"/10";
    }
    static int price(String id,int tier) {
        return moves.containsKey(id) ? moves.get(id).charges() : 1 + tier/2;
    }
    static int price(ServerPlayer p,String id) {
        var pack = Packages.owned(p);
        if (pack != null) for (var skill : pack.skills())
            if (skill.cast().equals(id)) return price(id,skill.tier());
        return 0;
    }
    static boolean allowed(ServerPlayer p,int cost) {
        State s = sessions.get(p.getUUID());
        if (s != null && s.crisisEnd > now(p)) { tell(p,"Is any of this real?"); return false; }
        if (cost <= charges(p)) return true;
        if (Packages.owned(p)!=null && Packages.owned(p).id().equals("campaign_zero")) {
            if (s != null && s.overclockEnd>now(p)) {
                if (p.getHealth()>6*(cost-charges(p))) return true;
                tell(p,"Too little health to survive a worst-case overclock.");
                return false;
            }
            tell(p,"Rest or use /campaign overclock to risk health.");
            return false;
        }
        tell(p,meter(p)+" • /campaign rest"); return false;
    }
    static void spent(ServerPlayer p,String id,int cost) {
        var d = PlayerPoints.journal(p);
        int before=charges(p);
        int stress=moves.containsKey(id)?moves.get(id).stress():cost;
        var r = before<cost ? TableRules.overclock(before,risk(p),cost,stress)
            : TableRules.spend(before,risk(p),cost,stress,roll(p,20));
        if (before<cost) {
            state(p).overclockEnd=0;
            int loss=0;
            for(int i=before;i<cost;i++) loss+=roll(p,6);
            p.setHealth(Math.max(1f,p.getHealth()-loss));
            p.sendSystemMessage(Component.literal("Overclock • Lost "+loss+" health."));
        }
        d.putInt("giftCharges",r.charges());
        d.putInt("giftRisk",r.risk());
        PlayerPoints.save(p);
        // A lineage responds to spending the final charge. A memory shapes the first cast after rest.
        if (before>0 && r.charges()==0) switch (d.getStringOr("race","")) {
            case "human" -> PlayerPoints.restoreStamina(p,12);
            case "demon" -> p.addEffect(new MobEffectInstance(MobEffects.SPEED,80,1));
            case "dragon" -> p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,80,0));
        }
        if (before==4) switch (d.getStringOr("background","")) {
            case "collector" -> {
                for(var item:level(p).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    p.getBoundingBox().inflate(8),it->it.isAlive() && p.distanceToSqr(it)<=64)) {
                    level(p).sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,item.getX(),item.getY()+.25,item.getZ(),12,.1,.3,.1,.01);
                }
            }
            case "courier" -> PlayerPoints.restoreStamina(p,10);
            case "performer" -> distract(p);
            case "warrior" -> p.addEffect(new MobEffectInstance(MobEffects.STRENGTH,60,0));
            case "explorer" -> p.addEffect(new MobEffectInstance(MobEffects.SPEED,100,0));
            case "crafter" -> p.addEffect(new MobEffectInstance(MobEffects.HASTE,200,0));
            case "scholar" -> {
                var target=aimed(p,16);
                if(target!=null && foes(p,16).contains(target)) target.addEffect(new MobEffectInstance(MobEffects.GLOWING,100,0));
            }
            case "warden" -> {
                for(var friend:level(p).getEntitiesOfClass(ServerPlayer.class,p.getBoundingBox().inflate(4),
                    other -> other==p || p.isAlliedTo(other))) friend.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,60,0));
            }
            case "climber" -> p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,160,0));
        }
        String msg = "";
        if (r.backlash()) {
            switch (Packages.owned(p).id()) {
                case "campaign_zero" -> {
                    if (roll(p,2)==1) {
                        msg="Aged sixty years! ";
                        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,120,1));
                    } else {
                        msg="Eight years old again! ";
                        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,120,0));
                    }
                }
                case "campaign_aion" -> {
                    msg="Gravity slipped! ";
                    p.addEffect(new MobEffectInstance(MobEffects.LEVITATION,30,0));
                }
                case "campaign_navar" -> {
                    msg="The audience sees through you! ";
                    p.addEffect(new MobEffectInstance(MobEffects.GLOWING,100,0));
                }
                default -> {
                    String effect = TableRules.backlash(Packages.owned(p).word());
                    msg=effect+" • ";
                    var penalty=switch(effect) {
                        case "Exposed" -> MobEffects.GLOWING;
                        case "Rooted" -> MobEffects.SLOWNESS;
                        case "Spent" -> MobEffects.HUNGER;
                        case "Unsteady hands" -> MobEffects.MINING_FATIGUE;
                        case "Afterimage" -> MobEffects.DARKNESS;
                        case "Weightless" -> MobEffects.LEVITATION;
                        default -> MobEffects.WEAKNESS;
                    };
                    p.addEffect(new MobEffectInstance(penalty,effect.equals("Weightless")?24:80,0));
                }
            }
        }
        tell(p,msg+meter(p));
    }

    private static void distract(ServerPlayer p) {
        for (var mob:level(p).getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(6),
            m -> m.getTarget()==p && p.distanceToSqr(m)<=36 && p.hasLineOfSight(m))) mob.setTarget(null);
    }

    private static boolean perform(ServerPlayer p,String move) {
        var s=state(p);
        var w=level(p);
        switch(move) {
            case "foresee","doubt","plot" -> {
                if(s.reactionEnd>now(p)) return false;
                s.plot=move.equals("plot");
                s.reactionEnd=now(p)+60;
            }
            case "undo" -> {
                if(s.lost<=0 || now(p)-s.hitTime>60 || p.getHealth()>=s.before) return false;
                p.setHealth(Math.min(s.before,p.getHealth()+s.lost));
                s.lost=0;
            }
            case "escape" -> {
                w.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,p.getX(),p.getY()+1,p.getZ(),65,.6,.6,.6,.04);
                distract(p);
                p.addEffect(new MobEffectInstance(MobEffects.SPEED,100,2));
            }
            case "second" -> {
                p.addEffect(new MobEffectInstance(MobEffects.SPEED,120,2));
                p.addEffect(new MobEffectInstance(MobEffects.HASTE,120,1));
            }
            case "repeat","draw" -> {
                if(move.equals("draw") && p.isShiftKeyDown()) {
                    var item=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,p.getBoundingBox().inflate(6),
                        it -> it.isAlive() && p.distanceToSqr(it)<=36 && p.hasLineOfSight(it)
                            && p.getLookAngle().dot(it.position().subtract(p.getEyePosition()).normalize())>.94)
                        .stream().min(Comparator.comparingDouble(it->p.distanceToSqr(it))).orElse(null);
                    if(item==null) return false;
                    item.setDeltaMovement(p.getEyePosition().subtract(item.position()).normalize().scale(.85));
                    item.needsSync=true;
                    return true;
                }
                var t=aimed(p,move.equals("draw")?6:12);
                if(t==null || !foes(p,12).contains(t)) return false;
                if(move.equals("repeat")) {
                    if(!(t instanceof Mob)) return false;
                    if(roll(p,20)<13) t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,40,9));
                    else p.sendSystemMessage(Component.literal("The target resisted the loop."));
                } else {
                    if(t.getBbWidth()>3 || t.getBbHeight()>4) return false;
                    t.setDeltaMovement(p.position().subtract(t.position()).normalize().scale(1.1).add(0,.2,0));
                    if(t instanceof ServerPlayer other) launch(other); else t.needsSync=true;
                }
            }
            case "space" -> {
                var t=aimed(p,24);
                if(t!=null) p.sendSystemMessage(Component.literal("Distance • "+Math.round(p.distanceTo(t)*10)/10.0+" blocks"));
                var nearby=foes(p,3).stream().filter(p::hasLineOfSight).toList();
                if(nearby.isEmpty() && t==null) return false;
                for(var e:nearby) push(e,p.position(),1,.25);
            }
            case "blink" -> {
                if(p.isPassenger()) return false;
                Vec3 end=p.position();
                for(int i=1;i<=18;i++) {
                    var delta=p.getLookAngle().scale(.25*i);
                    var pos=BlockPos.containing(p.position().add(delta));
                    if(!w.hasChunkAt(pos)||w.isOutsideBuildHeight(pos)||!w.getWorldBorder().isWithinBounds(pos)
                        || !w.noCollision(p,p.getBoundingBox().move(delta))) break;
                    end=p.position().add(delta);
                }
                if(end.distanceToSqr(p.position())<.25) return false;
                return p.teleportTo(w,end.x,end.y,end.z,Set.of(),p.getYRot(),p.getXRot(),false);
            }
            case "pretend" -> {
                var delta=p.getLookAngle().multiply(1,0,1).normalize().scale(2.5);
                if(delta.lengthSqr()<1 || !w.noCollision(p,p.getBoundingBox().expandTowards(delta))) return false;
                s.form=p.position().add(delta);
                s.formEnd=now(p)+160;
                s.dimension=w.dimension();
                s.wall=p.isShiftKeyDown();
            }
            default -> {return false;}
        }
        return true;
    }

    // Table checks are announced locally so the GM and nearby players can see the same dice.
    static int check(ServerPlayer p,boolean improvise) {
        var pack=Packages.owned(p);
        if(pack==null || !p.isAlive() || !allowed(p,0)) return 0;
        var session=state(p);
        if(session.nextCheck>now(p)) return 0;
        session.nextCheck=now(p)+40;
        boolean navar=pack.id().equals("campaign_navar")
            && PlayerPoints.journal(p).getStringOr("background","").equals("performer");
        int first=roll(p,20), second=roll(p,20);
        String result=navar && !improvise ? "All Thumbs • automatic failure"
            : navar ? first+" and "+second+" • keep "+Math.max(first,second) : Integer.toString(first);
        var line=Component.literal(p.getName().getString()+(improvise?" • Improvisation • ":" • Sleight of Hand • ")+result);
        for(var witness:level(p).getEntitiesOfClass(ServerPlayer.class,p.getBoundingBox().inflate(12),
                t->p.distanceToSqr(t)<=144)) witness.sendSystemMessage(line);
        return 1;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(Campaign::beforeDamage);
        NeoForge.EVENT_BUS.addListener(Campaign::afterDamage);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->sessions.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e)->sessions.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.AttackEntityEvent e)->{
            if(e.getEntity() instanceof ServerPlayer actor && e.getTarget() instanceof ServerPlayer target
                && actor.getMainHandItem().isEmpty() && actor.distanceToSqr(target)<=9 && actor.hasLineOfSight(target)) {
                var s=sessions.get(target.getUUID());
                if(s!=null && s.crisisEnd>now(target)) {
                    s.crisisEnd=0;
                    tell(target,"That slap felt real.");
                    e.setCanceled(true);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e)->
            e.getDispatcher().register(Commands.literal("campaign")
                .executes(c->{
                    var p=c.getSource().getPlayerOrException();
                    p.sendSystemMessage(Component.literal(meter(p)+" • /campaign rest • Stay still for 15s to ease risk or 60s to refill."));
                    return 1;
                })
                .then(Commands.literal("improvise").executes(c->check(c.getSource().getPlayerOrException(),true)))
                .then(Commands.literal("sleight").executes(c->check(c.getSource().getPlayerOrException(),false)))
                .then(Commands.literal("overclock").executes(c->{
                    var p=c.getSource().getPlayerOrException();
                    if(Packages.owned(p)==null || !Packages.owned(p).id().equals("campaign_zero")) return 0;
                    state(p).overclockEnd=now(p)+100;
                    tell(p,"Overclock armed for 5s • 1d6 health per missing charge and certain backlash.");
                    return 1;
                }))
                .then(Commands.literal("rest").executes(c->{
                    var p=c.getSource().getPlayerOrException();
                    if(Packages.owned(p)==null || !p.isAlive() || !p.onGround() || !allowed(p,0)) return 0;
                    var s=state(p);
                    s.rest=p.position();
                    s.restStart=now(p);
                    s.dimension=p.level().dimension();
                    tell(p,"Resting • Stay still for 15s / 60s.");
                    return 1;
                }))
                .then(Commands.literal("trial").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.argument("player",net.minecraft.commands.arguments.EntityArgument.player()).executes(c->{
                        var p=net.minecraft.commands.arguments.EntityArgument.getPlayer(c,"player");
                        var old=Packages.owned(p);
                        if(old==null || !old.id().equals("campaign_origin")) return 0;
                        Packages.choose(p,Packages.ALL.get("campaign_aion"));
                        Progress.autoSlot(p,"campaign_space");
                        Progress.sync(p);
                        p.sendSystemMessage(Component.literal("Soul trial complete • Escape has become Personal Space. Quick Getaway remains yours."));
                        return 1;
                    })))
                .then(Commands.literal("trio").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c->{
                    var p=c.getSource().getPlayerOrException();
                    if(!eternia.creation.Creation.pending(p)) return 0;
                    PlayerPoints.journal(p).putBoolean("campaignOffers",true);
                    PlayerPoints.save(p);
                    eternia.creation.Creation.open(p);
                    return 1;
                }))));
    }

    static void beforeDamage(LivingDamageEvent.Pre e) {
        if(e.getSource().getEntity() instanceof ServerPlayer attacker) {
            var a=sessions.get(attacker.getUUID());
            if(a!=null) a.rest=null;
        }
        if(!(e.getEntity() instanceof ServerPlayer p) || e.getNewDamage()<=0) return;
        var s=sessions.get(p.getUUID());
        if(s==null && Packages.owned(p)!=null && Packages.owned(p).id().equals("campaign_zero")) s=state(p);
        if(s==null) return;
        s.rest=null;
        if(s.reactionEnd>now(p) && (s.plot || e.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity)) {
            s.reactionEnd=0;
            if(s.plot) e.setNewDamage(Math.max(0,e.getNewDamage()-roll(p,10)-3-Packages.tier(p)));
            else if(roll(p,20)<=10) e.setNewDamage(0);
        }
        s.before=p.getHealth();
        s.lost=0;
    }
    static void afterDamage(LivingDamageEvent.Post e) {
        if(!(e.getEntity() instanceof ServerPlayer p) || e.getInflictedDamage()<=0 || !p.isAlive()) return;
        var s=sessions.get(p.getUUID());
        if(s==null) return;
        s.crisisEnd=0;
        s.hitTime=now(p);
        s.lost=Math.min(s.before-p.getHealth(),e.getInflictedDamage());
    }
    static void tick(ServerPlayer p) {
        var s=sessions.get(p.getUUID());
        if(s==null || !p.isAlive()) return;
        long time=now(p);
        if(s.dimension!=p.level().dimension()) { s.form=null; s.rest=null; }
        if(s.rest!=null) {
            if(s.rest.distanceToSqr(p.position())>.09 || !p.onGround()) {
                s.rest=null;
                tell(p,"Rest interrupted");
            } else {
                long elapsed=time-s.restStart;
                var d=PlayerPoints.journal(p);
                if(elapsed==300) {
                    d.putInt("giftRisk",TableRules.shortRest(risk(p),roll(p,4)));
                    PlayerPoints.save(p);
                    tell(p,"Short rest • "+meter(p));
                }
                if(elapsed>=1200) {
                    d.putInt("giftRisk",0);
                    d.putInt("giftCharges",4);
                    PlayerPoints.save(p);
                    s.rest=null;
                    tell(p,"Long rest • "+meter(p));
                }
            }
        }
        if(s.crisisEnd>time) {
            p.addEffect(new MobEffectInstance(eternia.power.Status.PARALYSIS,2,0,false,false));
            if(time%20==0) tell(p,"Did I make all this? • A slap or damage breaks the crisis.");
        }
        if(s.form==null) return;
        if(time>=s.formEnd) { s.form=null; return; }
        Vec3 at=s.form;
        if(time%4==0) level(p).sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,at.x,at.y+(s.wall?1:.1),at.z,
            12,.55,s.wall?.65:.04,.55,0);
        if(s.wall) {
            if(time%4==0) for(var t:foes(p,12))
                if(t.position().distanceToSqr(at)<2.25 && p.hasLineOfSight(t)) push(t,at,.45,.08);
        } else if(p.position().distanceToSqr(at)<1 && p.onGround()) {
            s.form=null;
            // Choosing to put your full weight on a conjured surface is the belief test.
            boolean believes=roll(p,20)<=5;
            if(TableRules.crisis(believes,roll(p,20))) {
                s.crisisEnd=time+120;
                tell(p,"If that was real, what else did I make?");
            } else {
                p.setDeltaMovement(0,.9,0);
                launch(p);
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,80,0));
            }
        }
    }
}
