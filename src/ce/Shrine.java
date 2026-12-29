package ce;
import net.minecraft.entity.mob.MobEntity;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.math.*;
import net.fabricmc.fabric.api.networking.v1.*;

final class Shrine {
 static final String[] names={"Dismantle","Cleave","Furnace","Spiderweb","World Cutting Slash"};
 static final String[] hints={"Зажми • серия порезов","Ударь моба рукой","Стрела и столб огня","Замедляет на 3 с","Ритуал 3,5 с • пробитие"};
 static int cost(int id){return id==6?45:id==7?90:Limitless.cost(id);}
 static int cd(int id){return id==6?100:id==7?200:Limitless.cooldown(id);}
 static int damage(int id,int r){return switch(id){case 3->5+r;case 4->10+3*r;case 5->14+4*r;case 6->3+r;default->18+5*r;};}
 static int range(int id,int r){return switch(id){case 3->10+2*r;case 4->3;case 5->20+3*r;case 6->4+r;default->18+4*r;};}
 static int branch(int id){return id<=5?id+1:id+2;}
 static int slot(int b){return b>=4&&b<=6?b-1:b==8||b==9?b-2:0;}
 static void fx(ServerPlayerEntity p,int id,int stage,Vec3d from,Vec3d delta,double power){
  var packet=new Limitless.Pulse(from,delta,id+10,stage,0,(int)Math.round(power*100),p.getId());
  for(var v:PlayerLookup.around(p.getServerWorld(),from,72))ServerPlayNetworking.send(v,packet);
 }
 static void hit(ServerPlayerEntity p,LivingEntity e,float amount){
  if(e.damage(p.getDamageSources().indirectMagic(p,p),amount)){
   fx(p,8,2,e.getBoundingBox().getCenter(),p.getRotationVec(1),0); Injury.cut(p,e);
  }
 }
 static List<LivingEntity> targets(ServerPlayerEntity p,Vec3d at,double r){
  return p.getServerWorld().getEntitiesByClass(LivingEntity.class,new Box(at,at).expand(r),v->Limitless.allowed(p,v)&&!Finish.held(v)&&v.getBoundingBox().squaredMagnitude(at)<=r*r);
 }
 static final String[] words={"Scale of The Dragon","Recoil","Twin Meteors","World Cutting Slash"};
 static final class Chant{
  final ServerWorld world;
  final Vec3d at;
  int age;
  Chant(ServerPlayerEntity p){world=p.getServerWorld();at=p.getPos();}
  boolean tick(ServerPlayerEntity p,CE.State s){
   if(!p.isAlive()||p.isSpectator()||p.getWorld()!=world||p.hasVehicle()||p.squaredDistanceTo(at)>16||!s.skills.unlocked(7)||Flow.stunned.containsKey(p))return false;
   Flow.stop(p,at);
   if(age==70){s.motion.play(p,37,19);cast(p,7,s.skills.rank(9),0);return false;}
   if(age%20==0){
    var text=Text.literal("<"+p.getGameProfile().getName()+"> ").append(Text.literal(words[age/20]).styled(style->style.withColor(age==60?0xff374e:0xffd6ba)));
    p.getServer().getPlayerManager().broadcast(text,false);
    world.playSound(null,p.getBlockPos(),SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE,SoundCategory.PLAYERS,.8f,.65f+age*.015f);
   }
   if(age%3==0)fx(p,7,0,at.add(0,1,0),p.getRotationVec(1),age/70.);
   age++;return true;
  }
 }
 static void instant(ServerPlayerEntity p,CE.State s,int id){
  int i=id-6,r=s.skills.rank(branch(id)),price=s.fee(cost(id));
  if(r==0||s.spell!=null||s.extraCD[i]>0)return;
  if(s.energy<price){p.sendMessage(Text.literal("Нужно "+price+" CE"),true);return;}
  if(id==7&&(p.hasVehicle()||p.isFallFlying())){p.sendMessage(Text.literal("Остановись на земле"),true);return;}
  s.energy-=price;s.delay=35;s.extraCD[i]=cd(id);
  if(id==7)s.chant=new Chant(p);else {s.motion.play(p,16,21);cast(p,id,r,0);}
 }
 static void cast(ServerPlayerEntity p,int id,int r,double q){
  Vec3d from=p.getEyePos(),aim=p.getRotationVec(1);
  double reach=range(id,r);
  float dmg=(float)(damage(id,r)*(1+q));
  var w=p.getServerWorld();
  w.playSound(null,p.getBlockPos(),id==7?SoundEvents.ENTITY_WARDEN_SONIC_BOOM:SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,SoundCategory.PLAYERS,1.15f,(float)(1.25-q*.6));
  if(id==6){
   Vec3d floor=p.getPos().add(0,.08,0);
   fx(p,id,1,floor,new Vec3d(reach,0,0),0);
   for(var e:targets(p,floor,reach))if(p.canSee(e)&&Math.abs(e.getY()-p.getY())<2.5){
    hit(p,e,dmg);e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,60,2,false,true,true));
   }
  }else{
   var end=from.add(aim.multiply(reach));
   fx(p,id,1,from.add(0,-.25,0),end.subtract(from),q);
   for(var v:targets(p,from,reach)){
    var box=v.getBoundingBox();
    double along=box.getCenter().subtract(from).dotProduct(aim);
    if(along<=0)continue;
    double width=.82;
    if(Terrain.contact(box,from,end,width)!=null&&(id==7||p.canSee(v)))hit(p,v,dmg);
   }
  }
 }
 static int count(double power){return 1+(int)Math.floor(power*5+.0001);}
 static final class Blade{
  final Limitless spell;
  final Vec3d dir;
  final Set<Integer> struck=new HashSet<>();
  final int index;
  Vec3d pos;
  double left;
  int delay;
  Blade(Limitless a,int i){
   spell=a;index=i;delay=i*11;dir=a.aim;pos=a.center;left=range(3,a.rank);
  }
  boolean tick(ServerPlayerEntity p){
   if(p.getWorld()!=spell.world||!p.isAlive()||p.isSpectator())return false;
   if(delay-->0)return true;
   if(delay==-1){
    CE.states.get(p).motion.play(p,33+index%2*5,11);
    pos=p.getEyePos();
    spell.world.playSound(null,p.getBlockPos(),SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,SoundCategory.PLAYERS,.9f,1.1f+index*.11f);
   }
   double distance=Math.min(left,.92);
   var next=pos.add(dir.multiply(distance));var end=spell.stop(p,pos,next);
   boolean blocked=end.squaredDistanceTo(next)>1e-7;
   double size=.76+.07*spell.power();
   fx(p,3,1+index%3,end,dir,spell.power());
   for(var v:targets(p,pos,2.3)){
    if(struck.contains(v.getId()))continue;
    var contact=Terrain.contact(v.getBoundingBox(),pos,end,size);
    if(contact==null)continue;
    var mid=v.getBoundingBox().getCenter();
    if(spell.stop(p,pos,mid).squaredDistanceTo(mid)>.01)continue;
    struck.add(v.getId());hit(p,v,damage(3,spell.rank));
   }
   pos=end;left-=distance;return !blocked&&left>0;
  }
 }
 static final class Pillar{
  final Limitless a;final Vec3d foot;final double radius,height;
  int age;
  Pillar(Limitless arrow,Vec3d impact,ServerPlayerEntity p){
   a=arrow;double q=a.power();radius=1.8+2.7*q;height=5+9*q;
   foot=a.stop(p,impact,impact.add(0,-2,0)).add(0,.04,0);
  }
  boolean tick(ServerPlayerEntity p){
   if(p.getWorld()!=a.world||!p.isAlive()||p.isSpectator())return false;
   if(age%3==0)fx(p,5,3,foot,new Vec3d(radius,height,age),a.power());
   if(age%10==0){
    var box=new Box(foot,foot.add(0,height,0)).expand(radius,0,radius);
    for(var v:a.world.getEntitiesByClass(LivingEntity.class,box,e->Limitless.allowed(p,e)&&!Finish.held(e))){
     var center=v.getBoundingBox().getCenter();
     var start=new Vec3d(foot.x,Math.clamp(center.y,foot.y,foot.y+height),foot.z);
     if(v.getBoundingBox().squaredMagnitude(start)>radius*radius||a.stop(p,foot,center).squaredDistanceTo(center)>.01)continue;
     v.damage(p.getDamageSources().indirectMagic(p,p),(float)((2+a.rank)*(1+a.power())));v.setOnFireFor(3);
    }
   }
   return ++age<60;
  }
 }
 static final Map<MobEntity,Integer> grip=new WeakHashMap<>();
 static boolean holding(MobEntity e){return grip.getOrDefault(e,0)>e.getServer().getTicks();}
 static void arm(ServerPlayerEntity p,CE.State s){
  if(s.armed){s.armed=false;p.sendMessage(Text.literal("Cleave отключён"),true);return;}
  if(s.energy<s.fee(cost(4))){p.sendMessage(Text.literal("Нужно "+s.fee(cost(4))+" CE"),true);return;}
  if(!s.prepare(4))return;
  s.timers[1]=0;s.armed=true;
  p.sendMessage(Text.literal("Cleave • Ударь моба"),true);
 }
 static float cleave(ServerPlayerEntity p,CE.State s,LivingEntity t,float n){
  if(!s.armed||!s.mode||!(t instanceof MobEntity mob)||!Limitless.allowed(p,mob)||!s.skills.unlocked(4))return n;
  s.armed=false;s.timers[1]=cd(4);s.victim=mob;
  s.motion.play(p,34,15);
  p.sendMessage(Text.empty(),true);
  grip.put(mob,p.getServer().getTicks()+7);mob.setVelocity(Vec3d.ZERO);
  fx(p,4,1,mob.getBoundingBox().getCenter(),p.getRotationVec(1),s.skills.rank(5)/5.);
  p.getServerWorld().playSound(null,mob.getBlockPos(),SoundEvents.BLOCK_GLASS_BREAK,SoundCategory.PLAYERS,1,.62f);
  return n+damage(4,s.skills.rank(5));
 }
 static void ongoing(ServerPlayerEntity p,CE.State s){
  if(!s.mode||!p.isAlive()||p.isSpectator()||!s.skills.unlocked(4))s.armed=false;
  if(s.victim!=null){
   if(s.victim.getWorld()==p.getWorld()&&!s.victim.isRemoved())Injury.cut(p,s.victim);
   s.victim=null;
  }
  s.blades.removeIf(b->!b.tick(p));s.pillars.removeIf(a->!a.tick(p));
 }
 static boolean tick(Limitless a,ServerPlayerEntity p){
  double q=a.power();int id=a.id;
  var s=CE.states.get(p);
  if(a.flight==0){
   a.aim=p.getRotationVec(1);a.center=p.getEyePos();a.origin=a.center;
   if(id==3){
    for(int i=0;i<count(q);i++)s.blades.add(new Blade(a,i));
    return false;
   }
   a.world.playSound(null,p.getBlockPos(),SoundEvents.ENTITY_BLAZE_SHOOT,SoundCategory.PLAYERS,1.3f,.65f);
  }
  Vec3d old=a.center,end=old.add(a.aim.multiply(1.12));
  Vec3d next=a.stop(p,old,end);
  boolean impact=next.squaredDistanceTo(end)>1e-6||++a.flight*1.12>=range(5,a.rank);
  for(var e:targets(p,old,3)){
   var contact=Terrain.contact(e.getBoundingBox(),old,next,.25+.65*q);
   if(contact!=null){next=contact;impact=true;}
  }
  a.center=next;fx(p,5,1,next,a.aim,q);
  if(!impact)return true;
  double area=2.5+4*q;
  fx(p,5,2,next,new Vec3d(area,0,0),q);
  a.world.playSound(null,BlockPos.ofFloored(next),SoundEvents.ENTITY_GENERIC_EXPLODE.value(),SoundCategory.PLAYERS,1,.86f);
  for(var v:targets(p,next,area))if(a.stop(p,next,v.getBoundingBox().getCenter()).squaredDistanceTo(v.getBoundingBox().getCenter())<.01){
   v.damage(p.getDamageSources().indirectMagic(p,p),(float)(damage(5,a.rank)*(1+q)));v.setOnFireFor(4);
  }
  s.pillars.add(new Pillar(a,next,p));return false;
 }
 static void domain(ServerPlayerEntity p,Domain d){
  if(d.age<(d.open?Domain.INTRO:20)||d.age%10!=0)return;
  for(var v:targets(p,d.center,16))if(Flow.enemy(p,v))hit(p,v,3f+.4f*(CE.states.get(p).skills.mastery()-20));
 }
}
