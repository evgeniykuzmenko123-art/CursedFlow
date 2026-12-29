package ce;
import java.util.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.util.math.*;
import static java.lang.Math.*;

final class FlowFX {
 static class Clip{ Limitless.Pulse p;int stale,elapsed;double time; }
 static class Slash{Limitless.Pulse p;int age;Slash(Limitless.Pulse p){this.p=p;}}
 static final Map<Integer,Clip> clips=new HashMap<>();
 static final List<Slash> cuts=new ArrayList<>();
 static int stun,rush;
 static void clear(){clips.clear();cuts.clear();stun=rush=0;}
 static void receive(Limitless.Pulse p){
  if(p.id()==11){cuts.add(new Slash(p));return;}
  if(p.stage()==5)clips.remove(p.owner());
  else{
   var clip=clips.computeIfAbsent(p.owner(),k->new Clip());
   if(clip.p==null)clip.elapsed=p.age();
   clip.p=p;clip.stale=0;
  }
  if(p.age()>=Flow.POSE||p.stage()==5)VoidFX.receive(new Limitless.Pulse(p.pos(),p.aim(),9,p.stage(),25,0,p.owner()));
 }
 static void tick(){
  for(var clip:clips.values())clip.elapsed++;
  clips.values().removeIf(c->++c.stale>12||c.p.age()+c.stale>Flow.END+1);
  cuts.removeIf(c->++c.age>=7);
  if(stun>0)stun--;if(rush>0)rush--;
 }
 static Clip local(){
  if(clips.isEmpty()||Client.mc().player==null)return null;
  return clips.get(Client.mc().player.getId());
 }
 static double drop(double t){return Scene.smooth((t-25)/14);}
 static Scene.Shot camera(Entity e,float partial){
  for(var c:clips.values())c.time=max(0,c.elapsed-1)+partial;
  Clip c=local();if(c==null||e!=Client.mc().player)return null;
  double t=c.time,wide=Scene.smooth((t-6)/20),q=drop(t);
  var front=c.p.aim();var side=new Vec3d(-front.z,0,front.x);
  var focus=e.getLerpedPos(partial).add(0,1.56-.59*wide,0);
  var eye=Scene.clear(Client.mc().player,focus,focus.add(front.multiply(1.42+.98*wide+.32*q)).add(side.multiply( .61-1.16*wide+.44*q)).add(0,.06-.24*wide,0));
  var ray=focus.subtract(eye);
  return new Scene.Shot(eye,(float)toDegrees(atan2(-ray.x,ray.z)),(float)-toDegrees(atan2(ray.y,ray.horizontalLength())));
 }
 static void move(Entity e,MatrixStack m){
  var clip=clips.get(e.getId());if(clip==null)return;
  double t=clip.time,step=sin(PI*Scene.smooth((t-6)/13)),fall=sin(PI*drop(t));
  var axis=clip.p.aim();double lean=.065*step-.04*fall;
  m.translate(-axis.z*lean,-.045*step-.035*fall,axis.x*lean);
 }
 static boolean pose(PlayerEntityModel<?> m,LivingEntity p){
  Clip c=clips.get(p.getId());if(c==null)return false;
  double t=c.time;
  float raise=(float)Scene.smooth(t/10),plant=(float)Scene.smooth((t-6)/13),down=(float)drop(t);
  float k=(1-down)*raise;
  float settle=(float)sin(PI*plant),sweep=(float)sin(PI*down);
  float turn=.34f*(1-plant)-.14f*sweep;

  m.head.pitch=.3f-.35f*plant+.18f*sweep;m.head.yaw=-.32f*(1-plant)+.11f*down;m.hat.copyTransform(m.head);
  m.body.yaw=turn;m.jacket.copyTransform(m.body);
  m.rightArm.pitch=-.72f*(1-raise)-2.43f*k+.11f*down;
  m.rightArm.roll=.10f*k+.065f*(1-k)+.34f*sweep;
  m.rightArm.yaw=.08f*k-.28f*sweep;
  m.rightArm.pivotZ=5*(float)sin(turn);m.leftArm.pivotZ=-m.rightArm.pivotZ;
  m.rightArm.pivotX=-5*(float)cos(turn);m.leftArm.pivotX=-m.rightArm.pivotX;
  m.leftArm.pitch=.06f+.17f*settle-.25f*sweep;m.leftArm.yaw=turn;m.leftArm.roll=-.07f-.12f*sweep;
  m.leftLeg.pitch=-.24f*settle-.08f*plant;m.rightLeg.pitch=.09f*plant;
  m.leftLeg.roll=-.06f-.12f*plant;m.rightLeg.roll=.06f+.08f*plant;
  m.leftLeg.yaw=.08f;m.rightLeg.yaw=-.08f;
  m.leftPants.copyTransform(m.leftLeg);m.rightPants.copyTransform(m.rightLeg);
  m.leftSleeve.copyTransform(m.leftArm);m.rightSleeve.copyTransform(m.rightArm);
  return true;
 }
 static void overlay(net.minecraft.client.gui.DrawContext d){
  var c=local();if(c==null)return;
  int w=d.getScaledWindowWidth(),h=d.getScaledWindowHeight();
  double t=c.time;
  int bar=(int)(h*.105*Scene.smooth(t/6)*(1-Scene.smooth((t-36)/8)));
  d.fill(0,0,w,bar,0xff030210);d.fill(0,h-bar,w,h,0xff030210);
  if(t>5&&t<37){
   Client.label(d,"DOMAIN EXPANSION",w/2,(bar-8)/2,0xffb3a0ff);
   Client.label(d,"UNLIMITED VOID  •  0.2 s",w/2,h-(bar+8)/2,0xffbeefff);
  }
  if(t>38&&t<42)d.fill(0,0,w,h,((int)(183*(1-abs(t-40)/2))<<24)|0xdbcaff);
 }
 static void draw(VertexConsumer b,MatrixStack.Entry m,Vec3d camera,float delta){
  for(var c:clips.values()){
   double t=c.time;var origin=c.p.pos().subtract(camera);
   for(int j=0;j<3;j++){
    Vec3d prev=null;
    for(int i=0;i<=42;i++){
     double q=i/42.,a=q*4.9+j*2.094+t*.12,r=.65+drop(t)*.63+.06*sin(6*a+t*.12);
     var v=new Vec3d(r*cos(a),-.96+.035*sin(a*3)+q*q*.25,r*sin(a));
     if(prev!=null)Orbs.ribbon(b,m,origin,prev,v,.017*q,j==0?0xdabfff:0x9754ff,.92);
     prev=v;
    }
   }
  }
  for(var cut:cuts){
   var at=cut.p.pos().subtract(camera);double t=(cut.age+delta)/7;
   var n=at.normalize();var side=new Vec3d(n.z,0,-n.x).normalize();var up=n.crossProduct(side);
   for(int j=0;j<2;j++){
    Vec3d prev=null;
    for(int i=0;i<=22;i++){
     double f=i/22.,u=(f-.5)*2.7;
     var v=side.multiply(u).add(up.multiply((j==0?.56:-.33)*u+.25*t)).add(n.multiply(-.62+.25*u*u));
     if(prev!=null){
      double width=sin(PI*f)*(1-t);
      Orbs.ribbon(b,m,at,prev,v,width*.105,0xab41ff,.67);
      Orbs.ribbon(b,m,at,prev,v,width*.035,0xffffff,1);
     }
     prev=v;
    }
   }
  }
 }
}
