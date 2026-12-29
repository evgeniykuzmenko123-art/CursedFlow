package ce;
import net.minecraft.client.particle.*;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
class Spark extends SpriteBillboardParticle {
 Spark(ClientWorld w,double x,double y,double z,double r,double g,double b,SpriteProvider s){
  super(w,x,y,z);setSprite(s);setColor((float)r,(float)g,(float)b);
  maxAge=10+random.nextInt(11);scale=.06f+random.nextFloat()*.095f;collidesWithWorld=false;
 }
 public ParticleTextureSheet getType(){return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;}
 public int getBrightness(float t){return 15728880;}
 public void tick(){super.tick();alpha=1f-(float)age/maxAge;scale*=.96f;velocityX+=Math.sin(age*.7)*.004;}
 static void impact(CE.Impact m){
  var client=Client.mc();if(client.world==null)return;
  boolean black=m.color()==BlackFlash.IMPACT;
  if(black)Orbs.flash(new net.minecraft.util.math.Vec3d(m.x(),m.y(),m.z()));
  int c=black?0xf10526:m.color();var rng=client.world.random;
  for(int i=0;i<36;i++){
   double a=i*2.39996323,vertical=i<20?(rng.nextDouble()-.5)*.36:rng.nextDouble()*2-1;
   double radius=Math.sqrt(1-vertical*vertical),vx=Math.cos(a)*radius,vz=Math.sin(a)*radius;
   double speed=.09+rng.nextDouble()*.20;
   int color=black&&i%2==0?0x09010f:i%5==0?Glyph.mix(c,0xffffff,60):c;
   var f=client.particleManager.addParticle(CE.FLAME,m.x()+vx*.08,m.y()+vertical*.08,m.z()+vz*.08,(color>>16&255)/255.,(color>>8&255)/255.,(color&255)/255.);
   if(f instanceof Spark spark){
    spark.maxAge=6+rng.nextInt(8);spark.scale*=1.35f;
    spark.setVelocity(vx*speed,vertical*speed+.025,vz*speed);
   }
  }
 }
 static void spawn(Entity p,int c){
  if(p==null)return;
  var random=p.getRandom();
  for(int i=0;i<5;i++){
   double a=random.nextDouble()*6.283,r=.32+random.nextDouble()*.21;
   double x=Math.cos(a),z=Math.sin(a);
   var f=Client.mc().particleManager.addParticle(CE.FLAME,p.getX()+x*r,p.getY()+p.getHeight()*(random.nextDouble()*.9),p.getZ()+z*r,(c>>16&255)/255.,(c>>8&255)/255.,(c&255)/255.);
   if(f!=null){
    double speed=.002;
    f.setVelocity(x*speed,.045+random.nextDouble()*.067,z*speed);
   }
  }
 }
}
