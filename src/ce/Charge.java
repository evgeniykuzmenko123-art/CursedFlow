package ce;
public final class Charge {
 public static boolean supported(int id){return id>=3&&id<=5;}
 public static int base(int id){return id==3?10:id==4?14:id==5?36:0;}
 public static int limit(int rank){return 12*rank;}
 public static int maximum(int rank){return 100+20*rank;}
 public static int extraTicks(int id,int rank,int age){
  return supported(id)?Math.clamp(age-base(id),0,limit(rank)):0;
 }
 static int price(int id,int rank,int age){
  int cost=Limitless.cost(id);
  return cost+(cost*extraTicks(id,rank,age)+59)/60;
 }
 static boolean advance(CE.State s,int id,int rank,int age,boolean released){
  if(!charging(id,rank,age,released))return false;
  int fee=Domain.price(price(id,rank,age+1),s.discounted)-Domain.price(price(id,rank,age),s.discounted);
  if(s.energy<fee)return false;
  s.energy-=fee;
  if(s.energy==0)s.body=s.air=s.shield=false;
  return true;
 }
 public static double bonus(int id,int rank,int age){return extraTicks(id,rank,age)/60.;}
 public static boolean charging(int id,int rank,int age,boolean released){
  return supported(id)&&(age<base(id)||(!released&&age<base(id)+limit(rank)));
 }
 // World units are metres. The blast is independent of the red projectile.
 public static double orb(int id,double boost){
  double q=Math.clamp(boost,0,1);
  return switch(id){
   case 3 -> .75+5.25*q*q;
   case 4 -> .010+.027*q;
   case 5 -> .005+5.995*q*q;
   default -> 0;
  };
 }
 public static double forming(int id,double boost,double prep){
  return orb(id,boost)*(.4+.6*Math.min(1,prep));
 }
 public static int color(int id){return id==3?Flux.BLUE:id==4?Flux.RED:Flux.PURPLE;}
}
