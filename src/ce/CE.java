package ce;
import net.minecraft.entity.mob.MobEntity;
import java.util.*;
import net.minecraft.entity.attribute.*;
import net.minecraft.text.Text;
import java.nio.file.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.*;
import net.minecraft.entity.player.*;
import net.minecraft.network.*;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.*;
import net.minecraft.world.World;

public class CE implements ModInitializer {
 public static final SimpleParticleType FLAME=FabricParticleTypes.simple();
 public static final SimpleParticleType GLOW=FabricParticleTypes.simple();
 public static final int[] COLORS={0x14cbff,0x5665ff,0x9954ff,0xff54bb,0xff364e,0xff8b23,0xffdf47,0x38ef99,0xc4eeff};
 public record Msg(int entity,int color,int energy,int bits) implements CustomPayload {
  static final Id<Msg> ID=new Id<>(Identifier.of("ce","state"));
  static final PacketCodec<RegistryByteBuf,Msg> CODEC=PacketCodec.of((m,b)->b.writeInt(m.entity).writeInt(m.color).writeInt(m.energy).writeInt(m.bits),b->new Msg(b.readInt(),b.readInt(),b.readInt(),b.readInt()));
  public Id<Msg> getId(){return ID;}
 }
 public record Impact(double x,double y,double z,int color) implements CustomPayload {
  static final Id<Impact> ID=new Id<>(Identifier.of("ce","impact"));
  static final PacketCodec<RegistryByteBuf,Impact> CODEC=PacketCodec.of((m,b)->b.writeDouble(m.x).writeDouble(m.y).writeDouble(m.z).writeInt(m.color),b->new Impact(b.readDouble(),b.readDouble(),b.readDouble(),b.readInt()));
  public Id<Impact> getId(){return ID;}
 }
 static class State {
  int color=-1,energy=100,delay,cd;
  boolean mode,body,fist,shield,air;
  Infinity.Flight borrowed;
  final Reverse reverse=new Reverse();
  final Motion motion=new Motion();
  boolean armed;MobEntity victim;
  final Injury injury=new Injury();
  final List<Shrine.Blade> blades=new ArrayList<>();
  final List<Shrine.Pillar> pillars=new ArrayList<>();
  boolean shrine;Shrine.Chant chant;
  int choice;
  int oldColor=-1,oldInfo=-1;
  final int[] extraCD=new int[2];
  void loadProfile(int raw){
   if(raw<0)return;
   if(raw<=0xffffff){oldColor=raw;return;}
   color=raw&0xffffff;shrine=(raw>>>24)==2;
  }
  int flash,streak;
  final Domain domain=new Domain();
  boolean discounted;
  int fee(int n){return Domain.price(n,domain.zone>0);}
  boolean black(int roll){return roll<BlackFlash.chance(skills.rank(11))+(domain.zone>0?10:0);}
  Msg last;
  final Skills skills=new Skills();
  Limitless spell;
  final int[] timers=new int[3];
  int drain,fraction,lastSkills=-1;

  int lastTimers=-1;
  void tick(){
   for(int i=0;i<3;i++)if(timers[i]>0)timers[i]--;
   for(int i=0;i<2;i++)if(extraCD[i]>0)extraCD[i]--;
   if(cd>0)cd--;
   if(flash>0)flash--;
   if(body||shield||air){drain+=((body?Skills.BODY:0)+(shield?Infinity.upkeep(skills.rank(8)):0)+(air?Infinity.flightCost(skills.rank(9)):0))*(domain.zone>0?7:10);energy=Math.max(0,energy-drain/100);drain%=100;delay=30;if(energy==0)body=shield=air=false;}
   else if(delay>0)delay--;
   else {fraction+=skills.regen();energy=Math.min(skills.max(),energy+fraction/10);fraction%=10;}
  }
  float strike(float base,boolean flashHit){
   if(!mode||!fist)return base;
   streak=flashHit?streak+1:0;
   float hit=strike(base);
   return flashHit?hit*BlackFlash.multiplier(skills.rank(12)):hit;
  }
  float strike(float base){if(!mode||!fist)return base;fist=false;cd=30;return base+skills.extra();}
  void keep(int mask){if((mask&32)==0)armed=false;if((mask&16)==0)reverse.on=false;if((mask&1)==0)body=false;if((mask&2)==0)fist=false;if((mask&4)==0)air=false;if((mask&8)==0)shield=false;}
  int timersPacked(){return (reverse.remaining<<24)|timers[0]|timers[1]<<8|timers[2]<<16;}
  boolean prepare(int id){
   if(spell!=null||!mode||id<3||id>5||!skills.unlocked(id)||timers[id-3]>0||energy<fee(Limitless.cost(id)))return false;
   discounted=domain.zone>0;energy-=fee(Limitless.cost(id));delay=35;if(energy==0)body=shield=air=false;
   timers[id-3]=Limitless.cooldown(id);return true;
  }
  void action(int a){
   if(mode&&a==2&&fist){fist=false;return;}
   if(a==0){mode=!mode;if(!mode)fist=armed=false;}
   if(mode&&a==1&&energy>0)body=!body;
   if(mode&&a==2&&!fist&&energy>=fee(Skills.OUTPUT)&&cd==0){energy-=fee(Skills.OUTPUT);delay=40;fist=true;if(energy==0)body=shield=air=false;}
  }
 }
 static final Map<PlayerEntity,State> states=new IdentityHashMap<>();
 public static final Map<Integer,Msg> view=new HashMap<>();
 static Path path(ServerPlayerEntity p){return p.getServer().getSavePath(WorldSavePath.ROOT).resolve("ce").resolve(p.getUuid()+".txt");}
 static Path skillsFile(ServerPlayerEntity p){return path(p).resolveSibling(p.getUuid()+".skills");}
 static void modifier(EntityAttributeInstance attr,int value){
  if(attr==null)return;
  Identifier id=Identifier.of("ce","vitality");
  var old=attr.getModifier(id);
  if(old!=null&&old.value()==value)return;
  attr.removeModifier(id);
  if(value>0)attr.addPersistentModifier(new EntityAttributeModifier(id,value,EntityAttributeModifier.Operation.ADD_VALUE));
 }
 static void apply(ServerPlayerEntity p,State s){
  if(s.skills.rank(10)==0)s.reverse.on=false;
  int r=s.skills.rank(0);
  modifier(p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH),2*r);
  modifier(p.getAttributeInstance(EntityAttributes.GENERIC_ARMOR),r);
  if(p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());
  s.energy=Math.min(s.energy,s.skills.max());
 }
 static void upgrade(ServerPlayerEntity p,State s,int req,int quote){
  int old=s.skills.pack(),oldRes=s.skills.res,before=s.skills.points;
  if(req>0?!s.skills.buy(req,quote):!s.skills.change(req,p.experienceLevel))return;
  try{
   Path f=skillsFile(p),tmp=f.resolveSibling(f.getFileName()+".tmp");
   Files.createDirectories(f.getParent());Files.writeString(tmp,s.skills.save());
   Files.move(tmp,f,StandardCopyOption.REPLACE_EXISTING);
  }catch(Exception e){s.skills.read(old,oldRes);p.sendMessage(Text.literal("Ошибка сохранения прокачки"),false);return;}
  if(req==0||req==Skills.ALL)p.addExperienceLevels(before-s.skills.points);
  apply(p,s);
 }
 static State state(ServerPlayerEntity p){return states.computeIfAbsent(p,k->{
  State s=new State();
  try{s.loadProfile(Integer.parseInt(Files.readString(path(p)).strip()));}catch(Exception ignored){}
  try{s.skills.load(Files.readString(skillsFile(p)));}catch(Exception ignored){}
  s.reverse.load(p);s.domain.load(p);
  s.energy=s.skills.max();apply(p,s);
  return s;
 });}
 public static boolean locked(PlayerEntity p){
  if(p.getWorld().isClient){Msg m=view.get(p.getId());return m!=null&&(m.bits&1)!=0;}
  State s=states.get(p);return s!=null&&s.mode;
 }
 static void sync(ServerPlayerEntity p,State s,boolean force){
  s.motion.sync(p,s,force);
  int info=(s.armed?1<<19:0)|(s.chant!=null?1<<18:0)|(s.shrine?1:0)|(s.extraCD[0]<<1)|(s.extraCD[1]<<9);
  if(force||info!=s.oldInfo){s.oldInfo=info;ServerPlayNetworking.send(p,new Msg(p.getId(),s.oldColor,info,-9));}
  if(force||s.skills.pack()!=s.lastSkills){
   s.lastSkills=s.skills.pack();
   ServerPlayNetworking.send(p,new Msg(p.getId(),s.lastSkills,s.skills.res,-2));
  }
  Msg m=new Msg(p.getId(),s.color,s.energy,s.reverse.flags()|(s.domain.zone>0?Domain.ON:0)|(s.discounted?Domain.DISCOUNT:0)|(s.mode?1:0)|(s.body?2:0)|(s.fist?4:0)|(s.shield?(8|(s.skills.rank(8)<<23)):0)|(s.air?8192:0)|(s.flash>0?1<<22:0)|(s.cd<<4)|(s.spell!=null&&s.spell.flight==0?((s.spell.id<<10)|(s.spell.age<<14)):0));
  if(s.lastTimers!=s.timersPacked()){s.lastTimers=s.timersPacked();ServerPlayNetworking.send(p,new Msg(p.getId(),0,s.lastTimers,-3));}
  if(!force&&m.equals(s.last))return;

  s.last=m;
  ServerPlayNetworking.send(p,m);
  for(var other:PlayerLookup.tracking(p))ServerPlayNetworking.send(other,m);
 }
 public static float damage(LivingEntity t,DamageSource d,float n){
  if(n<=0||t.getWorld().isClient||d==Flow.cutting)return n;
  if(d.isOf(DamageTypes.PLAYER_ATTACK)&&d.getAttacker() instanceof ServerPlayerEntity p){
   State s=state(p);
   if(s.body)n+=2;
   if(s.armed&&t instanceof MobEntity)n=Shrine.cleave(p,s,t,n);
   else if(s.mode&&s.fist&&p.getMainHandStack().isEmpty()){
    boolean black=s.black(p.getRandom().nextInt(100));
    if(black&&s.domain.zone==0)s.domain.zone=Domain.ZONE;
    n=s.strike(n,black);
    s.motion.play(p,22,12);
    var box=t.getBoundingBox();
    var eyes=p.getEyePos();
    var center=box.getCenter();
    var edge=box.raycast(eyes,center).orElse(center);
    var hit=new Impact(edge.x,edge.y,edge.z,black?BlackFlash.IMPACT:s.color);
    if(black)Finish.mark(t,p,d,hit);else Finish.impact(p,hit);
    sync(p,s,true);
   }
  }
  if(d.getAttacker() instanceof ServerPlayerEntity source&&source!=t)n=state(source).skills.power(n);
  if(t instanceof ServerPlayerEntity v&&state(v).body)n*=1-state(v).skills.guard()/100f;
  return n;
 }
 public void onInitialize(){
  Choose.register();
  EntityTrackingEvents.START_TRACKING.register(Injury::send);
  net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DEATH.register(Reverse::allowDeath);
  Registry.register(Registries.PARTICLE_TYPE,Identifier.of("ce","glow"),GLOW);
  Registry.register(Registries.PARTICLE_TYPE,Identifier.of("ce","flame"),FLAME);
  PayloadTypeRegistry.playS2C().register(Terrain.Debris.ID,Terrain.Debris.CODEC);
  PayloadTypeRegistry.playS2C().register(Limitless.Pulse.ID,Limitless.Pulse.CODEC);
  PayloadTypeRegistry.playS2C().register(Impact.ID,Impact.CODEC);
  PayloadTypeRegistry.playC2S().register(Msg.ID,Msg.CODEC);
  PayloadTypeRegistry.playS2C().register(Msg.ID,Msg.CODEC);
  ServerPlayNetworking.registerGlobalReceiver(Msg.ID,(m,c)->{
   var p=c.player();State s=state(p);
   boolean editing=s.choice!=0&&m.energy==s.choice&&s.color>=0;
   if(editing&&m.bits==12){Choose.finish(p,s);return;}
   if(editing&&m.bits==3&&Choose.busy(p,s)){
    p.sendMessage(Text.literal("Дождись завершения техники"),false);return;
   }
   if(Flow.blocked(p))return;
   if((s.color<0||editing)&&m.bits==3&&m.color>=0&&m.color<2*COLORS.length){
    int rgb=s.oldColor>=0?s.oldColor:COLORS[m.color%COLORS.length];
    boolean shrine=m.color>=COLORS.length;
    try{
     Path dest=path(p),tmp=dest.resolveSibling(p.getUuid()+".choice.tmp");
     Files.createDirectories(dest.getParent());
     Files.writeString(tmp,""+(rgb|((shrine?2:1)<<24)));
     Files.move(tmp,dest,StandardCopyOption.REPLACE_EXISTING);
     if(editing){
      if(s.shrine!=shrine){
       s.shield=s.air=s.armed=false;s.motion.duration=0;
       s.blades.clear();s.pillars.clear();
      }
      Choose.finish(p,s);
      p.sendMessage(Text.literal("Выбор сохранён • "+(shrine?"Shrine":"Limitless")),false);
     }
     s.color=rgb;s.shrine=shrine;s.oldColor=-1;
    }catch(Exception e){p.sendMessage(Text.literal("Не удалось сохранить выбор"),false);}
   }else if(m.bits==7){
    if(s.spell!=null&&s.spell.id==m.color&&Charge.supported(m.color))s.spell.released=true;
   }else if(m.bits==8&&s.color>=0&&p.isAlive()&&!p.isSpectator()){
    int id=m.color;
    if(id==9)s.domain.cast(p,s);
    else if(id==8){
     if(s.skills.unlocked(8))s.reverse.toggle(p,s);
     else p.sendMessage(Text.literal("Сначала изучи RCT в дереве"),true);
    }else if(id==10)s.air=false;
    else if(id==7&&!s.shrine&&!s.air&&s.skills.unlocked(7)&&!p.getAbilities().allowFlying){
     if(s.energy==0)p.sendMessage(Text.literal("Недостаточно CE для полёта"),true);
     else Infinity.toggle(p,s,7);
    }
   }else if(m.bits==6&&s.color>=0&&p.isAlive()&&!p.isSpectator()&&s.mode){
    int id=m.color;
    if(id==9)s.domain.cast(p,s);
    else if(id==8&&s.skills.unlocked(8))s.reverse.toggle(p,s);
    else if(id==6||id==7){if(s.shrine)Shrine.instant(p,s,id);else Infinity.toggle(p,s,id);}
    else if(s.shrine&&id==4)Shrine.arm(p,s);
    else if(s.prepare(id))Limitless.cast(p,s,id);
    else if(id>=3&&id<=5&&s.skills.unlocked(id)&&s.energy<s.fee(Limitless.cost(id)))p.sendMessage(Text.literal("Нужно "+s.fee(Limitless.cost(id))+" CE"),true);
   }else if(m.bits==5&&s.color>=0&&p.isAlive()&&!p.isSpectator()){upgrade(p,s,m.color,m.energy);
   }else if(m.bits==4){s.keep(m.color);
   }else if(s.color>=0&&p.isAlive()&&!p.isSpectator()&&m.bits>=0&&m.bits<=2){
    boolean before=s.body;s.action(m.bits);if(!before&&s.body)s.motion.play(p,1,21);if(s.mode)p.stopUsingItem();
   }
   Infinity.reconcile(p,s);sync(p,s,true);
  });
  ServerTickEvents.START_SERVER_TICK.register(server->Flow.start());
  ServerTickEvents.START_WORLD_TICK.register(Infinity::protect);
  ServerTickEvents.START_WORLD_TICK.register(Domain::before);
  ServerTickEvents.END_SERVER_TICK.register(server->{
   Finish.tickAll();
   var players=server.getPlayerManager().getPlayerList();
   for(var old:List.copyOf(states.keySet()))if(!players.contains(old)){
    var removed=states.remove(old);
    if(removed!=null&&old instanceof ServerPlayerEntity owner)removed.domain.close(owner);
   }
   int now=server.getTicks();
   for(var p:players){
    State s=state(p);
    if(!p.isAlive()||p.isSpectator()){s.body=s.mode=s.fist=false;s.streak=0;}
    if(now%2==0)s.tick();
    if(s.chant!=null&&!s.chant.tick(p,s))s.chant=null;
    Shrine.ongoing(p,s);s.reverse.tick(p,s);s.injury.care(p,s);s.domain.tick(p,s);
    Infinity.reconcile(p,s);
    if(s.spell!=null&&!s.spell.tick(p,s))s.spell=null;
    sync(p,s,now%20==0);
   }
  });
  ServerLifecycleEvents.SERVER_STOPPING.register(server->Finish.stop());
  ServerPlayConnectionEvents.DISCONNECT.register((h,s)->{var st=states.get(h.player);if(st!=null)st.domain.close(h.player);var scene=Finish.players.get(h.player);if(scene!=null)scene.end();});
  ServerLifecycleEvents.SERVER_STOPPED.register(server->{Hollow.clear(false);states.clear();Flow.stunned.clear();Shrine.grip.clear();Domain.frozen.clear();Infinity.held.clear();});
 }
}
