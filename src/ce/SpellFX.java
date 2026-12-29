package ce;
import java.util.*;
import net.minecraft.client.particle.*;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

final class SpellFX extends SpriteBillboardParticle {
 static final List<Limitless.Pulse> bursts=new ArrayList<>();
 static SpriteProvider sprites;
 static void orbit(net.minecraft.client.network.AbstractClientPlayerEntity player,int bits){
  var mc=Client.mc();if(sprites==null||player.isInvisible()||mc.world==null||mc.player.squaredDistanceTo(player)>2304)return;
  double t=player.age*.14;
  var pos=player.getPos();boolean fp=player==mc.player&&mc.options.getPerspective().isFirstPerson();
  if((bits&Domain.ON)!=0)for(int i=0;i<3;i++){
   double a=t*2+i*2.094;
   var at=pos.add(.52*Math.sin(a),.15+((player.age*3+i*11)%31)*.05,.52*Math.cos(a));
   var f=new SpellFX(mc.world,at.x,at.y,at.z,i==1?0x190417:0xff1037,i==1?.09f:.053f);
   f.setVelocity(0,.085,0);f.maxAge=5;mc.particleManager.addParticle(f);
  }
  if((bits&(Reverse.HEAL|Reverse.RISE))!=0){
   boolean rise=(bits&Reverse.RISE)!=0;
   int count=rise?42:14;
   for(int i=0;i<count;i++){
    double u=(i/(double)count+player.age*.047)%1,a=u*5.4+t*1.4+Math.PI*(i%2);
    double r=(rise?1.2:.52)*(.4+.6*Math.sin(u*Math.PI));
    var at=pos.add(r*Math.cos(a),u*(rise?2.7:1.95),r*Math.sin(a));
    if(fp&&at.squaredDistanceTo(player.getEyePos())<.28)continue;
    var f=new SpellFX(mc.world,at.x,at.y,at.z,i%3==0?0xffffff:rise?0xffdf88:0x51ffb6,rise?.105f:.065f);
    f.maxAge=4;f.setVelocity(0,.06,0);mc.particleManager.addParticle(f);
   }
  }
  if((bits&8)!=0){
   boolean hit=(bits&(1<<22))!=0;
   int n=hit?56:20;
   double radius=1.55+.15*((bits>>23)&7);
   for(int i=0;i<n;i++){
    double y=1-2*(i+.5)/n,a=i*2.39996+t,h=Math.sqrt(1-y*y);
    double r=radius+.045*Math.sin(a*4+t);
    var at=pos.add(Math.cos(a)*h*r,1+y*r*.72,Math.sin(a)*h*r);
    mc.particleManager.addParticle(new SpellFX(mc.world,at.x,at.y,at.z,hit?0xd2ffff:0x50dfff,(fp?.55f:1)*(hit?.113f:.058f)));
   }
  }
  if((bits&8192)!=0){
   for(int i=0;i<18;i++){
    double a=t*1.5+i*Math.PI/9;
    var at=pos.add(.54*Math.cos(a),-.08+.07*Math.sin(a*3+t),.54*Math.sin(a));
    var f=new SpellFX(mc.world,at.x,at.y,at.z,i%3==0?0xe7f9ff:0x85aaff,.088f);
    f.maxAge=5;f.setVelocity(0,-.13,0);mc.particleManager.addParticle(f);
   }
  }
 }
 SpellFX(ClientWorld world,double x,double y,double z,int color,float size){
  super(world,x,y,z);setSprite(sprites);
  setColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f);
  collidesWithWorld=false;scale=size;maxAge=2;alpha=.92f;
 }
 public ParticleTextureSheet getType(){return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;}
 public int getBrightness(float delta){return 15728880;}
 public void tick(){super.tick();alpha*=.47f;scale*=.83f;}
 static void receive(Limitless.Pulse p){
  if(p.id()==12){VoidFX.receive(p);return;}
  if(p.id()>=13){ShrineFX.receive(p);return;}
  if(p.id()==10||p.id()==11){FlowFX.receive(p);return;}
  if(p.id()==9){VoidFX.receive(p);return;}
  Orbs.accept(p);
  if(p.stage()<2)render(p,p.age());
  else if(bursts.size()<16)bursts.add(new Limitless.Pulse(p.pos(),p.aim(),p.id(),p.stage(),0,p.rank(),p.owner()));
 }
 static void tickFX(){
  for(var it=bursts.listIterator();it.hasNext();){
   var p=it.next();render(p,p.age());
   if(p.age()>=9)it.remove();else it.set(new Limitless.Pulse(p.pos(),p.aim(),p.id(),p.stage(),p.age()+1,p.rank(),p.owner()));
  }
 }
 static void render(Limitless.Pulse p,int age){
  var mc=Client.mc();if(mc.world==null||sprites==null)return;
  Vec3d z=p.aim().normalize(),side=z.crossProduct(new Vec3d(0,1,0)).normalize();
  final Vec3d x=side.lengthSquared()<.1?new Vec3d(1,0,0):side,y=x.crossProduct(z);
  double boost=(p.rank()>>3)/60.;
  Flux.charged((u,v,w,size,c)->{
   var pos=p.pos().add(x.multiply(u)).add(y.multiply(v)).add(z.multiply(w));
   if(mc.gameRenderer.getCamera().getPos().squaredDistanceTo(pos)>.16)
    mc.particleManager.addParticle(new SpellFX(mc.world,pos.x,pos.y,pos.z,c,(float)size));
  },p.id(),p.stage(),age,p.rank()&7,boost);
 }
}
