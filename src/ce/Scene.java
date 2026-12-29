package ce;
import java.util.*;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.*;
import net.minecraft.util.Arm;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
import static java.lang.Math.*;

public final class Scene {
 static final Map<Integer,Scene> scenes=new HashMap<>();
 final AbstractClientPlayerEntity player;
 final LivingEntity mob;
 final Vec3d start,target,axis,side;
 final double half,hand,yaw;
 int tick,streak;
 double time;
 boolean thrown;
 Vec3d lastEye,lastAim;double lastFrame=-1;
 public record Shot(Vec3d eye,float yaw,float pitch){}
 Scene(AbstractClientPlayerEntity p,LivingEntity m){
  player=p;mob=m;start=p.getPos();target=m.getPos();
  axis=Finish.direction(start,target,p.getYaw());
  hand=p.getMainArm()==Arm.RIGHT?1:-1;
  side=new Vec3d(-axis.z,0,axis.x).multiply(hand);
  double width=m.getWidth()*.5;
  if(m.getType()==EntityType.GHAST)width=2.28;
  if(m.getType()==EntityType.ENDER_DRAGON)width=7.45;
  if(m.getType()==EntityType.ELDER_GUARDIAN)width=1.42;
  if(m.getType()==EntityType.RAVAGER)width=1.43;
  if(m.getType()==EntityType.HOGLIN||m.getType()==EntityType.ZOGLIN)width=1.10;
  if(m.getType()==EntityType.WARDEN)width=.64;
  if(m.getType()==EntityType.PHANTOM)width=.48;
  half=width;yaw=toDegrees(atan2(-axis.x,axis.z));
 }
 static void receive(CE.Msg msg){
  var c=Client.mc();
  if(c.world==null)return;
  int id=msg.entity();
  if(msg.bits()==Finish.START){
   if(c.world.getEntityById(id) instanceof AbstractClientPlayerEntity p&&c.world.getEntityById(msg.color()) instanceof LivingEntity m)
    {var clip=new Scene(p,m);clip.streak=msg.energy();scenes.put(id,clip);}
   return;
  }
  var s=scenes.get(id);
  if(s==null||s.mob.getId()!=msg.color())return;
  if(msg.bits()==Finish.STOP)scenes.remove(id);
  if(msg.bits()==Finish.THROW){
   s.tick=Finish.LAUNCH;s.thrown=true;
   Orbs.flash(s.contact(Finish.LAUNCH));Orbs.flash(s.target.add(0,s.mob.getHeight()*.51,0));
  }
 }
 static void update(){
  FlowFX.tick();
  var c=Client.mc();
  scenes.values().removeIf(s->{
   if(s.player.isRemoved()||s.mob.isRemoved()||s.player.getWorld()!=c.world||!s.player.isAlive()||++s.tick>Finish.END+30)return true;
   if(!s.thrown){
    s.mob.hurtTime=0;
   }
   return false;
  });
 }
 static Scene local(){
  var p=Client.mc().player;
  return p==null?null:scenes.get(p.getId());
 }
 public static boolean active(){return OpenShrine.local()||FlowFX.local()!=null||!scenes.isEmpty()&&local()!=null;}
 public static boolean charged(Entity p){return FlowFX.clips.containsKey(p.getId())||scenes.containsKey(p.getId());}
 static double smooth(double x){
  double u=max(0,min(1,x));return u*u*(3-2*u);
 }
 static double wind(double t){return smooth((t+6)/Finish.WIND);}
 static double punch(double t){return smooth((t-Finish.WIND)/(Finish.CONTACT-Finish.WIND));}
 static double press(double t){return smooth((t-Finish.CONTACT)/60.);}
 static double recovery(double t){return smooth((t-Finish.LAUNCH)/12.);}
 static double compression(double t){
  if(t<Finish.CONTACT)return 0;
  return (.13*smooth((t-Finish.CONTACT)/3)+.41*press(t))*(1-smooth((t-Finish.LAUNCH)/4));
 }
 double hitY(){
  if(mob.getType()==EntityType.ENDER_DRAGON)return 1.15;
  return max(.12,min(mob.getHeight()*.62,1.38+start.y-target.y));
 }
 double lift(double t){
  double gap=.69-(target.y+hitY()-start.y);
  return Math.clamp(gap,0,.60)*smooth((t-52)/24)*(1-smooth((t-Finish.LAUNCH)/4));
 }
 double lean(){
  double y=target.y+hitY()+lift(Finish.CONTACT)-start.y;
  return y<.94?acos(Math.clamp((y+.42)/1.38,.35,1)):0;
 }
 double reachY(){return 1.38*cos(lean());}
 double frame(){return min(6,max(0,max(half-.38,mob.getHeight()*.39-.84)));}
 double pitch(double t){
  double aim=asin(Math.clamp((target.y+hitY()+lift(Finish.CONTACT)-start.y-reachY())/.61,-.95,.95));
  return (-.95+1.74*wind(t))*(1-punch(t))+(-PI/2-aim)*punch(t)*(1-.62*recovery(t));
 }
 Vec3d contact(double t){
  double depth=half*(1-compression(t));
  return target.add(axis.multiply(-depth+min(.23,half*.65)*press(t))).add(0,hitY()+lift(t),0);
 }
 Vec3d armOffset(double t){
  double l=lean()*punch(t)*(1-recovery(t));
  return side.multiply(.31).add(axis.multiply(1.38*sin(l)-.60*sin(pitch(t)))).add(0,1.38*cos(l)-.60*cos(pitch(t)),0);
 }
 Vec3d body(double t){
  double coil=sin(PI*wind(t)),load=sin(PI*punch(t));
  Vec3d brace=start.subtract(axis.multiply(.24*wind(t))).add(side.multiply(.115*coil)).add(0,-.11*coil-.13*load,0);
  var finish=contact(min(t,Finish.LAUNCH)).subtract(armOffset(min(t,Finish.LAUNCH)));
  return brace.lerp(finish,punch(t)).lerp(start,recovery(t));
 }
 Vec3d fist(double t){return body(t).add(armOffset(t));}
 public static boolean portrait(Entity e){
  if(scenes.isEmpty())return false;
  var s=local();return s!=null&&s.mob==e&&s.time>=Finish.CONTACT+17&&s.time<Finish.CONTACT+32;
 }
 public static int light(Entity e,int base){
  if(FlowFX.clips.containsKey(e.getId()))return 15728880;
  if(scenes.isEmpty())return base;
  for(var s:scenes.values())if(e==s.player||e==s.mob)return 15728880;
  return base;
 }
 public static void react(LivingEntity e,net.minecraft.client.render.entity.model.EntityModel<?> model){
  if(scenes.isEmpty()||!(model instanceof net.minecraft.client.render.entity.model.BipedEntityModel<?> m))return;
  for(var s:scenes.values())if(s.mob==e){
   double t=s.time,q=smooth((t-Finish.WIND)/20),force=smooth((t-Finish.CONTACT)/5);
   m.rightArm.pitch=m.leftArm.pitch=(float)(-.87+1.18*q+.51*force);
   m.rightArm.roll=(float)(.16+.44*q);m.leftArm.roll=-m.rightArm.roll;
   m.rightArm.yaw=m.leftArm.yaw=0;
   m.head.pitch=(float)(.15-.65*force+.13*sin(t*.75)*force);
   m.rightLeg.pitch=(float)(.36*force+.32*sin(t*.24)*force);
   m.leftLeg.pitch=(float)(-.45*force-.18*sin(t*.3)*force);
   m.rightArm.roll+=(float)(.29*force*sin(t*.22));m.leftArm.roll-=(float)(.31*force*sin(t*.19));
   m.hat.copyTransform(m.head);
   return;
  }
 }
 static void aura(Current.Stroke pen,double t){
  for(int j=0;j<7;j++){
   double a=t*.19+j*2.4;
   Vec3d prev=null;
   for(int k=0;k<=12;k++){
    double q=k/12.,ang=a+q*2.2,r=.16+.08*sin(PI*q)+.025*sin(13*q+t*.31);
    var v=new Vec3d(cos(ang)*r,(q-.4)*.56,sin(ang)*r);
    if(prev!=null){
     double w=.022*sin(PI*q)+.003;
     pen.draw(prev,v,w*2.7,0x00bfff,.23);
     pen.draw(prev,v,w,0x80ffff,.86);
    }
    prev=v;
   }
  }
 }
 static void effects(net.minecraft.client.render.VertexConsumer buf,MatrixStack.Entry mat,Vec3d eye){
  for(var s:scenes.values()){
   double t=s.time;
   if(t>=Finish.LAUNCH)continue;
   Vec3d at=s.fist(t).subtract(eye);
   if(t<Finish.WIND){
    aura((a,b,w,c,o)->Orbs.ribbon(buf,mat,at,a,b,w,c,o),t);
   }else{
    double span=t<Finish.CONTACT?.31+.18*punch(t):.54+.24*press(t);
    double beat=(t-Finish.WIND)%6;
    BlackFlash.arcs((a,b,w,c,o)->Orbs.ribbon(buf,mat,at,a.multiply(span),b.multiply(span),w*.46,c,o),beat+1);
   }
  }
 }
 public static boolean pose(PlayerEntityModel<?> model,LivingEntity p){
  if(OpenShrine.pose(model,p))return true;
  if(FlowFX.pose(model,p))return true;
  Scene s=scenes.get(p.getId());if(s==null)return false;
  boolean right=s.hand>0;
  ModelPart arm=right?model.rightArm:model.leftArm,other=right?model.leftArm:model.rightArm;
  double t=s.time;
  arm.pitch=(float)(s.pitch(t)+s.lean()*punch(t)*(1-recovery(t)));arm.yaw=0;arm.roll=0;
  arm.pivotX=right?-5:5;arm.pivotZ=0;arm.pivotY=2;
  double drive=sin(PI*punch(t)),hold=sin(PI*press(t)),back=recovery(t);
  double brace=wind(t)*(1-punch(t));
  float twist=(float)(s.hand*(.52*brace-.21*drive-.09*hold+.17*sin(PI*back)));
  model.body.yaw=twist;
  arm.pivotX=(right?-5:5)*(float)cos(twist);other.pivotX=-arm.pivotX;
  arm.pivotZ=(float)(s.hand*5*sin(twist));other.pivotZ=-arm.pivotZ;
  model.head.yaw=(float)(-.18*s.hand*brace+.11*s.hand*hold);
  model.head.pitch=(float)(.43*(1-punch(t))+.4*max(0,s.pitch(t)+PI/2)*punch(t)-.2*wind(t)+.19*hold+.16*back);
  model.hat.copyTransform(model.head);model.jacket.copyTransform(model.body);
  other.pitch=(float)(-.72-.67*brace+.69*punch(t)+.39*drive-.48*hold-.23*back);
  other.yaw=(float)(s.hand*(.18+.27*brace));other.roll=(float)(-s.hand*(.08+.14*hold));
  model.rightLeg.roll=(float)(.065+.13*drive+.08*hold);
  model.leftLeg.roll=-model.rightLeg.roll;
  model.rightLeg.pitch=(float)(s.hand*(.16+.26*brace-.51*punch(t)-.19*drive+.12*hold)*(1-recovery(t)));
  model.leftLeg.pitch=-model.rightLeg.pitch;
  model.rightPants.copyTransform(model.rightLeg);model.leftPants.copyTransform(model.leftLeg);
  model.rightSleeve.copyTransform(model.rightArm);model.leftSleeve.copyTransform(model.leftArm);
  return true;
 }
 public static void transform(Entity e,MatrixStack mat,double x,double y,double z,float partial){
  FlowFX.move(e,mat);
  if(scenes.isEmpty())return;
  for(var s:scenes.values()){
   if(s.mob!=e&&s.player!=e)continue;
   double t=s.time;
   Vec3d offset;
   if(e==s.player){
    offset=s.body(t).subtract(e.getLerpedPos(partial));
    mat.translate(x+offset.x,y+offset.y,z+offset.z);
    float heading=MathHelper.lerpAngleDegrees(partial,s.player.prevBodyYaw,s.player.bodyYaw);
    mat.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)-s.yaw));
    mat.multiply(RotationAxis.POSITIVE_X.rotation((float)(s.lean()*punch(t)*(1-recovery(t)))));
    mat.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(heading));
   }else{
    offset=s.thrown?Vec3d.ZERO:s.target.subtract(e.getLerpedPos(partial)).add(0,s.lift(t),0);
    double k=compression(t);
    mat.translate(x+offset.x,y+offset.y,z+offset.z);
    mat.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)-s.yaw));
    mat.translate(0,s.hitY(),0);
    mat.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float)(9*k+28*smooth((t-Finish.LAUNCH)/12))));
    mat.scale((float)(1+.27*k),(float)(1-.21*k),(float)(1-k));
    mat.translate(0,-s.hitY(),0);
    mat.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)s.yaw));
   }
   mat.translate(-x,-y,-z);return;
  }
 }
 static Vec3d clear(AbstractClientPlayerEntity p,Vec3d from,Vec3d eye){
  var w=p.getWorld();
  var hit=w.raycast(new RaycastContext(from,eye,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));
  if(hit.getType()==net.minecraft.util.hit.HitResult.Type.MISS)return eye;
  return hit.getPos().subtract(eye.subtract(from).normalize().multiply(.18));
 }
 public static Shot camera(Entity focused,float partial){
  var shrine=OpenShrine.camera(focused,partial);if(shrine!=null)return shrine;
  var fast=FlowFX.camera(focused,partial);if(fast!=null)return fast;
  if(scenes.isEmpty())return null;
  for(var clip:scenes.values())clip.time=clip.thrown?clip.tick+partial:min(Finish.LAUNCH,clip.tick+partial);
  Scene s=local();if(s==null||focused!=s.player)return null;
  double t=s.time,a=punch(t),b=press(t);
  Vec3d fist=s.fist(t),hit=s.contact(min(t,Finish.LAUNCH));
  Vec3d focus=fist.lerp(s.body(t).add(0,1.32,0),.37*(1-a)).lerp(hit,.35*a);
  Vec3d offset=s.side.multiply(1.8-.12*a+.32*b).add(s.axis.multiply(.74-1.25*a+.91*b)).add(0,.37-.25*a+.1*sin(t*.09),0);
  if(t<20){
   focus=fist.add(0,.06,0);
   offset=s.side.multiply(.48+.014*t).add(s.axis.multiply(.29)).add(0,.10+.08*cos(.12*t),0);
  }else if(t<Finish.WIND){
   double q=smooth((t-20)/34.);
   focus=s.body(t).lerp(s.target,.36).add(0,1.12,0);
   offset=s.side.multiply(2.2+q*.53).add(s.axis.multiply(.57-.9*q)).add(0,.57-.3*q,0);
  }else if(t<Finish.CONTACT){
   focus=fist.lerp(hit,.14);
   offset=s.side.multiply(.83+.57*a).add(s.axis.multiply(-.49+.83*a)).add(0,.19,0);
  }else if(t>=Finish.CONTACT+17&&t<Finish.CONTACT+32){
   focus=s.body(t).add(s.axis.multiply(1.57*sin(s.lean()))).add(0,1.57*cos(s.lean()),0);
   offset=s.side.multiply(.49).add(s.axis.multiply(.86-.010*(t-Finish.CONTACT-17))).add(0,.075,0);
  }else if(t>=Finish.CONTACT+32){
   focus=hit;
   offset=s.side.multiply(1.45+.38*(1-b)).add(s.axis.multiply(-.58+.37*b)).add(0,.11,0);
  }
  if(t>=20&&t<Finish.WIND){
   focus=focus.add(0,min(2,s.frame()*.5)-max(0,1-s.mob.getHeight())*.32,0);
   offset=offset.add(s.side.multiply(s.frame()*1.68));
  }else if(t>=Finish.CONTACT&&!(t>=Finish.CONTACT+17&&t<Finish.CONTACT+32)){
   offset=offset.add(s.side.multiply(s.frame()*.75)).add(0,min(.65,s.lean()*.68),0);
  }
  if(t>=Finish.WIND&&t<Finish.LAUNCH&&(t<Finish.CONTACT+17||t>=Finish.CONTACT+32)){
   double size=s.half;
   double back=max(.12,min(1.52,size*.54));
   if(s.mob.getType()==EntityType.WARDEN)back=.82;
   double pull=max(0,min(3.9,size-.35));
   offset=s.side.multiply(1.62+pull+.25*cos(.06*t)).subtract(s.axis.multiply(back)).add(0,.22+.48*s.lean()+.14*pull,0);
   if(t<Finish.CONTACT)focus=fist.lerp(hit,.22);
   if(size>1.4)focus=focus.add(0,.20,0);
  }
  if(s.half>=1.38&&t>=20&&t<Finish.WIND){
   focus=s.body(t).lerp(s.target,.48).add(0,min(2.6,.9+s.half*.47),0);
   offset=s.side.multiply(min(8,2.9+1.14*s.half)).subtract(s.axis.multiply(1.18)).add(0,.52,0);
  }
  if(s.mob.getType()==EntityType.ENDER_DRAGON&&t>=Finish.WIND&&(t<Finish.CONTACT+17||t>=Finish.CONTACT+32)){
   focus=fist.lerp(hit,.32);
   offset=s.side.multiply(3.45).subtract(s.axis.multiply(1.24)).add(0,.60,0);
  }
  if(s.thrown){
   var flying=s.mob.getLerpedPos(partial).add(0,s.mob.getHeight()*.51,0);
   focus=hit.lerp(flying,s.half>1.3?.92:.75);
   offset=s.side.multiply(2.1+min(2,s.frame())+min(3.18,flying.distanceTo(hit)*.25)).subtract(s.axis.multiply(1.4)).add(0,1.05,0);
  }
  if(s.mob.getType()==EntityType.GIANT&&t>=20&&t<Finish.WIND){
   focus=s.start.lerp(s.target,.63).add(0,4.45,0);
   offset=s.side.multiply(9.2).subtract(s.axis.multiply(2.1)).add(0,1.1,0);
  }
  if(s.thrown&&(s.half>1.85||s.mob.getType()==EntityType.GIANT)){
   focus=s.mob.getLerpedPos(partial).add(0,s.mob.getHeight()*.42,0);
   offset=s.side.multiply(min(11,6+s.frame())).subtract(s.axis.multiply(5.6)).add(0,1.5,0);
  }
  double kick=t<Finish.CONTACT?0:.055*exp(-(t-Finish.CONTACT)*.2)+.012*(1-b);
  if(s.thrown)kick=.10*exp(-(t-Finish.LAUNCH)*.32);
  Vec3d eye=clear(s.player,focus,focus.add(offset).add(0,kick*sin(5*t),kick*cos(t*7)));
  if(eye.distanceTo(focus)<.6)eye=clear(s.player,focus,focus.subtract(offset).add(0,.55,0));
  if(eye.distanceTo(focus)<offset.length()*.60){
   Vec3d reverse=offset.subtract(s.side.multiply(2*s.side.dotProduct(offset)));
   Vec3d alt=clear(s.player,focus,focus.add(reverse));
   if(alt.squaredDistanceTo(focus)>eye.squaredDistanceTo(focus))eye=alt;
  }
  // Damp shot changes in game time, independent of the render frame rate.
  if(s.lastFrame>=0&&t>=s.lastFrame){
   double blend=1-exp(-(t-s.lastFrame)*.55);
   focus=s.lastAim.lerp(focus,blend);
   eye=clear(s.player,focus,s.lastEye.lerp(eye,blend));
  }
  s.lastFrame=t;s.lastEye=eye;s.lastAim=focus;
  var ray=focus.subtract(eye);
  return new Shot(eye,(float)toDegrees(atan2(-ray.x,ray.z)),(float)-toDegrees(atan2(ray.y,ray.horizontalLength())));
 }
 public static void overlay(net.minecraft.client.gui.DrawContext d){
  if(OpenShrine.local()){OpenShrine.overlay(d);return;}
  if(FlowFX.local()!=null){FlowFX.overlay(d);return;}
  Scene s=local();if(s==null)return;
  int width=d.getScaledWindowWidth(),height=d.getScaledWindowHeight();
  double t=s.time,power=smooth((t-Finish.WIND)/18.)*(1-smooth((t-Finish.LAUNCH)/12.));
  if(power>0){
   d.fill(0,0,width,height,((int)(power*43)<<24)|0xb80016);
   var buf=d.getVertexConsumers().getBuffer(net.minecraft.client.render.RenderLayer.getGui());
   var matrix=d.getMatrices().peek();
   for(int i=0;i<85;i++){
    double a=i*2.39996323,offset=(1+sin(i*11+t*.41))*.09;
    double length=(.49+.35*offset+.21*abs(sin(i*6.1+t*.29)))*power;
    double dx=cos(a)*width*.79,dy=sin(a)*height*.79;
    double k=(2.1+1.7*cos(i*17))*(.6+power);
    int rgb=i%5==0?0xffcad5:i%2==0?0xff0028:0x08010e;
    int outer=((int)(power*209)<<24)|rgb;
    float x=width*.5f,y=height*.5f;
    buf.vertex(matrix,(float)(x+dx-sin(a)*k), (float)(y+dy+cos(a)*k),0).color(outer);
    buf.vertex(matrix,(float)(x+dx*(1-length)),(float)(y+dy*(1-length)),0).color((int)(power*43)<<24|rgb);
    buf.vertex(matrix,(float)(x+dx+sin(a)*k),(float)(y+dy-cos(a)*k),0).color(outer);
    buf.vertex(matrix,(float)(x+dx*1.1),(float)(y+dy*1.1),0).color(outer);
   }
   d.draw();
  }
  double flash=max(0,max(1-abs(t-Finish.CONTACT)/2,1-abs(t-Finish.LAUNCH)/2));
  if(flash>0)d.fill(0,0,width,height,((int)(flash*197)<<24)|0xffeeee);
  int border=max(1,height/12);
  d.fill(0,0,width,border,0xff030106);d.fill(0,height-border,width,height,0xff030106);
  if(t>=Finish.CONTACT&&s.streak>0)Client.label(d,BlackFlash.series(s.streak),width/2,height-(border+8)/2,0xff3047);
 }
}
