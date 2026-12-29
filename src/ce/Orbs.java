package ce;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;

final class Orbs {
 static final ArrayDeque<Arc> flashes=new ArrayDeque<>();
 static final class Arc{
  final Vec3d pos;int age;
  Arc(Vec3d pos){this.pos=pos;}
 }
 static void flash(Vec3d pos){
  if(flashes.size()>=12)flashes.removeFirst();
  flashes.addLast(new Arc(pos));
 }
 static final Map<Integer,Orbs> live=new HashMap<>();
 static final Identifier WHITE=Identifier.of("ce","textures/shell.png");
 Limitless.Pulse p;
 Vec3d last;
 int stale;
 static void accept(Limitless.Pulse next){
  if(next.stage()>2)return;
  var ball=live.computeIfAbsent(next.owner(),id->new Orbs());
  ball.last=ball.p!=null&&ball.p.id()==next.id()&&ball.p.stage()==next.stage()&&next.pos().squaredDistanceTo(ball.p.pos())<9?ball.p.pos():next.pos();
  ball.p=next;ball.stale=0;
 }
 static void tick(){ShrineFX.tick();VoidFX.tick();flashes.removeIf(a->++a.age>9);live.values().removeIf(v->++v.stale>(v.p.stage()==2?11:4));}
 static void draw(WorldRenderContext ctx){
  if(ctx.matrixStack()==null||ctx.consumers()==null||(live.isEmpty()&&flashes.isEmpty()&&Scene.scenes.isEmpty()&&VoidFX.fields.isEmpty()&&FlowFX.clips.isEmpty()&&FlowFX.cuts.isEmpty()&&ShrineFX.live.isEmpty()))return;
  var mat=ctx.matrixStack().peek();
  var verts=ctx.consumers().getBuffer(RenderLayer.getEntityTranslucentEmissiveNoOutline(WHITE));
  ShrineFX.draw(verts,mat,ctx.camera().getPos(),ctx.tickCounter().getTickDelta(false));
  FlowFX.draw(verts,mat,ctx.camera().getPos(),ctx.tickCounter().getTickDelta(false));
  VoidFX.draw(verts,mat,ctx.camera().getPos(),ctx.tickCounter().getTickDelta(false));
  Scene.effects(verts,mat,ctx.camera().getPos());
  for(var arc:flashes){
   var origin=arc.pos.subtract(ctx.camera().getPos());
   BlackFlash.arcs((a,b,w,c,alpha)->ribbon(verts,mat,origin,a,b,w,c,alpha),arc.age+ctx.tickCounter().getTickDelta(false));
  }
  for(var orb:live.values()){
   var p=orb.p;int id=p.id(),rank=p.rank()&7,color=Charge.color(id);
   float frac=ctx.tickCounter().getTickDelta(false);
   var at=orb.last.lerp(p.pos(),frac).subtract(ctx.camera().getPos());
   double boost=(p.rank()>>3)/60.,time=p.age()+frac;
   if(p.stage()==0){
    double prep=min(1,time/Charge.base(id));
    if(id==5&&prep<.8){
     var side=p.aim().crossProduct(new Vec3d(0,1,0)).normalize();
     if(side.lengthSquared()<.1)side=new Vec3d(1,0,0);
     var delta=side.multiply(cos(prep*4.5)).add(side.crossProduct(p.aim()).multiply(sin(prep*4.5)*.62)).multiply(1.05*(1-pow(prep/.8,2)));
     sphere(verts,mat,at.add(delta),.16+prep*.24,Flux.BLUE,1,time);
     sphere(verts,mat,at.subtract(delta),.16+prep*.24,Flux.RED,1,time);
    }else sphere(verts,mat,at,Charge.forming(id,boost,prep),color,1,time);
    continue;
   }
   double terrain=Terrain.radius(id,rank,boost);
   double area=Limitless.radius(id,rank)*(1+.35*boost);
   Current.Stroke ink=(a,b,w,c,alpha)->ribbon(verts,mat,at,a,b,w,c,alpha);
   if(p.stage()==2){
    double age=orb.stale+frac,fade=max(0,1-age/11.);
    if(id==4){
     Current.blast(ink,area,age);
     if(age<4)sphere(verts,mat,at,terrain*(.1+.19*age),0xff5927,1-age/4,age);
    }else if(id==3){
     Current.vortex(ink,terrain*fade,area*fade,30+age*2,fade);
     sphere(verts,mat,at,terrain*fade,color,fade,time+age);
    }else sphere(verts,mat,at,terrain,color,fade,time+age);
   }else if(id==3){
    Current.vortex(ink,terrain,area,time,1);
    sphere(verts,mat,at,terrain,color,1,time);
   }else{
    double r=Charge.orb(id,boost);
    if(id==5&&r<.15){
     Vec3d tail=p.aim().normalize().multiply(-1.45);
     Vec3d axis=tail.normalize(),right=axis.crossProduct(new Vec3d(0,1,0)).normalize(),up=axis.crossProduct(right);
     double halo=.09+at.length()*.034;
     for(int h=0;h<2;h++){
      Vec3d prev=null;
      for(int j=0;j<=24;j++){
       double q=j/24.,a=q*4.8+time*.46+h*PI;
       Vec3d next=tail.multiply(q).add(right.multiply(halo*cos(a)*(1+q*.5))).add(up.multiply(halo*sin(a)*(1+q*.5)));
       if(prev!=null)ribbon(verts,mat,at,prev,next,halo*.105*(1-q),h==0?0xca72ff:0x8312ff,.92);
       prev=next;
      }
     }
     for(int j=0;j<9;j++){
      double k=1-j/10.;
      ribbon(verts,mat,at,tail.multiply(j/9.),tail.multiply((j+1)/9.),.052*k,0x8b28ff,.65*k);
      ribbon(verts,mat,at,tail.multiply(j/9.),tail.multiply((j+1)/9.),.017*k,0xf6baff,k);
     }
    }
    sphere(verts,mat,at,r,color,1,time);
   }
  }
 }
 static void ribbon(VertexConsumer buf,MatrixStack.Entry mat,Vec3d at,Vec3d a,Vec3d b,double w,int rgb,double alpha){
  if(w<.0001||alpha<.11)return;
  Vec3d side=b.subtract(a).crossProduct(at.add(a)).normalize().multiply(w);
  int col=((int)(alpha*255)<<24)|(rgb&0xffffff);
  point(buf,mat,at,a.add(side),1,col);point(buf,mat,at,b.add(side),1,col);
  point(buf,mat,at,b.subtract(side),1,col);point(buf,mat,at,a.subtract(side),1,col);
 }
 static void sphere(VertexConsumer buf,MatrixStack.Entry mat,Vec3d at,double physical,int color,double opacity,double time){
  double distance=at.length();
  double radius=color==Flux.PURPLE&&physical>0?max(physical,min(1.1,.084+distance*.029)):physical;
  if(radius<=0||opacity<.11||distance<=radius*1.001)return;
  int id=color==Flux.BLUE?3:color==Flux.PURPLE?5:4;
  Vec3d front=at.multiply(-1/distance);
  Vec3d right=(abs(front.y)>.995?new Vec3d(1,0,0):new Vec3d(0,1,0)).crossProduct(front).normalize();
  Vec3d up=front.crossProduct(right);
  double near=radius/distance,limit=acos(near),scale=sin(limit);
  boolean small=near<.013;
  int n=small?24:64,m=small?9:22;
  Vec3d[] prev=new Vec3d[n+1],next=new Vec3d[n+1];
  int[] before=new int[n+1],after=new int[n+1];
  for(int j=0;j<=m+4;j++){
   double theta=limit*min(j,m)/m;
   double d=j>m?1+.031*(j-m)*(j-m):sin(theta)/scale;
   double depth=j>m?near:cos(theta);
   int alpha=(int)(opacity*(j>m?154*exp(-6*(d-1)):id==5?255:248));
   for(int i=0;i<=n;i++){
    double a=2*PI*i/n;
    next[i]=right.multiply(cos(a)*scale*d).add(up.multiply(sin(a)*scale*d)).add(front.multiply(depth));
    after[i]=alpha<<24|(j>m?Plasma.glow(id):id==5&&physical<.2&&d<.43?0xffe9ff:Plasma.shade(id,d,a,time));
    if(j==0||i==0)continue;
    point(buf,mat,at,prev[i-1],radius,before[i-1]);point(buf,mat,at,next[i-1],radius,after[i-1]);
    point(buf,mat,at,next[i],radius,after[i]);point(buf,mat,at,prev[i],radius,before[i]);
   }
   var swap=prev;prev=next;next=swap;
   var tmp=before;before=after;after=tmp;
  }
  if(near>.84)return;
  Plasma.draw((x,y,z,u,v,w,width,rgb,alpha)->{
   Vec3d a=right.multiply(x).add(up.multiply(y)).add(front.multiply(z)).multiply(radius);
   Vec3d b=right.multiply(u).add(up.multiply(v)).add(front.multiply(w)).multiply(radius);
   ribbon(buf,mat,at,a,b,width*radius,rgb,opacity*alpha);
  },id,time);
 }
 static void point(VertexConsumer buf,MatrixStack.Entry mat,Vec3d at,Vec3d v,double r,int color){
  buf.vertex(mat,(float)(at.x+v.x*r),(float)(at.y+v.y*r),(float)(at.z+v.z*r)).color(color).texture(.5f,.5f).overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(mat,(float)v.x,(float)v.y,(float)v.z);
 }
}
