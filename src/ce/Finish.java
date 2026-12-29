package ce;
import java.util.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.*;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;

public final class Finish {
 static final int WIND=54,CONTACT=78,LAUNCH=CONTACT+60,END=LAUNCH+18;
 static final int START=-4,THROW=-5,STOP=-6;
 record Mark(ServerPlayerEntity player,DamageSource source,CE.Impact impact){}
 static final Map<LivingEntity,Mark> marks=new IdentityHashMap<>();
 static final Map<MobEntity,Finish> targets=new IdentityHashMap<>();
 static final Map<ServerPlayerEntity,Finish> players=new IdentityHashMap<>();
 final MobEntity mob;
 final ServerPlayerEntity player;
 final DamageSource source;
 final Vec3d anchor,start,axis;
 int age;
 boolean stopped;
 Finish(MobEntity m,Mark mark){
  mob=m;player=mark.player;source=mark.source;
  start=m.getPos();anchor=player.getPos();
  axis=direction(anchor,start,player.getYaw());
 }
 static Vec3d direction(Vec3d a,Vec3d b,float yaw){
  Vec3d v=b.subtract(a).multiply(1,0,1);
  return v.lengthSquared()<.0001?Vec3d.fromPolar(0,yaw):v.normalize();
 }
 static boolean hostile(MobEntity m,ServerPlayerEntity p){
  var type=m.getType();
  if(type.getSpawnGroup()!=SpawnGroup.MONSTER||m.isTeammate(p))return false;
  if(type==EntityType.ENDERMAN||type==EntityType.SPIDER||type==EntityType.CAVE_SPIDER||
      type==EntityType.PIGLIN||type==EntityType.ZOMBIFIED_PIGLIN)
   return m.getTarget()==p;
  return true;
 }
 static void mark(LivingEntity t,ServerPlayerEntity p,DamageSource d,CE.Impact hit){
  marks.put(t,new Mark(p,d,hit));
 }
 public static boolean held(Entity e){return e instanceof MobEntity m&&targets.containsKey(m);}
 static boolean busy(ServerPlayerEntity p){return players.containsKey(p);}
 public static boolean begin(LivingEntity t,DamageSource d){
  if(!(t instanceof MobEntity mob)||t.getWorld().isClient||t.hasVehicle()||t.hasPassengers())return false;
  var mark=marks.get(t);
  if(mark==null||mark.source!=d||!hostile(mob,mark.player)||busy(mark.player)||held(t)||!mark.player.isAlive())return false;
  marks.remove(t);
  var f=new Finish(mob,mark);
  targets.put(mob,f);players.put(f.player,f);
  mob.setHealth(Math.min(1,mob.getMaxHealth()));mob.setVelocity(Vec3d.ZERO);mob.velocityModified=true;
  f.message(START);f.sound(SoundEvents.BLOCK_BEACON_POWER_SELECT,.66f);
  return true;
 }
 static void impact(ServerPlayerEntity p,CE.Impact hit){
  ServerPlayNetworking.send(p,hit);
  for(var watcher:PlayerLookup.around(p.getServerWorld(),new Vec3d(hit.x(),hit.y(),hit.z()),40))
   if(watcher!=p)ServerPlayNetworking.send(watcher,hit);
 }
 static void announce(ServerPlayerEntity p){
  p.sendMessage(Text.literal(BlackFlash.series(CE.state(p).streak)).styled(s->s.withColor(0xff3047).withBold(true)),true);
 }
 void message(int code){
  var msg=new CE.Msg(player.getId(),mob.getId(),code==START?CE.state(player).streak:0,code);
  if(!player.isRemoved())ServerPlayNetworking.send(player,msg);
  for(var other:PlayerLookup.tracking(mob))if(other!=player)ServerPlayNetworking.send(other,msg);
 }
 void sound(SoundEvent sound,float pitch){
  mob.getWorld().playSound(null,mob.getBlockPos(),sound,SoundCategory.PLAYERS,1.15f,pitch);
 }
 static Vec3d step(Vec3d dir,int i){
  return dir.multiply(1.78*Math.pow(.96,i)).add(0,.66-.078*i,0);
 }
 void tick(){
  if(mob.isRemoved()||!mob.isAlive()||!player.isAlive()||player.isRemoved()||mob.getWorld()!=player.getWorld()||player.squaredDistanceTo(anchor)>9||player.isSpectator()){end();return;}
  age++;
  mob.setVelocity(Vec3d.ZERO);
  if(age<LAUNCH){
   if(mob.squaredDistanceTo(start)>.0001)mob.setPosition(start);
   if(age==WIND)sound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,.53f);
   if(age==CONTACT)sound(SoundEvents.ENTITY_WARDEN_SONIC_BOOM,.66f);
   if(age>CONTACT&&(age-CONTACT)%15==0)sound(SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE,.6f+(age-CONTACT)*.012f);
   return;
  }
  if(age==LAUNCH){message(THROW);sound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(),.72f);}
  if(age>=END){end();return;}
  if(!stopped){
   Vec3d before=mob.getPos(),delta=step(axis,age-LAUNCH);
   if(!mob.getWorld().isChunkLoaded(net.minecraft.util.math.BlockPos.ofFloored(before.add(delta)))){stopped=true;return;}
   mob.move(MovementType.SELF,delta);
   if(mob.getPos().subtract(before).dotProduct(axis)<.1)stopped=true;
  }
 }
 void end(){
  if(targets.remove(mob)!=this)return;
  players.remove(player);message(STOP);
  if(mob.isAlive()&&!mob.isRemoved()){
   mob.setAttacking(player);mob.setHealth(0);
   mob.onDeath(source);
  }
 }
 static void tickAll(){
  for(var m:marks.values()){
   var p=m.player;
   if(p.isRemoved())continue;
   impact(p,m.impact);announce(p);
   p.getWorld().playSound(null,p.getBlockPos(),SoundEvents.ENTITY_WARDEN_SONIC_BOOM,SoundCategory.PLAYERS,1.2f,.72f);
  }
  marks.clear();
  for(var f:List.copyOf(targets.values()))f.tick();
 }
 static void stop(){for(var f:List.copyOf(targets.values()))f.end();marks.clear();}
}
