package eternia.dragonkind;
import java.util.WeakHashMap;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

final class Launch {
 static final ResourceLocation CHARGE=id("launch_charge"),STROKE=id("launch_stroke");
 static ResourceLocation id(String key){return ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,key);}
 record Input(boolean held) implements CustomPacketPayload{
  static final Type<Input> TYPE=new Type<>(id("launch"));
  public Type<Input> type(){return TYPE;}
 }
 static final class State{
  final LaunchCycle cycle=new LaunchCycle();
  int until=-1,boost=-1,stroke=-1;
  double base,x,z;
  String affinity;
  Object dimension;
 }
 static final WeakHashMap<ServerPlayer,State> states=new WeakHashMap<>();
 static void register(RegisterPayloadHandlersEvent e){
  e.registrar("55").playToServer(Input.TYPE,
   net.minecraft.network.codec.ByteBufCodecs.BOOL.map(Input::new,Input::held),(msg,ctx)->{
    if(ctx.player() instanceof ServerPlayer p&&DragonWings.equipped(p)){
     var s=states.computeIfAbsent(p,k->new State());
     s.until=msg.held?p.tickCount+3:-1;
     if(!msg.held){s.cycle.charge=0;s.cycle.locked=false;}
    }
   });
 }
 static void flag(ServerPlayer p,ResourceLocation key,boolean show){
  var attr=p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
  if(attr==null||attr.hasModifier(key)==show)return;
  if(show)attr.addTransientModifier(new AttributeModifier(key,0,AttributeModifier.Operation.ADD_VALUE));
  else attr.removeModifier(key);
 }
 static void kick(ServerPlayer p){
  p.setDeltaMovement(0,LaunchCycle.KICK,0);p.hurtMarked=true;
  p.playSound(SoundEvents.ENDER_DRAGON_FLAP,1.8f,.72f);
  var w=p.serverLevel();
  for(int i=0;i<32;i++){
   double a=i*Math.PI/16;
   w.sendParticles(ParticleTypes.CLOUD,p.getX()+1.2*Math.cos(a),p.getY()+.18,p.getZ()+1.2*Math.sin(a),0,Math.cos(a),-.16,Math.sin(a),.32);
  }
 }
 static void tick(ServerPlayer p){
  var s=states.get(p);if(s==null)return;
  int now=p.tickCount;
  if(!DragonWings.equipped(p)||!p.isAlive()||p.isSpectator()||p.isPassenger()){
   flag(p,CHARGE,false);flag(p,STROKE,false);states.remove(p);return;
  }
  var affinity=DragonWings.affinity(p);
  if(s.dimension!=p.level().dimension()||!affinity.equals(s.affinity)){
   s.dimension=p.level().dimension();s.affinity=affinity;s.boost=s.stroke=-1;s.cycle.charge=0;
  }
  boolean free=!p.isShiftKeyDown()&&!p.isInWaterOrBubble()&&!p.isInLava()&&!p.getAbilities().flying&&!p.isFallFlying();
  if(s.cycle.charge==0){s.x=p.getX();s.z=p.getZ();}
  double x=s.x-p.getX(),z=s.z-p.getZ();
  boolean ready=free&&p.onGround()&&p.getKnownMovement().horizontalDistanceSqr()<.0004&&x*x+z*z<.0025;
  if(s.cycle.step(now<=s.until,ready)){
   if(p.level().noCollision(p,p.getBoundingBox().expandTowards(0,4,0))){
    s.base=p.getY();s.boost=now+24;s.stroke=now+9;kick(p);
   }else s.cycle.cooldown=0;
  }else if(s.boost>=now){
   double rise=p.getY()-s.base;
   if(!free||rise<-.1||rise>50||p.onGround()&&rise>0)s.boost=-1;
   else if(rise>=38&&p.getKnownMovement().y>0){
    if(p.level().noCollision(p,p.getBoundingBox().expandTowards(0,4,0))){
     kick(p);s.stroke=now+9;
    }
    s.boost=-1;
   }
  }
  int n=s.cycle.charge;
  if(n>0&&n%5==0){
   p.serverLevel().sendParticles(ParticleTypes.END_ROD,p.getX(),p.getY()+.25,p.getZ(),n/5,.65,.18,.65,.015);
   p.playSound(SoundEvents.AMETHYST_BLOCK_CHIME,.45f,.55f+n*.035f);
  }
  flag(p,CHARGE,n>0);flag(p,STROKE,now<s.stroke&&free);
 }
}
