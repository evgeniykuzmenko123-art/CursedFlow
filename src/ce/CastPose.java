package ce;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.RotationAxis;
public class CastPose {
 public static float progress(CE.Msg m){
  if(m==null)return 0;
  int id=m.bits()>>10&7;
  return id<3?0:Math.min(1,((m.bits()>>14)&255)/(float)Limitless.windup(id));
 }
 record Clip(int id,long start){}
 static final java.util.Map<Integer,Clip> clips=new java.util.HashMap<>();
 static void receive(CE.Msg msg){
  var w=Client.mc().world;if(w==null)return;
  if(msg.color()==0)clips.remove(msg.entity());
  else clips.put(msg.entity(),new Clip(msg.color(),w.getTime()-msg.energy()));
 }
 static float ease(float x){x=Math.clamp(x,0,1);return x*x*(3-2*x);}
 static float mix(float a,float b,float k){return a+(b-a)*k;}
 static float wave(float t){return (float)Math.sin(t);}
 static void arm(net.minecraft.client.model.ModelPart a,float pitch,float yaw,float roll,float side,float turn,float k){
  a.pitch=mix(a.pitch,pitch,k);a.yaw=mix(a.yaw,yaw,k);a.roll=mix(a.roll,roll,k);
  a.pivotX=mix(a.pivotX,(float)(side*5*Math.cos(turn)),k);
  a.pivotZ=mix(a.pivotZ,-side*5*wave(turn),k);
 }
 public static void arms(PlayerEntityModel<?> m,LivingEntity p,float animation){
  if(Scene.pose(m,p)||!p.isAlive()||p.isFallFlying()||p.isSwimming())return;
  Clip clip=clips.get(p.getId());if(clip==null)return;
  float t=Math.max(0,p.getWorld().getTime()-clip.start+Math.clamp(animation-p.age,0,1));
  float k=ease(t/6),a=-1,b=.14f,c=.12f,d=-.42f,e=-.15f,f=-.12f,turn=0,lean=0,stance=.1f;
  float aim=m.head.pitch*.78f,look=m.head.yaw*.65f,breath=.05f*wave(t*.27f);
  float snap=ease(t/4),draw=ease(t/30),spread=ease(t/12),strike=wave(3.14159f*snap);
  switch(clip.id){
   case 1 -> {float burst=ease((t-7)/5);k*=1-ease((t-14)/7);a=d=-1.4f+burst*.96f;b=-.67f+burst*1.1f;e=-b;c=.4f+burst*.59f;f=-c;lean=.22f-.31f*burst;stance=.24f;}
   case 2,14 -> {a=clip.id==14?-1.17f:-.88f;b=-.38f;c=.33f;d=-1.32f+aim;e=.36f;turn=.48f;lean=.13f;stance=.2f;}
   case 3 -> {a=-1.68f+aim+.52f*draw;b=.34f-.84f*draw;c=.52f;d=-.74f;e=.49f;turn=.47f*draw;lean=-.12f*draw;}
   case 4 -> {a=-1.6f+aim;b=.55f;c=.18f;d=-1.25f;e=.57f;turn=-.58f;stance=.21f;}
   case 5 -> {float join=ease((t-10)/24);a=d=-1.56f+aim-.24f*wave(join*3.14f);b=.96f-1.3f*join;e=-b;c=.24f;f=-c;lean=-.14f*join;stance=.23f;}
   case 6 -> {k*=1-ease((t-15)/9);a=-2.37f+.79f*spread;b=-.45f+.68f*spread;d=-.65f;turn=-.3f*spread;}
   case 7 -> {a=d=.31f+breath;c=.53f;f=-c;lean=.25f;stance=.14f;}
   case 8 -> {k*=1-ease((t-17)/9);a=-1.17f;b=-.79f;c=.08f;d=-1.04f;e=.72f;lean=.18f;}
   case 13 -> {a=-1.75f-.53f*draw;b=1.07f;c=.4f;turn=.66f;d=-1.32f;e=.33f;stance=.23f;}
   case 15 -> {a=-1.6f+aim;b=-.52f+1.83f*draw;c=.24f;d=-1.59f+aim;e=.21f;turn=.64f*draw;lean=-.1f*draw;stance=.24f;}
   case 16 -> {float drop=ease((t-5)/5);k=ease(t/4)*(1-ease((t-14)/7));a=-2.52f+2.08f*drop;b=-.27f;d=.67f*drop;f=-.64f;lean=.82f*drop;turn=-.42f*drop;stance=.32f;}
   case 17 -> {float seal=ease((t-14)/12),wind=ease((t-43)/19);a=-1.08f-.88f*seal-.39f*wind;d=-1.12f-.87f*seal+.63f*wind;b=.67f-1.02f*seal+1.55f*wind;e=-.65f+seal;c=.22f;f=-c;turn=.78f*wind;stance=.22f;lean=.15f*seal;}
   case 22,34 -> {k=1-ease((t-5)/ (clip.id==22?7:10));a=-1.61f+aim;b=-.18f;c=.08f;d=clip.id==34?-1.52f:.42f;e=.28f;turn=-.32f;lean=.28f;stance=.21f;}
   case 23,24,25 -> {k=1-ease((t-7)/9);a=-1.54f+aim-.27f*strike;b=clip.id==23?-.45f+.72f*snap:.44f-.58f*snap;turn=clip.id==23?.42f-.8f*snap:-.48f;lean=clip.id==24?-.27f:.23f;d=.24f;if(clip.id==25){d=a;b=-.34f+.64f*snap;e=-b;turn=0;lean=-.21f;}stance=.2f;}
   case 33,38,37 -> {float dir=clip.id==38?-1:1;float sweep=ease(t/(clip.id==37?7:5));k=1-ease((t-6)/(clip.id==37?13:5));a=-2.18f+1.18f*sweep+aim;b=dir*(1.12f-2.25f*sweep);c=.23f;turn=dir*(.57f-1.12f*sweep);lean=.27f*sweep;d=.31f;f=-.54f;stance=.22f;}
   case 35 -> {k=1-ease((t-7)/9);a=-1.55f+1.95f*snap;b=1.26f-.58f*snap;c=.58f;d=-1.58f+aim;e=.21f;turn=.64f;lean=-.17f;stance=.23f;}
   default -> {return;}
  }
  if(k<=0)return;
  float hand=p.getMainArm()==Arm.RIGHT?1:-1;
  turn*=hand;
  var main=hand>0?m.rightArm:m.leftArm;var other=hand>0?m.leftArm:m.rightArm;
  arm(main,a+breath,b*hand+look,c*hand,-hand,turn,k);
  arm(other,d+breath,e*hand+look,f*hand,hand,turn,k);
  m.body.yaw=mix(m.body.yaw,turn,k);m.body.pitch+=lean*k;
  m.rightLeg.roll+=stance*k;m.leftLeg.roll-=stance*k;
  m.rightLeg.pitch+=turn*.36f*k;m.leftLeg.pitch-=turn*.36f*k;
  m.rightPants.copyTransform(m.rightLeg);m.leftPants.copyTransform(m.leftLeg);
  m.rightSleeve.copyTransform(m.rightArm);m.leftSleeve.copyTransform(m.leftArm);m.jacket.copyTransform(m.body);
 }
 public static void first(MatrixStack s,Arm arm){
  var m=Client.self();float p=progress(m);if(p<=0)return;
  float k=(float)Math.sin(Math.min(p*2,1)*1.57);
  s.translate((arm==Arm.RIGHT?-1:1)*k*.12,.11*k,-.12*p);
  s.multiply(RotationAxis.POSITIVE_X.rotationDegrees(8*k));
 }
}
