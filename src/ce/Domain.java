package ce;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.effect.*;
import net.minecraft.util.math.*;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.networking.v1.*;
import java.util.*;
import java.nio.file.*;

public final class Domain{
 static final int LIMIT=20,LIFE=240,COOLDOWN=1800,ZONE=1200,ON=1<<29,DISCOUNT=1<<30;
 public static boolean immune(Object e){
  if(!(e instanceof ServerPlayerEntity p))return false;
  if(Finish.busy(p))return true;
  var s=CE.states.get(p);return s!=null&&s.domain.center!=null&&s.domain.world==p.getWorld()&&s.domain.age<(s.domain.open?INTRO:s.domain.fast?Flow.END:36);
 }
 static int price(int cost,boolean zone){return zone?(cost*7+9)/10:cost;}
 static double radius(double age){double q=Math.clamp(age/20.,0,1);return 16*(1-Math.pow(1-q,3));}
 static final Set<MobEntity> frozen=Collections.newSetFromMap(new IdentityHashMap<>());
 public static boolean hold(Entity e){
  if(!(e instanceof MobEntity m)||(!Shrine.holding(m)&&!frozen.contains(m)&&!Flow.stunned.containsKey(m))||!m.isAlive())return false;
  if(m.timeUntilRegen>0)m.timeUntilRegen--;
  if(m.hurtTime>0)m.hurtTime--;
  m.setVelocity(Vec3d.ZERO);
  return true;
 }
 static void before(ServerWorld w){
  frozen.removeIf(m->m.getWorld()==w||m.isRemoved());
  for(var p:w.getPlayers()){
   var s=CE.states.get(p);if(s==null)continue;
   var d=s.domain;
   if(!d.valid(p,s))continue;
   if(d.solid())d.placeMobs();
   if(d.filming()){Flow.stop(p,d.center.add(0,-1,0));continue;}
   if(d.shrine){Shrine.domain(p,d);continue;}
   if(d.fast){
    Flow.stop(p,d.center.add(0,-1,0));
    if(d.age>=Flow.POSE)Flow.catchTargets(p,d);
    continue;
   }
   double r=radius(d.age+1);
   for(var m:w.getEntitiesByClass(MobEntity.class,new Box(d.center,d.center).expand(r),e->e.isAlive()&&!Finish.held(e)&&Finish.hostile(e,p))){
    if(m.getBoundingBox().squaredMagnitude(d.center)<=r*r){frozen.add(m);m.setVelocity(Vec3d.ZERO);}
   }
   if(d.age%5==0&&p.getServer().isPvpEnabled())for(var other:w.getPlayers()){
    if(other==p||other.isSpectator()||other.isCreative()||!p.shouldDamagePlayer(other)||p.isTeammate(other)||other.squaredDistanceTo(d.center)>r*r)continue;
    var victim=CE.states.get(other);if(victim!=null&&victim.shield)continue;
    other.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,8,9,false,false,true));
    other.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS,8,4,false,false,true));
   }
  }
 }
 final Set<MobEntity> placed=Collections.newSetFromMap(new IdentityHashMap<>());
 void openFloor(){
  Hollow.set(this,world,center);
  placeMobs();
 }
 void placeMobs(){
  double floorY=center.y-1;
  for(var mob:world.getEntitiesByClass(MobEntity.class,new Box(center,center).expand(16),
      e->e.isAlive()&&!e.hasVehicle()&&!Finish.held(e)&&e.getBoundingBox().squaredMagnitude(center)<=256)){
   if(placed.contains(mob)&&mob.getY()>=floorY-1e-5)continue;
   Vec3d at=new Vec3d(mob.getX(),floorY,mob.getZ());
   // Keep the original column unless the hitbox would intersect the curved wall.
   double distance=at.subtract(center).horizontalLength();
   for(int i=0;i<=Math.ceil(distance*2);i++){
    double scale=distance==0?0:Math.max(0,1-i*.5/distance);
    Vec3d to=new Vec3d(center.x+(at.x-center.x)*scale,floorY,center.z+(at.z-center.z)*scale);
    Box box=mob.getBoundingBox().offset(to.subtract(mob.getPos())).contract(1e-5);
    if(world.getBlockCollisions(mob,box).iterator().hasNext())continue;
    if(mob.squaredDistanceTo(to)>1e-10)mob.requestTeleport(to.x,to.y,to.z);
    mob.setVelocity(Vec3d.ZERO);mob.fallDistance=0;mob.velocityModified=true;
    placed.add(mob);break;
   }
  }
 }
 final Flow rush=new Flow();
 static final int INTRO=90;
 boolean fast,shrine,open;
 boolean filming(){return open&&center!=null&&age<INTRO;}
 int end(){return LIFE+(open?INTRO:0);}
 boolean solid(){return !open&&center!=null&&age>=(fast?Flow.POSE:20);}
 ServerWorld world;
 Vec3d center,aim;
 int age,zone,last=-1;
 long ready;
 static Path path(ServerPlayerEntity p){return CE.path(p).resolveSibling(p.getUuid()+".domain");}
 void load(ServerPlayerEntity p){
  try{ready=Long.parseLong(Files.readString(path(p)).strip());}catch(NoSuchFileException ignored){}catch(Exception ex){ready=Reverse.clock(p)+COOLDOWN;}
 }
 boolean valid(ServerPlayerEntity p,CE.State s){
  return center!=null&&world==p.getWorld()&&p.isAlive()&&!p.isSpectator()&&s.skills.unlocked(9)&&p.squaredDistanceTo(center)<=256&&age<end();
 }
 void pulse(ServerPlayerEntity p,int phase){
  var msg=new Limitless.Pulse(center,aim,shrine?12:fast?10:9,phase,age,open?age+1:0,p.getId());
  for(var client:PlayerLookup.around(world,center,64))ServerPlayNetworking.send(client,msg);
 }
 boolean pay(CE.State s,long now){
  int cost=price(s.skills.max()/2,zone>0);
  if(!s.skills.unlocked(9)||s.spell!=null||center!=null||now<ready||s.energy<cost)return false;
  s.energy-=cost;s.delay=40;ready=now+COOLDOWN;age=0;return true;
 }
 void cast(ServerPlayerEntity p,CE.State s){
  long now=Reverse.clock(p);
  if(!pay(s,now)){
   String text=!s.skills.unlocked(9)?"Нужно 20 уровней "+(s.shrine?"Shrine":"Limitless"):ready>now?"Откат • "+((ready-now+19)/20)+" с":s.spell!=null?"Заверши текущую атаку":"Нужно "+price(s.skills.max()/2,zone>0)+" CE";
   p.sendMessage(Text.literal(text),true);return;
  }
  shrine=s.shrine;open=shrine&&zone>0;fast=!shrine&&zone>0;
  world=p.getServerWorld();center=p.getPos().add(0,1,0);aim=Vec3d.fromPolar(0,p.getYaw());
  try{Files.createDirectories(path(p).getParent());Files.writeString(path(p),""+ready);}catch(Exception e){System.err.println(e);}
  world.playSound(null,p.getBlockPos(),SoundEvents.BLOCK_END_PORTAL_SPAWN,SoundCategory.PLAYERS,.48f,.72f);
  pulse(p,4);
 }
 void close(ServerPlayerEntity p){
  if(center==null)return;
  pulse(p,5);
  boolean opened=solid();Vec3d old=center;center=null;open=fast=false;
  if(opened)Hollow.release(this,old);
  placed.clear();world=null;
 }
 void tick(ServerPlayerEntity p,CE.State s){
  rush.step(p);
  if(!p.isAlive()||p.isSpectator())zone=0;
  if(zone>0&&!Finish.busy(p))zone--;
  if(center!=null){
   if(!valid(p,s))close(p);
   else if(open){
    age++;
    if(age==55||age==INTRO)world.playSound(null,p.getBlockPos(),age==55?SoundEvents.ENTITY_WARDEN_ROAR:SoundEvents.BLOCK_BEACON_ACTIVATE,SoundCategory.PLAYERS,1,.65f);
    if(age==end())close(p);else if(age%5==0)pulse(p,4);
   }else if(fast){
    if(++age==Flow.POSE){
     openFloor();
     world.playSound(null,p.getBlockPos(),SoundEvents.BLOCK_BEACON_ACTIVATE,SoundCategory.PLAYERS,1f,1.9f);
     pulse(p,4);
    }else if(age==Flow.END){
     close(p);rush.begin(p);
    }else if(age%5==0)pulse(p,4);
   }else{
    if(age==20)world.playSound(null,p.getBlockPos(),SoundEvents.BLOCK_BEACON_ACTIVATE,SoundCategory.PLAYERS,.9f,.65f);
    if(age%5==0)pulse(p,4);
    if(++age==20)openFloor();
    if(age==LIFE)close(p);
   }
  }
  int cooldown=(int)Math.clamp((ready-Reverse.clock(p)+19)/20,0,90);
  int info=(zone+19)/20|cooldown<<8|(center==null||fast||filming()?0:((end()-age+19)/20)<<16);
  if(info!=last){last=info;ServerPlayNetworking.send(p,new CE.Msg(p.getId(),0,info,-7));}
 }
}
