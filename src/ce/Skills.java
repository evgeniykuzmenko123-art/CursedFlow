package ce;
final class Skills {
 static final int TOTAL=2005,NODES=135,ALL=-2,BODY=12,OUTPUT=30;
 int points,levels,legacy,res;
 static int cap(int b){return b==10?10:b==7?15:b>=4?5:b==2?30:15;}
 static int branch(int id){return id>125?11+(id-126)/5:id>115?10:id>105?8+(id-106)/5:id>90?7:id>75?4+(id-76)/5:id>60?2:(id-1)/15;}
 static int step(int id){return id>125?1+(id-126)%5:id>115?id-115:id>105?(id-106)%5+1:id>90?id-90:id>75?(id-76)%5+1:id>60?id-45:(id-1)%15+1;}
 static int cost(int b,int r){return b>=11?5*r:b==10?4*r:b==7?r:b>=4?3*r:b==2?2*r:r;}
 static int capacity(int r){return 10*(int)Math.round(10*Math.pow(10,r/10.));}
 static int recovery(int r){return (int)Math.round(10*Math.pow(10,r/15.));}
 // Upper nine bits encode RCT + 11 * (chance + 6 * damage).
 // Old saves have both Flash ranks at zero.
 int rank(int b){if(b>=10){int top=res>>>23;return b==10?top%11:b==11?top/11%6:top/66;}if(b>=8)return (res>>>(17+(b-8)*3))&7;if(b==7)return (res>>9)&15;if(b>=4)return (res>>((b-4)*3))&7;return (levels>>shift(b))&(b==2?31:15);}
 static int shift(int b){return b==3?13:b*4;}
 static int sum(int r){return r*(r+1)/2;}
 int spent(){int n=-sum(legacy)-sum((res>>>13)&15);for(int i=0;i<13;i++)n+=cost(i,sum(rank(i)));return n;}
 int total(){return points+spent();}
 int available(int xp){return Math.max(0,Math.min(xp,TOTAL-sum(legacy)-sum((res>>>13)&15)-total()));}
 int max(){return capacity(rank(2));}
 int regen(){return recovery(rank(2));}
 int guard(){return 30+rank(3);}
 int extra(){return 4+rank(7);}
 float power(float damage){return damage*(1f+rank(1)*.05f);}
 int pack(){return levels|(points<<17)|(legacy<<28);}
 int mastery(){return rank(4)+rank(5)+rank(6)+rank(8)+rank(9);}
 boolean unlocked(int id){return id==9?mastery()>=Domain.LIMIT: id>=1&&id<=8&&(id<=2||rank(id>=6?id+2:id+1)>0);}
 static int prereq(int b){return b>=10?0:b>=8?2:(b==5||b==6?1:0);}
 boolean ready(int b,int r){return (b<11||rank(7)>0)&&rank(b)+1==r&&rank(4)>=prereq(b);}
 String save(){return "v4:"+pack()+":"+res;}
 void read(int data){read(data,0);}
 void read(int data,int tree){
  int a=tree&7,b=tree>>3&7,c=(tree>>6)&7,fist=(tree>>>9)&15,shared=(tree>>>13)&15,shield=(tree>>>17)&7,fly=(tree>>>20)&7,top=tree>>>23,rct=top%11,chance=top/11%6,damage=top/66;
  if(damage>5||(fist==0&&top>=11)||rct>10||shield>5||fly>5||fly<0||(a<2&&(shield+fly)>0)||a>5||b>5||c>5||shared>fist||(a==0&&(b+c)>0))return;
  int lv=data&131071,pt=(data>>>17)&2047,old=data>>>28;
  int r=(lv>>>8)&31;
  if(shared>(lv>>13)||r>30||old>r||pt+5*(sum(chance)+sum(damage))+4*sum(rct)+sum(fist)+sum(lv&15)+sum((lv>>4)&15)+2*sum(r)+sum(lv>>13)+3*(sum(a)+sum(b)+sum(c)+sum(shield)+sum(fly))>TOTAL)return;
  levels=lv;points=pt;legacy=old;res=tree;
 }
 void load(String raw){
  String s=raw.strip();
  if(s.startsWith("v4:")){String[] parts=s.split(":");read(Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));return;}
  if(s.startsWith("v3:")){String[] parts=s.split(":");migrate(Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));return;}
  if(s.startsWith("v2:")){migrate(Integer.parseInt(s.substring(3)),0);return;}
  int v=Integer.parseInt(s);
  if((v>>>16)>480)return;
  migrate((v&4095)|((v&0xf000)<<1)|((v>>>16)<<17)|(((v>>8)&15)<<28),0);
 }
 void migrate(int packed,int oldTree){
  int oldRank=(packed>>13)&15;
  read(packed,(oldTree&511)|(oldRank<<9)|(oldRank<<13));
 }
 int price(int id){
  if(id<1||id>NODES)return 0;
  int b=branch(id),r=step(id),base=rank(b);
  if(r<=base)return 0;
  return (b>=11&&rank(7)==0?1:0)+cost(b,sum(r)-sum(base))+3*Math.max(0,sum(prereq(b))-sum(rank(4)));
 }
 boolean buy(int id,int expected){
  int amount=price(id);
  if(amount==0||amount!=expected||points<amount)return false;
  int b=branch(id),delta=step(id)-rank(b);
  res+=Math.max(0,prereq(b)-rank(4));
  if(b>=11){
   if(rank(7)==0)res+=1<<9;
   res+=(delta*(b==11?11:66))<<23;
  }else if(b>=8)res+=delta<<(17+(b-8)*3);else if(b>=4)res+=delta<<((b-4)*3);else levels+=delta<<shift(b);
  points-=amount;return true;
 }
 boolean change(int request,int xp){
  if(request==0||request==ALL){
   int n=available(xp);if(n==0)return false;points+=request==0?1:n;return true;
  }
  if(request==-1){if(levels==0&&res==0)return false;points=total();levels=legacy=res=0;return true;}
  return buy(request,price(request));
 }
}
