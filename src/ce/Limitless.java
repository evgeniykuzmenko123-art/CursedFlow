package ce;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.util.*;
import net.minecraft.network.*;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.sound.*;
import net.minecraft.world.RaycastContext;
import net.fabricmc.fabric.api.networking.v1.*;
final class Limitless {
 static int cost(int id){return id==3?35:id==4?55:95;}
 static int cooldown(int id){return id==3?60:id==4?80:180;}
 static int radius(int id,int r){return id==3?4+r:id==4?3+r:22+4*r;}
 static int damage(int id,int r){return id==3?4+2*r:id==4?8+3*r:20+6*r;}
 static int windup(int id){return Charge.base(id);}
 record Pulse(Vec3d pos,Vec3d aim,int id,int stage,int age,int rank,int owner) implements CustomPayload{
  static final Id<Pulse> ID=new Id<>(Identifier.of("ce","limitless"));
  static final PacketCodec<RegistryByteBuf,Pulse> CODEC=PacketCodec.of((m,b)->{
   b.writeDouble(m.pos.x).writeDouble(m.pos.y).writeDouble(m.pos.z);
   b.writeFloat((float)m.aim.x).writeFloat((float)m.aim.y).writeFloat((float)m.aim.z);
   b.writeByte(m.id).writeByte(m.stage).writeByte(m.age).writeVarInt(m.rank).writeVarInt(m.owner);
  },b->new Pulse(new Vec3d(b.readDouble(),b.readDouble(),b.readDouble()),new Vec3d(b.readFloat(),b.readFloat(),b.readFloat()),b.readByte(),b.readByte(),b.readUnsignedByte(),b.readVarInt(),b.readVarInt()));
  public Id<Pulse> getId(){return ID;}
 }
 static boolean valid(ServerPlayerEntity p,LivingEntity target){
  return allowed(p,target)&&p.canSee(target);
 }
 static boolean allowed(ServerPlayerEntity p,LivingEntity target){
  if(target==p||!target.isAlive()||target.isSpectator()||p.isTeammate(target))return false;
  if(target instanceof TameableEntity pet&&pet.isOwner(p))return false;
  if(target instanceof PlayerEntity other)return !other.isCreative()&&p.getServer().isPvpEnabled()&&p.shouldDamagePlayer(other);
  return true;
 }
 final int id,rank,owner;
 final ServerWorld world;
 final Set<Integer> struck=new HashSet<>();
 int age,flight;
 boolean released;
 double power(){return Charge.bonus(id,rank,age);}
 float hitDamage(){return (float)(damage(id,rank)*(1+power()));}
 double reach(){return radius(id,rank)*(1+.35*power());}

 Vec3d center,aim,origin;
 Terrain.Wave wave;
 double terrainRadius(){return Terrain.radius(id,rank,power());}
 Limitless(ServerPlayerEntity p,int id,int r){this.id=id;owner=p.getId();rank=r;world=p.getServerWorld();}
 static void cast(ServerPlayerEntity p,CE.State s,int id){
  s.spell=new Limitless(p,id,s.skills.rank(id+1));
  p.getServerWorld().playSound(null,p.getBlockPos(),SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.PLAYERS,1.3f,id==4?1.6f:.7f);
 }
 void fx(int stage,Vec3d where){
  var packet=new Pulse(where,aim,id,stage,stage==0?age:flight,rank|((int)Math.round(power()*60)<<3),owner);
  for(var o:PlayerLookup.around(world,where,64))ServerPlayNetworking.send(o,packet);
 }
 Vec3d stop(ServerPlayerEntity p,Vec3d start,Vec3d end){
  return world.raycast(new RaycastContext(start,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p)).getPos();
 }
 Vec3d target(ServerPlayerEntity p,Vec3d start,Vec3d end,double size){
  Vec3d result=end;
  for(var t:world.getEntitiesByClass(LivingEntity.class,new Box(start,end).expand(size+1),e->valid(p,e))){
   var hit=Terrain.contact(t.getBoundingBox(),start,end,size);
   if(hit!=null&&hit.squaredDistanceTo(start)<result.squaredDistanceTo(start))result=hit;
  }
  return result;
 }
 boolean tick(ServerPlayerEntity p,CE.State state){
  if(!p.isAlive()||p.isSpectator()||p.getServerWorld()!=world||!state.skills.unlocked(id))return false;
  if(!state.mode)released=true;
  if(flight==0&&Charge.advance(state,id,rank,age,released)){
   if(age>=windup(id)){
    state.delay=Math.max(state.delay,10);
    if((age-windup(id))%2==0)state.timers[id-3]=Math.min(cooldown(id),state.timers[id-3]+1);
    if((age-windup(id)+1)%12==0)world.playSound(null,p.getBlockPos(),SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.PLAYERS,.7f,(float)(.85+power()));
   }
   aim=p.getRotationVec(1);var eye=p.getEyePos();
   center=stop(p,eye,eye.add(aim.multiply(state.shrine?1.75:Math.max(1.7,Charge.orb(id,power())*2.2)))).add(0,-.22,0);
   if(state.shrine)Shrine.fx(p,id,0,center,aim,power());else fx(0,center);age++;return true;
  }
  if(flight==0&&(!state.shrine||id==5))state.motion.play(p,(state.shrine?30:20)+id,16);
  if(state.shrine)return Shrine.tick(this,p);
  if(flight==0){
   released=true;
   aim=p.getRotationVec(1);origin=center=p.getEyePos();
   if(id==3){
    var end=stop(p,center,center.add(aim.multiply(14)));
    var hit=target(p,center,end,.12);
    boolean surface=hit==end&&center.distanceTo(end)<14;
    center=hit.subtract(aim.multiply(.12));
    wave=new Terrain.Wave(center,terrainRadius());
    if(surface)wave.includeImpact(BlockPos.ofFloored(end.add(aim.multiply(.0001))));
   }
   world.playSound(null,p.getBlockPos(),SoundEvents.ENTITY_WARDEN_SONIC_BOOM,SoundCategory.PLAYERS,.65f,id==5?.62f:id==4?1.45f:1.05f);
  }
  flight++;
  if(id==3){
   boolean last=flight>=30;
   if(flight<=19)Terrain.blue(p,center,wave,flight);
   fx(last?2:1,center);
   double range=reach();
   boolean maximum=power()>=1;
   var bounds=new Box(center,center).expand(range);
   if(maximum&&!last){
    for(var e:world.getOtherEntities(p,bounds,e->e instanceof ItemEntity||e instanceof ExperienceOrbEntity||
      e instanceof net.minecraft.entity.projectile.ProjectileEntity||e instanceof FallingBlockEntity||
      (e instanceof net.minecraft.entity.vehicle.VehicleEntity&&!e.hasPassengers()))){
     var offset=center.subtract(e.getBoundingBox().getCenter());
     if(offset.lengthSquared()>range*range)continue;
     e.setVelocity(e.getVelocity().multiply(.12).add(offset.normalize().multiply(Math.min(1.8,offset.length()*.55))));
     e.velocityModified=true;
    }
   }
   for(var t:world.getEntitiesByClass(LivingEntity.class,bounds,e->maximum?allowed(p,e):valid(p,e))){
    var diff=center.subtract(t.getBoundingBox().getCenter());double dist=diff.length();
    if(t.getBoundingBox().squaredMagnitude(center)>range*range)continue;
    if(last){t.damage(p.getDamageSources().indirectMagic(p,p),hitDamage());continue;}
    var pull=diff.normalize().multiply(Math.min(dist*.45,(.24+.045*rank)*(1+.5*power()+1.5*Math.pow(power(),4))));
    t.setVelocity(t.getVelocity().multiply(.44).add(pull));t.velocityModified=true;
   }
   return !last;
  }
  var from=center;
  double speed=id==4?1.3:1.15;
  double range=id==4?24:reach();
  double step=Math.min(speed,range-(flight-1)*speed);
  var dest=from.add(aim.multiply(step));
  var end=id==5?Terrain.purple(p,from,dest,terrainRadius(),origin,aim):stop(p,from,dest);
  center=id==4?target(p,from,end,Charge.orb(id,power())):end;
  boolean last=flight*speed>=range||from.distanceTo(center)<step-.0001;
  if(id==5&&from.squaredDistanceTo(end)>1e-10){
   double size=terrainRadius();
   for(var t:world.getEntitiesByClass(LivingEntity.class,new Box(from,end).expand(size),e->valid(p,e))){
    if(Terrain.contact(t.getBoundingBox(),from,end,size)!=null&&struck.add(t.getId())){
     t.damage(p.getDamageSources().indirectMagic(p,p),hitDamage());
     fx(3,t.getBoundingBox().getCenter());
    }
   }
  }
  fx(last?2:1,center);
  if(!last)return true;
  if(id==4){
   Terrain.red(p,center,terrainRadius());
   double rangeRed=reach();
   for(var t:world.getEntitiesByClass(LivingEntity.class,new Box(center,center).expand(rangeRed),e->valid(p,e))){
    var delta=t.getBoundingBox().getCenter().subtract(center);
    if(t.getBoundingBox().squaredMagnitude(center)>rangeRed*rangeRed||!t.damage(p.getDamageSources().indirectMagic(p,p),hitDamage()))continue;
    t.takeKnockback((1.25+.25*rank)*(1+.5*power()),-delta.x,-delta.z);t.velocityModified=true;
   }
  }
  world.playSound(null,BlockPos.ofFloored(center),SoundEvents.ENTITY_GENERIC_EXPLODE.value(),SoundCategory.PLAYERS,.8f,id==4?1.45f:.76f);
  return false;
 }
}
