package ce;
final class BlackFlash {
 static final int IMPACT=0x40000000;
 static String series(int count){return "Black Flash "+count+"x";}
 static int chance(int level){return 5+level*4;}
 static float multiplier(int level){return (15+3*level)/10f;}
 static String label(int level){return Float.toString(multiplier(level)).replace('.',',');}
 static boolean proc(Skills skills,int roll){return roll<chance(skills.rank(11));}
 static void arcs(Current.Stroke pen,double age){
  double f=Math.min(1,age/10),fade=1-f*f;
  for(int i=0;i<13;i++){
   double a=i*2.39996,h=1-2*(i+.5)/13,r=Math.sqrt(1-h*h);
   var axis=new net.minecraft.util.math.Vec3d(r*Math.cos(a),h,r*Math.sin(a));
   var side=new net.minecraft.util.math.Vec3d(-Math.sin(a),0,Math.cos(a));
   double len=(1.25+.52*Math.sin(i*47))*(1-Math.pow(1-f,5)*.83);
   var prev=axis.multiply(len*f*f);
   for(int j=1;j<=9;j++){
    double u=j/9.,x=f*f+u*fade;
    var next=axis.multiply(len*x).add(side.multiply(len*.095*Math.sin(j*29+i*7+age*.8)*fade));
    double width=(.056-.037*u)*fade;
    pen.draw(prev,next,width*2.4,0xff021b,fade*.36);
    pen.draw(prev,next,width*1.4,0xff1530,fade);
    pen.draw(prev,next,width*.92,0x07020c,fade);
    if(j==5)pen.draw(next,next.add(axis.multiply(len*.21)).add(side.multiply(.34*fade)),width*.56,0xff1428,fade);
    prev=next;
   }
  }
 }
}
