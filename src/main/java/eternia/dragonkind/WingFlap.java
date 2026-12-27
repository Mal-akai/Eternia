package eternia.dragonkind;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

final class WingFlap {
    static final Identifier FLAG=Identifier.fromNamespaceAndPath(Dragonkind.ID,"wing_thrust");
    private static final AttributeModifier ACTIVE=new AttributeModifier(FLAG,0,AttributeModifier.Operation.ADD_VALUE);
    private static final WeakHashMap<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer,Long> PENDING=new WeakHashMap<>();
    record Request() implements CustomPacketPayload {
        static final Type<Request> TYPE=new Type<>(Identifier.fromNamespaceAndPath(Dragonkind.ID,"wing_flap"));
        static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.unit(new Request());
        @Override public Type<Request> type(){return TYPE;}
    }
    static final Identifier BRAKING=Identifier.fromNamespaceAndPath(Dragonkind.ID,"air_brake");
    private static final AttributeModifier BRAKE=new AttributeModifier(BRAKING,0,AttributeModifier.Operation.ADD_VALUE);
    private static final WeakHashMap<ServerPlayer,Integer> AIR=new WeakHashMap<>();
    record Brake() implements CustomPacketPayload{
        static final Type<Brake> TYPE=new Type<>(Identifier.fromNamespaceAndPath(Dragonkind.ID,"air_brake"));
        public Type<Brake> type(){return TYPE;}
    }
    private static final WeakHashMap<ServerPlayer,Integer> since=new WeakHashMap<>();
    static boolean braking(ServerPlayer p){return AIR.getOrDefault(p,-1)>=p.tickCount;}
    /** Holds the air brake for some ticks; 0 lets go. */
    static void brakeFor(ServerPlayer p,int ticks){if(ticks>0)AIR.put(p,p.tickCount+ticks);else AIR.remove(p);}
    static void slow(ServerPlayer p){
        var attr=p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        boolean slowing=braking(p)&&eligible(p)&&!p.isShiftKeyDown();
        if(attr!=null){
            if(slowing&&!attr.hasModifier(BRAKING))attr.addTransientModifier(BRAKE);
            if(!slowing&&attr.hasModifier(BRAKING))attr.removeModifier(BRAKING);
        }
        if(!slowing){since.remove(p);if(!braking(p)||!DragonWings.equipped(p))AIR.remove(p);return;}
        var v=p.getKnownMovement();
        int held=p.tickCount-since.computeIfAbsent(p,k->p.tickCount);
        if(Aerobatics.hover(held,v.horizontalDistanceSqr(),v.y)&&p.mayFly()){
            p.stopFallFlying();p.getAbilities().flying=true;p.onUpdateAbilities();
            p.setDeltaMovement(v.scale(.85));p.needsSync=true;
        }
    }
    static void register(RegisterPayloadHandlersEvent event){
        Launch.register(event);
        AirRoll.register(event);
        event.registrar("55").playToServer(Brake.TYPE,StreamCodec.unit(new Brake()),(msg,ctx)->{
            if(ctx.player() instanceof ServerPlayer p&&eligible(p)&&!p.isShiftKeyDown())brakeFor(p,4);
        });
        event.registrar("55").playToClient(Impact.TYPE,Impact.CODEC,(p,c)->p.accept(c.player().level()));
        event.registrar("55").playToServer(Request.TYPE,Request.CODEC,(msg,ctx)->{
            if(ctx.player() instanceof ServerPlayer p)flap(p);
        });
    }
    static boolean eligible(Player p){
        return !p.isShiftKeyDown()&&(DragonWings.equipped(p)||eternia.race.NaturalWings.powered(p))&&p.isAlive()&&!p.isSpectator()&&!p.isPassenger()&&!p.onGround()&&!p.isInWater()&&!p.getAbilities().flying&&p.isFallFlying();
    }
    static boolean surf(Player p){
        return p.isSwimming()&&p.isUnderWater()&&p.isAlive()&&!p.isPassenger()&&!p.isSpectator()
            &&!p.getAbilities().flying&&DragonWings.equipped(p)&&DragonWings.affinity(p).equals("water");
    }
    private static void flap(ServerPlayer p){
        if(braking(p)||p.isShiftKeyDown()&&!surf(p))return;
        boolean swimming=surf(p);
        if(!swimming&&!eligible(p))return;
        long now=p.level().getGameTime();
        Long last=LAST.get(p);
        if(last!=null&&now>=last&&now-last<WingThrust.PERIOD){
            // Absorb small variations in packet arrival without allowing extra thrust.
            if(now-last>=WingThrust.PERIOD-2)PENDING.put(p,last+WingThrust.PERIOD);
            return;
        }
        PENDING.remove(p);
        LAST.put(p,now);
        // Use the latest movement accepted by the server, not a previous impulse.
        Vec3 v=p.getKnownMovement(), d=p.getLookAngle();
        if(!Double.isFinite(v.lengthSqr())||v.lengthSqr()>=WingThrust.CAP*WingThrust.CAP)return;
        var prev=new WingRig.P(v.x,v.y,v.z);var aim=new WingRig.P(d.x,d.y,d.z);
        var next=swimming?WingThrust.swim(prev,aim):WingThrust.apply(prev,aim,DragonWings.affinity(p));
        if(next==prev||(!DragonWings.equipped(p)&&!eternia.race.NaturalWings.boost(p)))return;
        if(swimming)p.level().sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE,p.getX(),p.getY()+.3,p.getZ(),7,.38,.18,.38,.06);
        if(last==null||now-last>=20||p.getRandom().nextInt(3)==0)
            p.playSound(swimming?net.minecraft.sounds.SoundEvents.PLAYER_SWIM:net.minecraft.sounds.SoundEvents.ENDER_DRAGON_FLAP,.43f,swimming?1.3f:1.6f);
        p.setDeltaMovement(next.x(),next.y(),next.z());
        // The rider predicts gliding locally. Tracker sync alone can leave that client
        // flying at the old speed even though the server accepted the flap.
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
        p.needsSync=true;
        var attr=p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if(attr!=null&&!attr.hasModifier(FLAG))attr.addTransientModifier(ACTIVE);
    }
    static void tick(ServerPlayer p){
        if(p.isShiftKeyDown()&&!surf(p)){AIR.remove(p);PENDING.remove(p);}
        Launch.tick(p);
        slow(p);
        Long pending=PENDING.get(p);
        if(pending!=null){
            long tick=p.level().getGameTime();
            if((!eligible(p)&&!surf(p))||tick>pending+1||tick<pending-2)PENDING.remove(p);
            else if(tick>=pending)flap(p);
        }
        var attr=p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if(attr==null||!attr.hasModifier(FLAG))return;
        Long last=LAST.get(p);
        long now=p.level().getGameTime();
        if((!eligible(p)&&!surf(p))||last==null||now<last||now-last>=WingThrust.PERIOD)attr.removeModifier(FLAG);
    }
}
