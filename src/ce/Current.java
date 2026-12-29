package ce;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;

final class Current {
 interface Stroke {void draw(Vec3d a,Vec3d b,double width,int rgb,double alpha);}
 static void vortex(Stroke ink,double r,double reach,double t,double fade){
  for(int k=0;k<12;k++){
   Vec3d prev=null;
   for(int i=0;i<=30;i++){
    double u=i/30.,a=k*2.39996+t*.17+4.1*u,dist=r*.91+(reach-r*.91)*pow(1-u,1.55);
    double tilt=.3+.85*sin(1.77*k+t*.06);
    Vec3d v=new Vec3d(cos(a),sin(tilt)*sin(a),cos(tilt)*sin(a)).multiply(dist);
    if(prev!=null){
     double w=reach*(.002+.016*u)*sin(PI*(i-.5)/30);
     int c=k%3==0?0x8cfcff:0x2685ff;
     ink.draw(prev,v,w*2.6,0x1b45fe,fade*.21);
     ink.draw(prev,v,w,c,fade*(.35+.6*u));
    }
    prev=v;
   }
  }
 }
 static void blast(Stroke ink,double reach,double t){
  double f=min(1,t/11.),fade=1-f*f;
  for(int k=0;k<3;k++){
   double u=max(0,(f-k*.105)/(1-k*.105)),radius=reach*(1-pow(1-u,3));
   if(radius<.02)continue;
   Vec3d prev=null;
   for(int i=0;i<=96;i++){
    double a=i*PI/48+k*.8+f*.7,tilt=k*1.04+.22;
    double jitter=.025*sin(13*a+k*9)+.012*cos(a*23);
    var v=new Vec3d(cos(a),sin(a)*sin(tilt),sin(a)*cos(tilt)).multiply(radius*(.966+jitter));
    double pulse=.5+.5*sin(a*5+f*6);
    if(prev!=null&&pulse>.14){
     double w=reach*.023*fade*pulse;
     ink.draw(prev,v,w*3,0xff082b,.35*fade);
     ink.draw(prev,v,w,0xffb19a,.94*fade);
    }
    prev=v;
   }
  }
  for(int i=0;i<46;i++){
   double y=1-2*(i+.5)/46,a=i*2.39996,h=sqrt(1-y*y);
   var v=new Vec3d(h*cos(a),y,h*sin(a)).multiply(reach*(.77+.23*sin(i*8))*(1-pow(1-f,4)));
   var tail=v.multiply(.15+.85*f);
   ink.draw(tail,v,.026*reach*fade,0xff0a25,.6*fade);
   ink.draw(tail,v,.008*reach*fade,0xffefbc,fade);
  }
 }
}
