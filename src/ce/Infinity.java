package ce;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import java.util.*;
public final class Infinity {
 private Infinity(){}
 static int upkeep(int rank){return 36-4*rank;}
 static int flightCost(int rank){return 17-2*rank;}
 static double radius(int rank){return 1.55+.15*rank;}
 static float speed(float base,int rank){return base*(1+.1f*rank);}
 static boolean absorb(CE.State s){
  if(s==null||!s.shield||s.energy<=0)return false;
  s.flash=6;return true;
 }
 public static boolean block(Object target,DamageSource source){
  return target instanceof ServerPlayerEntity p&&absorb(CE.states.get(p));
 }
 static final class Flight {
  final boolean allowed,wasFlying;
  final float base;
  Flight(PlayerAbilities a){allowed=a.allowFlying;wasFlying=a.flying;base=a.getFlySpeed();}
  void launch(PlayerAbilities a,int r){a.allowFlying=true;a.flying=true;a.setFlySpeed(speed(base,r));}
  void restore(PlayerAbilities a,boolean nativeMode){
   a.setFlySpeed(base);
   if(!nativeMode){a.allowFlying=allowed;a.flying=allowed&&wasFlying;}
  }
  void write(NbtCompound n,boolean nativeMode){
   var a=n.getCompound("abilities");a.putFloat("flySpeed",base);
   if(!nativeMode){a.putBoolean("mayfly",allowed);a.putBoolean("flying",allowed&&wasFlying);}
  }
 }
 public static void save(Object o,NbtCompound n){
  if(o instanceof ServerPlayerEntity p){
   var s=CE.states.get(p);if(s!=null&&s.borrowed!=null)s.borrowed.write(n,p.isCreative()||p.isSpectator());
  }
 }
 static void toggle(ServerPlayerEntity p,CE.State s,int id){
  if((id!=7&&!s.mode)||!s.skills.unlocked(id))return;
  if(id==7&&(p.isCreative()||p.hasVehicle()||p.isFallFlying())&&!s.air){
   p.sendMessage(Text.literal(p.isCreative()?"В творческом режиме полёт уже доступен":"Сначала прекрати движение на транспорте или элитрах"),true);return;
  }
  if(id==6)s.shield=!s.shield&&s.energy>0;
  if(id==6&&s.shield)s.motion.play(p,6,24);
  if(id==7)s.air=!s.air&&s.energy>0;
  reconcile(p,s);
 }
 static void reconcile(ServerPlayerEntity p,CE.State s){
  boolean nativeMode=p.isCreative()||p.isSpectator();
  if(!p.isAlive()||p.isSpectator()||s.energy<=0){s.shield=false;s.air=false;}
  if(!s.skills.unlocked(6))s.shield=false;
  if(nativeMode||!s.skills.unlocked(7)||p.hasVehicle())s.air=false;
  var a=p.getAbilities();
  if(s.air&&s.borrowed!=null&&!a.flying)s.air=false;
  if(s.air){
   int r=s.skills.rank(9);
   if(s.borrowed==null)s.borrowed=new Flight(a);
   if(!a.flying||a.getFlySpeed()!=speed(s.borrowed.base,r)){
    s.borrowed.launch(a,r);p.sendAbilitiesUpdate();
   }
   p.fallDistance=0;
  }else if(s.borrowed!=null){
   s.borrowed.restore(a,nativeMode);s.borrowed=null;
   if(!nativeMode&&p.isAlive()&&!a.flying&&!p.isOnGround()){
    p.fallDistance=0;
    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING,100,0,false,false,true));
   }
   p.sendAbilitiesUpdate();
  }
 }
 record Capture(ServerPlayerEntity owner,Vec3d velocity){}
 static final Map<ProjectileEntity,Capture> held=new IdentityHashMap<>();
 static void release(ServerWorld w){
  held.entrySet().removeIf(entry->{
   var shot=entry.getKey();var guard=entry.getValue().owner;
   if(shot.isRemoved())return true;
   if(shot.getWorld()!=w)return false;
   var s=CE.states.get(guard);
   if(s!=null&&s.shield&&guard.getWorld()==w&&guard.isAlive()&&shot.squaredDistanceTo(guard)<25)return false;
   shot.setVelocity(entry.getValue().velocity);shot.velocityModified=true;return true;
  });
 }
 static Vec3d slow(Vec3d delta,Vec3d velocity,double radius){
  double dist=delta.length();
  if(dist<.001)return Vec3d.ZERO;
  double closing=velocity.dotProduct(delta)/dist;
  if(closing<=0)return velocity;
  double remaining=Math.max(0,dist-radius);
  return velocity.multiply(Math.min(1,remaining*.38/closing));
 }
 static void protect(ServerWorld w){
  release(w);
  for(var p:w.getPlayers()){
   var s=CE.states.get(p);
   if(s==null||!s.shield||!p.isAlive()||p.isSpectator())continue;
   double radius=radius(s.skills.rank(8));var mid=p.getBoundingBox().getCenter();
   for(var e:w.getOtherEntities(p,p.getBoundingBox().expand(8),e->e instanceof LivingEntity||e instanceof ProjectileEntity)){
    if(e.isSpectator()||p.isTeammate(e)||e.hasVehicle()||p.isConnectedThroughVehicle(e))continue;
    var delta=mid.subtract(e.getBoundingBox().getCenter());
    if(e instanceof ProjectileEntity shot){
     if(shot.getOwner()==p)continue;
     var grip=held.get(shot);
     if(grip!=null&&grip.owner!=p)continue;
     var vel=shot.getVelocity();
     if(grip==null&&(vel.lengthSquared()<.0001||vel.dotProduct(delta)<=0))continue;
     var next=grip!=null?Vec3d.ZERO:slow(delta,vel,radius);
     if(grip==null&&next.squaredDistanceTo(vel)<1e-8)continue;
     if(grip==null&&delta.length()<=radius+.14){held.put(shot,new Capture(p,vel));next=Vec3d.ZERO;s.flash=6;}
     shot.setVelocity(next);shot.velocityModified=true;
    }else if(e instanceof LivingEntity mob&&delta.length()<radius+1.3&&Limitless.valid(p,mob)){
     var flat=delta.multiply(1,0,1);
     double gap=flat.length()-radius;
     var vel=mob.getVelocity();
     var next=slow(flat,vel,radius);
     if(gap<0)next=next.subtract(flat.normalize().multiply(Math.min(.32,-gap*.5)));
     if(vel.squaredDistanceTo(next)>1e-6){mob.setVelocity(next);mob.velocityModified=true;}
    }
   }
  }
 }
}
