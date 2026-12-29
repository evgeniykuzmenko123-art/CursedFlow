package ce;
import static java.lang.Math.*;
public final class Flux {
 public static final int BLUE=0x157bff,RED=0xff193f,PURPLE=0xb237ff;
 public interface Point{void put(double x,double y,double z,double size,int color);}
 static void core(Point g,double x,double y,double z,double r,int c,double t){
  g.put(x,y,z,r*1.55,c);
  for(int i=0;i<17;i++){
   double a=i*2.39996+t*.15,b=(i-8)/8.,v=sqrt(1-b*b)*.67*r;
   g.put(x+cos(a)*v,y+b*.67*r,z+sin(a)*v,r*.38,i%4==0?Glyph.mix(c,0xffffff,56):c);
  }
  g.put(x,y,z-r*.38,r*.59,0xfbfaff);
 }
 static void ring(Point g,double x,double y,double r,double t,double tilt,int c,int n,double size){
  for(int k=0;k<n;k++){
   double a=k*PI*2/n+t*.13,u=r*cos(a),v=r*sin(a);
   g.put(x+u*cos(tilt)-v*sin(tilt)*.52,y+u*sin(tilt)+v*cos(tilt)*.52,v*.83,size*(1+.27*sin(a*3+t)),k%7==0?Glyph.mix(c,0xffffff,60):c);
  }
 }
 public static void charged(Point g,int id,int stage,int age,int rank,double boost){
  double prep=min(1.,age/(double)Charge.base(id));
  if(stage==0&&id==5&&prep<.8){
   double a=prep*4.5,dist=1.05*(1-pow(prep/.8,2));
   for(int j:new int[]{-1,1}){
    double x=cos(a)*dist*j,y=sin(a)*dist*j*.62;int col=j<0?RED:BLUE;
    g.put(x,y,0,.13,col);
   }
   return;
  }
  double r=stage==0?Charge.forming(id,boost,prep):Charge.orb(id,boost);
  if(stage>=2&&id!=5){
   double f=age/10.,amp=id==4?(3+rank)*(1+.35*boost):r;
   for(int i=0;i<84;i++){
    double y=1-2*(i+.5)/84,h=sqrt(1-y*y),a=i*2.39996+(id==3?f*5:0);
    double d=amp*(.72+.25*sin(i*17))*(id==4?1-pow(1-f,3):1-f);
    g.put(d*h*cos(a),d*y,d*h*sin(a),(.045+.16*(1-f)),i%5==0?0xffffff:id==4?0xff5424:0x50ceff);
   }
   return;
  }
  if(stage>=2){
   double k=id==4?1+.35*boost:min(1.65,r/(id==3?2.3:3.6));
   draw((x,y,z,s,c)->g.put(k*x,k*y,k*z,s*k,c),id,stage,age,rank);
   return;
  }
  int c=Charge.color(id);
  if(r<.12){
   g.put(0,0,0,r*.88,c);
   g.put(0,0,-r*.65,r*.28,0xffffff);
   if(stage==1)for(int i=1;i<=22;i++)
    g.put(0,0,-i*.057,r*(1-i/24.)*.62,i%5==0?0xffffff:c);
   return;
  }

  if(stage==0)for(int j=0;j<22;j++){
   double a=j*2.4+age*.112,d=r*(1.02+.47*((j*.618+1-(age%12)/12.)%1));
   g.put(cos(a)*d,sin(a)*d,sin(j*7)*r*.3,min(.09,.034*r),j%4==0?0xffffff:c);
  }
  if(id==3&&stage==1){
   double reach=Limitless.radius(id,rank)*(1+.35*boost);
   for(int i=0;i<90;i++){
    double f=(i%30/30.+1-(age%16)/16.)%1,a=2*PI*(i/30)/3+f*3.3+age*.17,d=r+f*f*(reach-r);
    g.put(d*cos(a),d*sin(a)*.86,d*sin(a)*.5,.045+.12*(1-f),i%4==0?0x86eeff:c);
   }
  }else if(id==5&&stage==1){
   for(int j=0;j<4;j++)for(int i=0;i<16;i++){
    double f=i/16.,a=j*PI/2+age*.35-f*3,d=r*(.9-.55*f);
    g.put(cos(a)*d,sin(a)*d,-f*min(5,3*r),r*.04*(1-f),j==0?BLUE:j==1?RED:0xe4acff);
   }
  }
 }
 public static void draw(Point g,int id,int stage,int age,int rank){
  int c=id==3?BLUE:id==4?RED:PURPLE;
  double t=age;
  if(stage==0){
   double p=min(1.,t/(id==5?35:id==4?13:9));
   if(id==5&&p<.8){
    double a=p*4.5,dist=1.05*(1-pow(p/.8,2));
    for(int j:new int[]{-1,1}){
     double x=cos(a)*dist*j,y=sin(a)*dist*j*.62;int col=j<0?RED:BLUE;
     core(g,x,y,0,.16+p*.24,col,t);ring(g,x,y,.3+p*.25,t,j*t*.15,col,22,.05);
    }
   }else{
    double r=(id==5?.65:.34)*(.4+.6*p);
    core(g,0,0,0,r,c,t);
    ring(g,0,0,r*1.7,t,t*.17,c,32,.046);
    for(int i=0;i<20;i++){
     double a=i*2.4+t*.1,d=r+.85*((i*.618+1-p)%1);
     g.put(d*cos(a),d*sin(a),.1*sin(a*3),.036,c);
    }
   }
   return;
  }
  if(stage>=2){
   double u=t/10,rad=(stage==3?1.25:id==4?3+rank:id==5?3.6:2.3)*(1-pow(1-u,3));
   ring(g,0,0,rad,t,.28,c,68,.14*(1-u)+.04);
   ring(g,0,0,rad*.85,t,-.8,c,44,.12*(1-u)+.03);
   for(int j=0;j<40;j++){
    double a=j*2.4,d=rad*(.2+.94*((j*1.618)%1));
    g.put(cos(a)*d,sin(a)*d,sin(a*5)*d*.7,.19*(1-u)+.03,j%3==0?0xffefff:c);
   }
   if(t<5)core(g,0,0,0,(1-t/5)*1.25,c,t);
   return;
  }
  if(id==3){
   double r=.55+.07*sin(t*.45);
   core(g,0,0,0,r,c,t);ring(g,0,0,.88,t,t*.09,0x32dfff,36,.085);
   for(int i=0;i<63;i++){
    double f=(i%21/21.+1-(t%10)/10.)%1,a=2*PI*(i/21)/3+f*3.3+t*.17,d=.48+f*f*(3+rank);
    g.put(d*cos(a),d*sin(a),sin(a)*d*.54,.045+.09*(1-f),i%4==0?0x86eeff:c);
   }
  }else{
   double r=id==4?.39:1.05+.12*rank;
   core(g,0,0,0,r,c,t);ring(g,0,0,1.15*r,t,t*.16,c,44,.12*r);
   for(int j=0;j<(id==5?5:3);j++){
    double a=j*2.4+t*.45;
    for(int k=0;k<14;k++){
     double f=k/14.,d=r*(.78+.38*sin(f*5+t*.34)+.14*sin(k*2.1+j+t));
     g.put(cos(a-f*3)*d,sin(a-f*3)*d,-f*3.2,(1-f)*.13+.036,id==4?0xff653a:j==0?BLUE:j==1?RED:0xe4acff);
    }
   }
  }
 }
}
