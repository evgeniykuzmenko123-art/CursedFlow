package ce;
import java.util.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.*;
import static java.lang.Math.*;
import static ce.Orbs.*;

final class ShrineFX {
 static final class Trace{
  Limitless.Pulse p;int age,life;
  Trace(Limitless.Pulse packet){p=packet;life=p.id()==13&&p.stage()>0?3:p.id()==15&&p.stage()==3?4:p.stage()==0?4:p.id()==15&&p.stage()==2?13:p.id()==16?23:p.id()==15?4:8;}
 }
 static final ArrayDeque<Trace> live=new ArrayDeque<>();
 static void receive(Limitless.Pulse p){
  if(live.size()>=160)live.removeFirst();
  live.addLast(new Trace(p));
 }
 static void tick(){live.removeIf(t->++t.age>=t.life);}
 static final Vec3d Y=new Vec3d(0,1,0);
 static void edge(VertexConsumer b,MatrixStack.Entry m,Vec3d at,Vec3d axis,Vec3d bend,double size,double f){
  Vec3d prev=axis.multiply(-size).add(bend.multiply(size*.58));
  for(int i=1;i<=24;i++){
   double k=i/12.-1,w=(1-k*k)*size*.047;
   var next=axis.multiply(size*k).add(bend.multiply(size*.58*k*k));
   ribbon(b,m,at,prev,next,w*3.6,0x690018,.38*f);
   ribbon(b,m,at,prev,next,w*1.8,0xff002c,.88*f);
   ribbon(b,m,at,prev,next,w*.56,0xfff4da,f);
   var echo=at.add(bend.multiply(size*(.055+.11*(1-k*k))));
   ribbon(b,m,echo,prev,next,w*.3,0xff4052,.82*f);
   prev=next;
  }
 }
 static void arrow(VertexConsumer b,MatrixStack.Entry m,Vec3d at,Vec3d x,Vec3d y,Vec3d z,double q,double f,double t){
  double size=.78+q*1.22;
  var tip=z.multiply(.45*size);var tail=z.multiply(-1.28*size);
  ribbon(b,m,at,tail,tip,.115*size,0xff4210,.75*f);
  ribbon(b,m,at,tail,tip,.037*size,0xfff6b7,f);
  for(int i=0;i<8;i++){
   var a=VoidFX.radial(x,y,i*PI/4+t,.32*size);
   var spike=a.add(z.multiply(-.25*size));
   ribbon(b,m,at,tip,spike,.063*size,0xff750b,f);
   ribbon(b,m,at,tip,spike,.024*size,0xfffdb8,f);
   ribbon(b,m,at,spike,z.multiply(-.03*size),.041*size,0xffb512,f);
   ribbon(b,m,at,tail.add(a.multiply(.7)),tail.add(z.multiply(.44*size)),.06*size,0xff690a,f);
   ribbon(b,m,at,spike,tail.add(a.multiply(.4)),.026*size,0xffad11,.63*f);
  }
 }
 static void column(VertexConsumer b,MatrixStack.Entry m,Vec3d at,double r,double height,double time,double f){
  double rise=min(1,time*.18);
  for(int i=0;i<42;i++){
   double a=i*2.4+time*.066,s=.48+.5*abs(sin(i*43.1)),h=height*rise*(.73+.26*sin(i*1.62+time*.24));
   Vec3d prev=VoidFX.radial(new Vec3d(1,0,0),new Vec3d(0,0,1),a,r*s);
   for(int j=1;j<=11;j++){
    double k=j/11.,angle=a+k*2.6+.18*sin(k*8+time*.31+i),radius=r*s*(1-.5*k+.12*sin(k*14-time*.23));
    var next=new Vec3d(cos(angle)*radius,k*h,sin(angle)*radius);
    double w=r*.137*(1-k*.84);
    ribbon(b,m,at,prev,next,w*1.7,0xff3206,.42*f);
    ribbon(b,m,at,prev,next,w,i%3==0?0xfff190:0xff9a11,.88*f);
    prev=next;
   }
   double u=(time*.033+i*.71)%1;
   var spark=new Vec3d(cos(a)*r*(1+u*.36),u*height*rise,sin(a)*r*(1+u*.36));
   ribbon(b,m,at,spark,spark.add(0,.48,0),.033,0xffef99,f);
  }
 }
 static void draw(VertexConsumer b,MatrixStack.Entry m,Vec3d camera,float partial){
  for(var t:live){
   var p=t.p;var at=p.pos().subtract(camera);
   double u=min(1,(t.age+partial)/t.life),fade=1-u,q=p.rank()/100.;
   var z=p.aim().normalize();
   if(z.lengthSquared()<.1)z=at.normalize();
   Vec3d x=z.crossProduct(Y).normalize();
   if(x.lengthSquared()<.1)x=new Vec3d(1,0,0);
   Vec3d y=x.crossProduct(z);
   int fire=p.id()==15?0xff8422:0xff143c;
   if(p.id()==13&&p.stage()>0){
    double angle=(p.stage()-2)*.77+.12;
    var dir=VoidFX.radial(x,y,angle,1);
    edge(b,m,at.add(z.multiply(.92*partial)),dir,z.multiply(-1).add(VoidFX.radial(x,y,angle+PI/2,.34)),.86+.12*q,fade);
   }else if(p.id()==15&&p.stage()==3){
    column(b,m,at,p.aim().x,p.aim().y,p.aim().z+t.age+partial,min(1,fade*2));
   }else if(p.id()==18&&p.stage()>=3){
    boolean heal=p.stage()==4;
    for(int i=0;i<20;i++){
     var v=VoidFX.unit(i*.1-.95,i*2.4);
     double dist=heal?.78*(1-u):u*1.5;
     ribbon(b,m,at,v.multiply(dist),v.multiply(dist+.15),.027,heal?0x83ffce:0xff1b36,fade);
    }
   }else if(p.stage()==0){
    if(p.id()==15){
     var axis=z.multiply(.58).subtract(x.multiply(.79)).add(y.multiply(.19)).normalize();
     var side=axis.crossProduct(y).normalize();
     arrow(b,m,at.add(z.multiply(.45+q)).add(x.multiply(-.32)).add(y.multiply(-.16)),side,side.crossProduct(axis),axis,q,fade,u*.3);
    }
    double r=p.id()==17?1.14:.28+.5*q;
    if(p.id()==17){x=new Vec3d(1,0,0);y=new Vec3d(0,0,1);}
    for(int j=0;j<3;j++){
     double a=q*7+u*1.2+j*PI*2/3;
     var prev=VoidFX.radial(x,y,a,r);
     for(int i=1;i<=14;i++){
      var next=VoidFX.radial(x,y,a+i*.105,r).add(0,p.id()==17?-.91+.23*j:0,0);
      if(i>1)ribbon(b,m,at,prev,next,.017+i*.001,fire,fade*.95);
      prev=next;
     }
    }
   }else if(p.id()==15){
    if(p.stage()==1){
     arrow(b,m,at.add(z.multiply(partial)),x,y,z,q,fade,u);
    }else for(int i=0;i<95;i++){
     var dir=VoidFX.unit(2*(i+.5)/95-1,i*2.4);
     double r=p.aim().length()*(1-fade*fade);
     ribbon(b,m,at,dir.multiply(r*.54),dir.multiply(r),.075,i%3==0?0xffed93:fire,fade);
    }
   }else if(p.id()==16){
    double r=p.aim().length()*min(1,4*u);
    for(int i=0;i<20;i++){
     var a=VoidFX.unit(0,i*PI/10).multiply(r);
     var v=VoidFX.unit(0,(i+1)*PI/10).multiply(r);
     ribbon(b,m,at,Vec3d.ZERO,a,.033,0xffd19c,fade);
     for(int h=1;h<=5;h++)ribbon(b,m,at,a.multiply(h*.2),v.multiply(h*.2),.025,fire,fade);
    }
   }else if(p.id()==14||p.id()==18){
    for(int i=0;i<(p.id()==14?7:2);i++){
     double a=i*1.41+.6+.25*sin(p.pos().x);
     var dir=VoidFX.radial(x,y,a,1);
     var o=at.add(z.multiply(-.45)).add(0,(i-1)*.12,0);
     edge(b,m,o,dir,VoidFX.radial(x,y,a+PI/2,.38),(.66+q*.5)*(.6+.68*sqrt(u)),fade);
    }
   }else{
    boolean world=p.id()==17;
    double len=p.aim().length();
    for(int i=-1;i<=1;i++){
     var finish=p.aim().add(x.multiply(i*(world?.42:q*min(5,len*.37))));
     ribbon(b,m,at,Vec3d.ZERO,finish,world?.093:.044,fire,fade);
     ribbon(b,m,at,Vec3d.ZERO,finish,.019,0xffe7d9,fade);
    }
    var center=at.add(p.aim().multiply(min(1,u*1.45)));
    for(int i=-14;i<14;i++){
     double a=i/14.,v=a+1/14.;
     double size=world?3:.92+q*4;
     var dir=x.add(y.multiply(world?.56:.17)).multiply(size);
     var start=dir.multiply(a).add(z.multiply(-a*a*1.2));
     var end=dir.multiply(v).add(z.multiply(-v*v*1.2));
     ribbon(b,m,center,start,end,.17*(1-a*a),fire,fade);
     ribbon(b,m,center,start,end,.045*(1-a*a),0xffefe1,1);
    }
   }
  }
 }
 // Local coordinates, with the open jaws facing the caster.
 record Block(double x,double y,double z,double w,double h,double d,int rgb){}
 static final List<Block> model=new ArrayList<>();
 static void box(double x,double y,double z,double w,double h,double depth,int rgb){model.add(new Block(x,y,z,w,h,depth,rgb));}
 static {
  int wood=0x721527,black=0x230d1c,gold=0xe78238,ivory=0xffdbbe;
  for(int i=0;i<4;i++)box(0,.13+i*.24,0,10-i*.7,.26,5-i*.42,i%2==0?black:wood);
  box(0,2.8,.2,6.8,4,2,0x250309);
  box(0,2.65,-.92,4.8,3.3,.3,0x150309);
  box(0,1.59,-1.1,4.6,.84,.18,0xb50627);
  for(int side:new int[]{-1,1}){
   for(int i=0;i<3;i++){
    double x=side*(2.62+i*.46);
    box(x,2.9,-1.24,.36,4,.62,i==0?0xb52c2a:wood);
    for(int j=0;j<2;j++)box(x,1.16+j*3.29,-1.24,.46,.19,.78,gold);
   }
   for(int i=0;i<6;i++){
    double x=side*(.205+.395*i),arc=i*i*.018;
    box(x,3.87-arc,-1.45,.36,.53+(i==5?.62:0),.49,ivory);
    box(x,1.43+arc*.48,-1.45,.35,.48,.42,ivory);
    box(x,4.23-arc,-1.34,.42,.26,.54,wood);
   }
   for(int i=0;i<6;i++){
    box(side*4.27,1.39+i*.57,-.4,.13,.59,.16,black);
    box(side*(4.27+i*.15),2.1+i*.19,-.42,.2,.23,.15,wood);
   }
   box(side*4.27,2.79,-.62,.52,.82,.45,0xffb358);
   for(int j=0;j<2;j++)box(side*4.27,2.34+j*.9,-.62,.69,.12,.55,black);
   for(int layer=0;layer<2;layer++){
    for(int i=0;i<22;i++){
     double x=(i+.5)*(layer==0?.24:.176),y=4.9+layer*1.21+(layer==0?.42:2.65)*(1-i/22.)+pow(i/22.,6)*.93;
     box(side*x,y,0,.29,.54,4.6-layer*.8,black);
     box(side*x,y-.27,-2.34+layer*.4,.28,.16,.24,i%4==0?0xffaf47:gold);
     box(side*x,y+.19,-2.31+layer*.4,.25,.12,.23,wood);
     if(layer==1&&y>5.6)box(side*x,(y+5.3)*.5,.2,.195,y-5.3,2.7,i%2==0?wood:0x4e0915);
    }
   }
   for(int i=0;i<5;i++)for(int j=0;j<8;j++){
    double k=j/8.;
    box(side*(.57+i*.79+k*.62),8.24-i*.53+k*k*1.12,-.77,.36-.24*k,.31,.42,0x351226);
   }
  }
  box(0,9.03,0,.17,1.35,.17,gold);box(0,9.8,0,.34,.32,.34,0xffc57a);
  box(0,4.57,-1.7,8.35,.38,.4,wood);
  for(int i=-8;i<=8;i++)box(i*.46,4.58,-1.95,.14,.14,.1,gold);
 }
 static final int[] sides={0,1,3,2,4,6,7,5,0,2,6,4,1,5,7,3,0,4,5,1,2,3,7,6};
 static void temple(VertexConsumer b,MatrixStack.Entry m,Vec3d at,Vec3d z,double t){
  Vec3d x=z.crossProduct(Y).normalize();
  Vec3d origin=at.add(z.multiply(10.8)).add(0,-1-9*(1-Scene.smooth((t-4)/19)),0);
  for(var part:model){
   var mid=origin.add(x.multiply(part.x*.78)).add(z.multiply(part.z*.78)).add(0,part.y*.78,0);
   for(int face=0;face<6;face++){
    int col=face==0?part.rgb|0xff000000:Glyph.mix(part.rgb,0x190010,face==5?8:face==4?65:35);
    for(int i=0;i<4;i++){
     int c=sides[face*4+i];
     double u=(c%2-.5)*part.w*.78,v=((c>>1)%2-.5)*part.h*.78,w=((c>>2)-.5)*part.d*.78;
     b.vertex(m,(float)(mid.x+u*x.x+w*z.x),(float)(mid.y+v),(float)(mid.z+u*x.z+w*z.z)).color(col).texture(.5f,.5f).overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(15728880).normal(m,0,1,0);
    }
   }
  }
  for(int i=0;i<100;i++){
   double a=i*2.4+.017*t,h=((t*.13+i*7.13)%11);
   var p=VoidFX.unit(0,a).multiply(2+i%12).add(0,h-1,0);
   ribbon(b,m,at,p,p.add(.025,.16,0),.018,i%2==0?0xffbf54:0xea2439,.94);
  }
 }
}
