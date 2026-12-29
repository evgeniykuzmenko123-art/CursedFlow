package ce; import hooks.Legs;
import java.util.*;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
public final class Limbs{
 static final Deque<List<Runnable>> hidden=new ArrayDeque<>();
 static final Map<Long,Long> starts=new HashMap<>();
 static void change(int id,int mask,int cut){
  long now=net.minecraft.util.Util.getMeasuringTimeMs();
  starts.entrySet().removeIf(e->now-e.getValue()>800||e.getKey()/4==id&&(mask&(1<<(e.getKey()%4)))==0);
  if(cut>0)starts.put(id*4L+cut-1,now);
 }
 public static void apply(int id,EntityModel<?> model){
  var parts=new ArrayList<Runnable>();hidden.push(parts);
  int m=ce.Client.injuries.getOrDefault(id,0);if(m==0)return;
  ModelPart[] limbs=new ModelPart[4];
  if(model instanceof BipedEntityModel<?> a)limbs=new ModelPart[]{a.rightArm,a.leftArm,a.rightLeg,a.leftLeg};
  else if(model instanceof Legs a)limbs=new ModelPart[]{a.ce$rf(),a.ce$lf(),a.ce$rh(),a.ce$lh()};
  else if(model instanceof SinglePartEntityModel<?> a){
   var root=a.getPart();
   String[] names={"right_front_leg","left_front_leg","right_hind_leg","left_hind_leg"};
   for(int i=0;i<4;i++)if(root.hasChild(names[i]))limbs[i]=root.getChild(names[i]);
  }
  for(int i=0;i<4;i++)if((m&(1<<i))!=0&&limbs[i]!=null&&limbs[i].visible){
   var a=limbs[i];
   float t=(net.minecraft.util.Util.getMeasuringTimeMs()-starts.getOrDefault(id*4L+i,-10000L))/690f;
   if(t>=1){parts.add(()->a.visible=true);a.visible=false;continue;}
   float x=a.pivotX,y=a.pivotY,r=a.roll,p=a.pitch,sx=a.xScale,sy=a.yScale,sz=a.zScale;
   parts.add(()->{a.pivotX=x;a.pivotY=y;a.roll=r;a.pitch=p;a.xScale=sx;a.yScale=sy;a.zScale=sz;});
   float side=i%2==0?-1:1;
   a.pivotX+=side*17*t;a.pivotY+=((i<2?42:32)*t-20)*t;
   a.roll+=side*t*4.6f;a.pitch+=t*2;
   float scale=Math.min(1,(1-t)*3);a.xScale*=scale;a.yScale*=scale;a.zScale*=scale;
  }
 }
 public static void restore(){if(!hidden.isEmpty())for(var part:hidden.pop())part.run();}
}
