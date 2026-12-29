package ce;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
final class OpenShrine {
 static double time;
 static boolean local(){
  var p=Client.mc().player;if(p==null)return false;
  var f=VoidFX.fields.get(p.getId());
  return f!=null&&f.pulse.rank()>0&&f.pulse.rank()-1+f.stale<Domain.INTRO;
 }
 static Scene.Shot camera(Entity e,float delta){
  if(!local()||e!=Client.mc().player)return null;
  var f=VoidFX.fields.get(e.getId());
  double t=time=f.pulse.rank()-1+f.stale+delta;
  double in=Scene.smooth(t/51),out=Scene.smooth((t-51)/33);
  var z=f.pulse.aim();var x=new Vec3d(z.z,0,-z.x);
  var focus=e.getLerpedPos(delta).add(0,1.12+.36*in+.41*out,0);
  var eye=Scene.clear(Client.mc().player,focus,focus.add(z.multiply(3.35-1.88*in+3.11*out)).add(x.multiply(.93*(1-in)-.65*out)).add(0,-.21+.42*in-.91*out,0));
  var ray=focus.subtract(eye);
  return new Scene.Shot(eye,(float)toDegrees(atan2(-ray.x,ray.z)),(float)-toDegrees(atan2(ray.y,ray.horizontalLength())));
 }
 static void sign(PlayerEntityModel<?> m,double q){
  float k=(float)q;
  m.head.pitch=.24f-.21f*k;m.head.yaw=0;m.hat.copyTransform(m.head);
  m.body.yaw=0;m.jacket.copyTransform(m.body);
  for(int i:new int[]{-1,1}){
   var a=i<0?m.rightArm:m.leftArm;
   a.pivotX=i*(5-1.15f*k);a.pivotZ=-.8f*k;a.pivotY=2;
   a.pitch=-.13f-1.66f*k;a.yaw=i*.29f*k;a.roll=i*(float)(.28*sin(PI*k));
   (i<0?m.rightSleeve:m.leftSleeve).copyTransform(a);
  }
 }
 static boolean pose(PlayerEntityModel<?> m,LivingEntity p){
  var f=VoidFX.fields.get(p.getId());if(f==null||f.pulse.id()!=12)return false;
  boolean open=f.pulse.rank()>0;
  double t=open?(p==Client.mc().player?time:f.pulse.rank()-1+f.stale):f.pulse.age()+f.stale;
  if(t>=(open?90:36))return false;
  sign(m,Scene.smooth(t/(open?44:17))*(1-Scene.smooth((t-(open?78:26))/(open?12:10))));
  m.leftLeg.roll=-.1f;m.rightLeg.roll=.1f;
  m.leftPants.copyTransform(m.leftLeg);m.rightPants.copyTransform(m.rightLeg);
  return true;
 }
 static void overlay(net.minecraft.client.gui.DrawContext d){
  int w=d.getScaledWindowWidth(),h=d.getScaledWindowHeight();
  d.fill(0,0,w,16,0xff080309);d.fill(0,h-18,w,h,0xff080309);
  if(time>48)d.drawCenteredTextWithShadow(Client.mc().textRenderer,"BORDERLESS DOMAIN   /   MALEVOLENT SHRINE",w/2,h-13,0xffffb478);
 }
 static void draw(VertexConsumer b,MatrixStack.Entry m,Limitless.Pulse p,Vec3d cam,double t){
  if(t<51)return;
  var at=p.pos().subtract(cam);var back=p.aim().multiply(-1);
  ShrineFX.temple(b,m,at,back,(t-51)*.66);
  if(t<90)return;
  for(int i=0;i<34;i++){
   double cycle=(t-90+i*3.7)/12,u=cycle%1,a=i*2.4+floor(cycle)*1.87;
   var pos=at.add(VoidFX.unit(0,a).multiply(3+11*abs(sin(5*a)))).add(0,.8+1.2*sin(7*a),0);
   var dir=VoidFX.unit(.63*sin(a*11),a+PI/2);
   ShrineFX.edge(b,m,pos,dir,VoidFX.unit(.25,a),(.65+1.8*u),sin(PI*u));
  }
 }
}
