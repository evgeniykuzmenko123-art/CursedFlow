package ce;

import java.nio.file.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.*;
import net.minecraft.entity.effect.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.*;
import net.minecraft.text.Text;

final class Reverse {
 static final int ON=1<<26,HEAL=1<<27,RISE=1<<28;
 static final int RECHARGE=2400;
 boolean on;
 int remaining,wait,healing,rising;
 long ready;
 static int interval(int rank){return 50-4*rank;}
 static int cost(int rank){return 13-rank;}
 static long clock(ServerPlayerEntity p){return p.getServer().getOverworld().getTime();}
 static Path path(ServerPlayerEntity p){return CE.path(p).resolveSibling(p.getUuid()+".revive");}
 void load(ServerPlayerEntity p){
  try{ready=Long.parseLong(Files.readString(path(p)).strip());}
  catch(NoSuchFileException ignored){}
  catch(Exception e){ready=clock(p)+RECHARGE;}
  update(clock(p));
 }
 void update(long now){remaining=(int)Math.clamp((ready-now+19)/20,0,120);}
 int flags(){return (on?ON:0)|(healing>0?HEAL:0)|(rising>0?RISE:0);}
 void toggle(ServerPlayerEntity p,CE.State s){
  on=!on;
  if(on)s.motion.play(p,8,26);
  p.sendMessage(Text.literal(on?"RCT включена"+(s.skills.rank(10)==10?" • Воскрешение "+s.skills.max()/2+" CE":""):"RCT отключена"),true);
 }
 boolean payHeal(CE.State s,boolean wounded){
  int r=s.skills.rank(10);
  if(wait>0)wait--;
  if(!on||r==0||!wounded||wait>0||s.energy<s.fee(cost(r)))return false;
  s.energy-=s.fee(cost(r));s.delay=Math.max(s.delay,10);wait=interval(r);healing=9;
  return true;
 }
 void tick(ServerPlayerEntity p,CE.State s){
  update(clock(p));
  if(healing>0)healing--;
  if(rising>0)rising--;
  if(!p.isAlive()||p.isSpectator()){on=false;healing=rising=0;return;}
  if(payHeal(s,p.getHealth()<p.getMaxHealth()))p.heal(1);
 }
 boolean canRise(CE.State s,long now){
  return on&&s.skills.rank(10)==10&&now>=ready&&s.energy>=s.skills.max()/2;
 }
 void spend(CE.State s,long now){
  ready=now+RECHARGE;update(now);
  s.energy-=s.skills.max()/2;s.delay=40;rising=32;wait=20;
 }
 static boolean allowDeath(LivingEntity entity,DamageSource damage,float amount){
  if(!(entity instanceof ServerPlayerEntity p)||p.isSpectator()||damage.isOf(DamageTypes.OUT_OF_WORLD)||damage.isOf(DamageTypes.GENERIC_KILL))return true;
  CE.State s=CE.state(p);Reverse r=s.reverse;
  long now=clock(p);
  if(!r.canRise(s,now))return true;
  try{
   Path f=path(p);Files.createDirectories(f.getParent());
   Files.writeString(f,Long.toString(now+RECHARGE));
  }catch(Exception e){System.err.println("RCT cooldown: "+e);}
  r.spend(s,now);
  p.setHealth(p.getMaxHealth()*.5f);
  p.extinguish();p.fallDistance=0;
  p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE,60,4,false,false,true));
  p.getWorld().playSound(null,p.getBlockPos(),SoundEvents.BLOCK_BEACON_ACTIVATE,SoundCategory.PLAYERS,1f,1.45f);
  p.sendMessage(Text.literal("RCT • Воскрешение  |  Откат 120 с"),true);
  CE.sync(p,s,true);return false;
 }
}
