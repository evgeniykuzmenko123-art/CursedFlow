package ce;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.passive.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.attribute.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import java.util.*;
final class Injury {
 static final String TAG="ce.missing.";
 static final Identifier ID=Identifier.of("ce","leg_injury");
 static int mask(Entity e){
  int m=0;for(int i=0;i<4;i++)if(e.getCommandTags().contains(TAG+i))m|=1<<i;return m;
 }
 static void send(Entity e,ServerPlayerEntity p){
  if(e instanceof MobEntity)ServerPlayNetworking.send(p,new CE.Msg(e.getId(),mask(e),0,-10));
 }
 static void update(MobEntity e,int cut){
  int m=mask(e);var speed=e.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
  if(speed!=null){
   speed.removeModifier(ID);
   int legs=Integer.bitCount(m&(biped(e)?12:15));
   if(legs>0)speed.addPersistentModifier(new EntityAttributeModifier(ID,-.25*legs,EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
  }
  for(var p:PlayerLookup.tracking(e))ServerPlayNetworking.send(p,new CE.Msg(e.getId(),m,cut,-10));
 }
 static boolean biped(Entity e){
  return e instanceof ZombieEntity||e instanceof AbstractSkeletonEntity||e instanceof AbstractPiglinEntity||e instanceof EndermanEntity||e instanceof GiantEntity;
 }
 static boolean supported(Entity e){
  return biped(e)||e instanceof CreeperEntity||e instanceof CowEntity||e instanceof SheepEntity||e instanceof PigEntity||e instanceof SpiderEntity;
 }
 static void cut(ServerPlayerEntity p,LivingEntity v){
  if(!(v instanceof MobEntity e)||!supported(e)||!e.isAlive()||e.getHealth()>.30f*e.getMaxHealth())return;
  int m=mask(e);if(Integer.bitCount(m)>=2)return;
  int i=e.getRandom().nextInt(4);
  while((m&(1<<i))!=0)i=(i+1)%4;
  if(!e.addCommandTag(TAG+i))return;
  update(e,i+1);
  double yaw=Math.toRadians(e.bodyYaw),side=(i%2==0?-1:1)*e.getWidth()*.43;
  double front=biped(e)?0:(i<2?.32:-.32)*e.getWidth();
  var at=e.getPos().add(side*Math.cos(yaw)-front*Math.sin(yaw),e.getHeight()*(biped(e)&&i<2?.72:.39),side*Math.sin(yaw)+front*Math.cos(yaw));
  Shrine.fx(p,8,3,at,p.getRotationVec(1),0);
  var w=p.getServerWorld();
  w.spawnParticles(net.minecraft.particle.ParticleTypes.CRIT,at.x,at.y,at.z,22,.1,.1,.1,.32);
  w.spawnParticles(net.minecraft.particle.ParticleTypes.CRIMSON_SPORE,at.x,at.y,at.z,32,.26,.26,.26,.08);
  w.playSound(null,e.getBlockPos(),SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,SoundCategory.PLAYERS,1,.72f);
 }
 UUID patient;int ticks;
 void care(ServerPlayerEntity p,CE.State s){
  if(!s.reverse.on||!p.isSneaking()||s.skills.rank(10)==0){patient=null;ticks=0;return;}
  var eye=p.getEyePos();var end=eye.add(p.getRotationVec(1).multiply(5));
  MobEntity target=null;double near=25;
  for(var e:p.getServerWorld().getEntitiesByClass(MobEntity.class,new Box(eye,end).expand(1),LivingEntity::isAlive)){
   var hit=e.getBoundingBox().expand(.12).raycast(eye,end);
   if(hit.isEmpty()||!p.canSee(e))continue;
   double d=hit.get().squaredDistanceTo(eye);if(d<near){near=d;target=e;}
  }
  if(target==null||mask(target)==0){patient=null;ticks=0;return;}
  if(!target.getUuid().equals(patient)){patient=target.getUuid();ticks=0;}
  int cost=s.fee(30);
  if(s.energy<cost){ticks=0;if(p.age%20==0)p.sendMessage(Text.literal("RCT • Нужно "+cost+" CE"),true);return;}
  if(++ticks%5==0)Shrine.fx(p,8,4,target.getBoundingBox().getCenter(),Vec3d.ZERO,0);
  if(ticks<40)return;
  ticks=0;s.energy-=cost;s.delay=25;s.reverse.healing=9;
  target.removeCommandTag(TAG+Integer.numberOfTrailingZeros(mask(target)));
  update(target,0);target.heal(4);
  p.getServerWorld().playSound(null,target.getBlockPos(),SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.PLAYERS,1,1.35f);
  p.sendMessage(Text.literal("RCT • Конечность восстановлена"),true);
 }
}
