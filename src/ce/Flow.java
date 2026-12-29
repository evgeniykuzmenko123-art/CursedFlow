package ce;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.sound.*;
import net.fabricmc.fabric.api.networking.v1.*;

public final class Flow {
 static final int POSE=40,END=POSE+4,TIME=150;
 static final Map<LivingEntity,Lock> stunned=new IdentityHashMap<>();
 static final class Lock {
  int left; final Vec3d at;final ServerWorld world;
  Lock(LivingEntity e){at=e.getPos();world=(ServerWorld)e.getWorld();}
 }
 static boolean locked(Entity p){
  if(stunned.containsKey(p))return true;
  if(p instanceof ServerPlayerEntity player){
   var s=CE.states.get(player);return s!=null&&(s.domain.fast||s.domain.filming()||s.chant!=null);
  }
  return false;
 }
 public static boolean blocked(ServerPlayerEntity p){return locked(p)||Finish.busy(p);}
 static void stop(ServerPlayerEntity p,Vec3d at){
  p.setVelocity(Vec3d.ZERO);p.fallDistance=0;p.setSprinting(false);p.stopUsingItem();
  if(p.squaredDistanceTo(at)>.001)p.requestTeleport(at.x,at.y,at.z);
 }
 static void start(){
  var it=stunned.entrySet().iterator();
  while(it.hasNext()){
   var entry=it.next();var e=entry.getKey();var lock=entry.getValue();
   if(--lock.left<=0||!e.isAlive()||e.isRemoved()||e.getWorld()!=lock.world||e.isSpectator()){
    it.remove();if(e instanceof ServerPlayerEntity p&&!p.isRemoved())status(p,0,0);continue;
   }
   if(e instanceof ServerPlayerEntity p)stop(p,lock.at);
  }
 }
 static boolean enemy(ServerPlayerEntity p,LivingEntity e){
  if(e==p||!e.isAlive()||e.isSpectator()||p.isTeammate(e)||Finish.held(e))return false;
  if(e instanceof MobEntity m)return Finish.hostile(m,p);
  if(!(e instanceof ServerPlayerEntity v)||v.isCreative()||!p.getServer().isPvpEnabled()||!p.shouldDamagePlayer(v)||Domain.immune(v))return false;
  var state=CE.states.get(v);return state==null||!state.shield;
 }
 static void catchTargets(ServerPlayerEntity p,Domain d){
  var c=d.center;
  for(var e:d.world.getEntitiesByClass(LivingEntity.class,new Box(c,c).expand(16),v->enemy(p,v))){
   if(e.getBoundingBox().squaredMagnitude(c)>256)continue;
   var lock=stunned.computeIfAbsent(e,Lock::new);
   lock.left=Math.max(lock.left,TIME+END-d.age);
   e.setVelocity(Vec3d.ZERO);
   if(e instanceof ServerPlayerEntity v){stop(v,lock.at);status(v,lock.left,0);}
  }
 }
 static void status(ServerPlayerEntity p,int stun,int rush){
  ServerPlayNetworking.send(p,new CE.Msg(p.getId(),stun,rush,-8));
 }
 int remaining;
 Vec3d prev;
 ServerWorld world;
 final Set<LivingEntity> hit=Collections.newSetFromMap(new IdentityHashMap<>());
 static DamageSource cutting;
 void begin(ServerPlayerEntity p){
  remaining=TIME;prev=p.getPos();world=p.getServerWorld();hit.clear();
  p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED,TIME,2,false,false,true));
  status(p,0,TIME);
  world.playSound(null,p.getBlockPos(),SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE,SoundCategory.PLAYERS,1f,1.5f);
 }
 void step(ServerPlayerEntity p){
  if(remaining<=0)return;
  if(!p.isAlive()||p.isSpectator()||world!=p.getWorld()){remaining=0;hit.clear();status(p,0,0);return;}
  Vec3d now=p.getPos(),move=now.subtract(prev);prev=now;
  var mid=now.add(0,p.getHeight()*.5,0);
  hit.removeIf(e->!e.isAlive()||e.getBoundingBox().squaredMagnitude(mid)>6.25);
  if(!blocked(p)&&p.isSprinting()&&move.horizontalLengthSquared()>.0025&&move.lengthSquared()<9){
   for(var e:world.getEntitiesByClass(LivingEntity.class,p.getBoundingBox().expand(2),v->enemy(p,v))){
    var box=e.getBoundingBox();
    if(box.squaredMagnitude(mid)>4||hit.contains(e)||!p.canSee(e))continue;
    hit.add(e);
    var point=box.getCenter();
    var src=p.getDamageSources().playerAttack(p);
    cutting=src;
    boolean ok;
    try{ok=e.damage(src,e instanceof ServerPlayerEntity?10f:20f);}finally{cutting=null;}
    if(!ok)continue;
    var msg=new Limitless.Pulse(point,move.normalize(),11,0,0,remaining,p.getId());
    for(var client:PlayerLookup.around(world,point,48))ServerPlayNetworking.send(client,msg);
    world.playSound(null,e.getBlockPos(),SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,SoundCategory.PLAYERS,.85f,1.65f);
   }
  }
  if(--remaining==0){hit.clear();world=null;status(p,0,0);}
 }
}
