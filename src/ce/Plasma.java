package ce;
import static java.lang.Math.*;

// Coordinates are in sphere radii, with +Z pointing toward the viewer.
final class Plasma {
 interface Pen { void line(double x,double y,double z,double u,double v,double w,double width,int rgb,double opacity); }
 static double clamp(double q){return max(0,min(1,q));}
 static int blend(int a,int b,double q){return Glyph.mix(a,b,(int)(100*clamp(q)))&0xffffff;}
 static int glow(int id){return id==3?0x168aff:id==4?0xff1830:0xad31ff;}
 static int shade(int id,double d,double a,double t){
  double s=sin(3*a+6*d-t*.21),noise=sin(7*a-2*d+t*.17+s);
  double edge=pow(d,12),f=sin(4*a+10*d+t*.26+.74*noise);
  int col;
  if(id==3){
   double disc=.36+.024*sin(3*a+t*.13);
   double band=abs(d-disc);
   col=blend(0x031358,0x006aff,.25+.28*f+.15*noise+.45*d);
   col=blend(col,0x1afaff,pow(.5+.5*f,4)*.72+exp(-band*8));
   col=blend(col,0x000521,(disc-d)*13);
   col=blend(col,0xe6ffff,exp(-band*39));
  }else if(id==4){
   double pulse=.35+.044*sin(t*.44);
   col=blend(0x790322,0xff092b,.5+.24*s+.34*f);
   col=blend(col,0xff6b20,1.24-d*1.65+.2*noise*d);
   col=blend(col,0xfff7df,(pulse-d)*5+.48);
  }else{
   double flow=sin(2*a+5*d-t*.21+noise*.45);
   col=blend(0x3731ff,0xff207f,.5+.5*flow);
   col=blend(col,0x46018e,.34+.27*s+.2*d);
   col=blend(col,0xd48cff,.19+.6*pow(.5+.5*f,4));
   col=blend(col,0xfff5ff,1.25-3.3*d+.24*noise*d);
  }
  return blend(col,id==4?0xffdab3:0xf4ffff,edge*.97);
 }
 static void strand(Pen pen,double a,double r,double z,double b,double q,double h,double w,int c,int bright,double alpha){
  double x=cos(a)*r,y=sin(a)*r,u=cos(b)*q,v=sin(b)*q;
  pen.line(x,y,z,u,v,h,3.6*w,c,.32*alpha);
  pen.line(x,y,z,u,v,h,w,bright,alpha);
 }
 static void draw(Pen pen,int id,double t){
  int c=glow(id);
  if(id==3){
   for(int j=0;j<6;j++){
    double a=t*.15+j*PI/3,r=1.38+.14*sin(j*7+t*.18),z=0;
    for(int i=1;i<=27;i++){
     double u=i/27.,b=a+.057+.087*u,q=.365+(1-u)*(1-u)*(.99+.14*sin(j*7+t*.18));
     double h=sqrt(max(0,1-q*q))+.035;
     strand(pen,a,r,z,b,q,h,.017*sin(PI*u)+.003,c,j%2==0?0x77ffff:0x2daaff,.18+.8*u);
     a=b;r=q;z=h;
    }
   }
  }else if(id==4){
   for(int j=0;j<11;j++){
    double a=j*2.39996+t*.055,r=.95,z=.34;
    double len=.35+.32*(.5+.5*sin(t*.45+j*3));
    for(int i=1;i<=12;i++){
     double u=i/12.,b=j*2.39996+t*.055+.32*sin(PI*u)+.055*sin(9*i+j+t*.53),q=.95+len*u;
     strand(pen,a,r,z,b,q,.32,.026*(1-u)+.003,c,0xffaa58,.95-.76*u);
     a=b;r=q;z=.32;
    }
   }
   for(int i=0;i<4;i++){
    double a=i*PI/2+.09*sin(t*.17);
    strand(pen,a,.09,1.04,a,i%2==0?1.92:1.26,1.04,.014,c,0xfff6da,.76);
   }
  }else{
   for(int j=0;j<7;j++){
    double a=j*2*PI/7+t*.092,r=.23,z=1.05;
    int hue=j%2==0?0xff247e:0x495dff;
    for(int i=1;i<=14;i++){
     double u=i/14.,b=j*2*PI/7+t*.092+.51*sin(u*4+j)+.16*sin(i*63.7+j*2+t*.65);
     double q=.23+u*(.99+.24*sin(j*31+t*.31))+.055*sin(i*5+t*.6);
     double h=sqrt(max(0,1-q*q))+.08;
     strand(pen,a,r,z,b,q,h,.014*(1-u)+.005,hue,0xffdeff,.98-.55*u);
     if(i==9)strand(pen,b,q,h,b+.29,q+.27,h,.009,hue,0xf8afff,.74);
     a=b;r=q;z=h;
    }
   }
  }
  for(int j=0;j<26;j++){
   double f=(j*.618+t*.032)%1,a=j*2.39996+t*.065,r=1+(id==3?1-f:f)*.64;
   double u=.035*sin(PI*f);
   strand(pen,a,r,.08,a+u,r+(id==3?.035:-.049),.08,.011,c,0xffffff,.83*sin(PI*f));
  }
 }
}
