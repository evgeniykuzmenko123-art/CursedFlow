package ce;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import static ce.Client.*;
import static ce.Guide.in;

class Tree extends Screen {
 final Guide parent;
 static final String[] names={"Здоровье","Сила","Энергия","CE Output","Синий","Красный","Фиолетовый","CE Fist","Бесконечность","Полёт","RCT","Black Flash • Шанс","Black Flash • Урон"};
 static final int[] colors={0xffff626e,0xffffb551,0xff49d6ff,0xffbd8cff,0xff459cff,0xffff4559,0xffc57dff,0xffffcf6b,0xff5ce6ea,0xfff4f8ff,0xff65ffbe,0xffff5979,0xffff283d};
 static final String[] art={
  ".##..##./#ww#####/#w######/########/.######./..####../...##.../........",
  "......##/.....#w#/....#w#./...#w#../#.#w#.../.###..../.#..#.../#.......",
  "...##.../...##.../..####../.######./##ww####/#w######/.######./..####..",
  "....###./...#w#../..#w#.../.######./...#w#../..#w#.../.#w#..../.##.....",
  "..####../.#....#./#..##..#/#.#ww#.#/#.#ww#.#/#..##..#/.#....#./..####..",
  "......#w/.....#w#/....#w#./...#w#../..#w#.../.#w#..../#w#...../w#......",
  "..####../.#....#./#..##..#/#.#w.#.#/#..##..#/.#....#./..####../........",
  "..####../.#ww###./##w#####/########/#..#####/.######./..####../..####..",
  "..####../.#w..w#./#..##..#/#.#ww#.#/#..##..#/.#....#./..####../........",
  "#......#/##....##/#w#..#w#/###ww###/.##ww##./..####../...##.../........",
  "...##.../..#ww#../..#ww#../###ww###/#wwwwww#/###ww###/..#ww#../...##...",
  ".##....w/#ww#..w./#ww#.w../.##.w.../...w.##./..w.#ww#/.w..#ww#/w....##.",
  "....##../...#w#../..#w#.../.##ww##./...#w#../..#w#.../.#w#..../.#......"};
 static final int TOP=35,FOOT=68;
 double panX,panY,zoom=1,sx,sy,startX,startY;
 boolean held,moved,confirm;
 int selected;
 Tree(Guide g){super(Text.literal("Дерево прокачки"));parent=g;}
 public boolean shouldPause(){return false;}
 public void close(){client.setScreen(parent);}
 public boolean keyPressed(int key,int scan,int mods){
  if(guide.matchesKey(key,scan)){client.setScreen(null);return true;}
  if(key==32){center();return true;}
  if(key>=262&&key<=265){panX+=key==262?-32:key==263?32:0;panY+=key==264?-32:key==265?32:0;limit();return true;}
  return super.keyPressed(key,scan,mods);
 }
 void center(){zoom=1;panX=panY=0;selected=0;confirm=false;}
 int cx(){return width/2;}
 int cy(){return (height-FOOT+TOP)/2;}
 static int rank(int id){return Skills.step(id);}
 static int branch(int id){return Skills.branch(id);}
 static int forward(int r){return 53*r;}
 static int side(int r){return new int[]{0,0,0,32,32,32,0,0,-32,-32,-32,0,0,32,32,0}[r%15];}
 static int nx(int b,int r){return switch(b){case 11,12->r==0?nx(7,1):240+58*r;case 10->r==0?0:96+47*r;case 0->-forward(r);case 1->forward(r);case 2->side(r);case 4->-100-46*(r-1);case 5->-100-62*r;case 6->-100;case 8->-146-62*r;case 9->-146;case 7->r==0?0:124+side(r);default->-side(r);};}
 static int ny(int b,int r){return switch(b){case 11,12->r==0?ny(7,1):b==11?105:198;case 10->r==0?0:-48-47*r;case 0->side(r);case 1->-side(r);case 2->-forward(r);case 4->-92-46*(r-1);case 5->-92;case 6->-92-60*r;case 8->-138;case 9->-138-60*r;case 7->r==0?0:34+forward(r);default->forward(r);};}
 boolean map(double x,double y){return x>=7&&x<width-7&&y>=TOP&&y<height-FOOT;}
 void limit(){double max=840*zoom;panX=Math.clamp(panX,-max,max);panY=Math.clamp(panY,-max,1640*zoom);}
 int hit(double x,double y){
  if(!map(x,y))return 0;
  double px=(x-cx()-panX)/zoom,py=(y-cy()-panY)/zoom;
  for(int i=1;i<=Skills.NODES;i++)if(Math.abs(px-nx(branch(i),rank(i)))<=15&&Math.abs(py-ny(branch(i),rank(i)))<=15)return i;
  return 0;
 }
 public boolean mouseScrolled(double x,double y,double h,double v){
  if(!map(x,y))return false;
  double k=Math.clamp(zoom*Math.pow(1.16,v),.30,1.85),q=k/zoom;
  panX=(x-cx())*(1-q)+panX*q;panY=(y-cy())*(1-q)+panY*q;zoom=k;limit();return true;
 }
 public boolean mouseClicked(double x,double y,int b){
  if(b!=0)return false;
  if(map(x,y)){held=true;moved=false;confirm=false;sx=x;sy=y;startX=panX;startY=panY;return true;}
  int exchange=exchangeButton((int)x,(int)y);
  if(exchange!=1){
   if(skills.available(client.player.experienceLevel)>0)send(5,exchange);
   confirm=false;return true;
  }
  int a=button(x,y);
  if(a==1){if(confirm)send(5,-1);confirm=!confirm;return true;}
  confirm=false;
  if(a==0)center();
  if(a==2&&canBuy(selected))purchase(selected,skills.price(selected));
  if(a==3)close();
  return true;
 }
 int exchangeButton(int x,int y){
  if(in(x,y,width-146,7,58,21))return 0;
  if(in(x,y,width-85,7,77,21))return Skills.ALL;
  return 1;
 }
 int button(double x,double y){
  if(y<height-27||y>=height-7||x<9||x>=width-9)return -1;
  return (int)((x-9)/((width-18)/4.0));
 }
 public boolean mouseDragged(double x,double y,int b,double dx,double dy){
  if(!held||b!=0)return false;
  if(Math.hypot(x-sx,y-sy)>5)moved=true;
  if(moved){panX=startX+x-sx;panY=startY+y-sy;limit();}
  return true;
 }
 public boolean mouseReleased(double x,double y,int b){
  if(!held||b!=0)return false;
  if(!moved){int target=hit(sx,sy);if(target!=0)selected=target;else selected=0;}
  held=false;return true;
 }
 void purchase(int id,int amount){
  net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new CE.Msg(0,id,amount,5));
 }
 static boolean canBuy(int id){int cost=skills.price(id);return cost>0&&skills.points>=cost;}
 static String nameOf(int b){
  int i=Shrine.slot(b);
  return shrine&&i>0?Shrine.names[i-3]:names[b];
 }
 static String effect(int b,int r){
  int id=Shrine.slot(b);
  if(shrine&&id>0)return "Урон "+Shrine.damage(id,r)+" • "+Shrine.range(id,r)+" бл. • "+Shrine.cost(id)+" CE";
  return switch(b){
   case 11->"Шанс Black Flash при ударе CE Fist • "+BlackFlash.chance(r)+"%";
   case 12->"Урон всего удара CE Fist • ×"+BlackFlash.label(r);
   case 10->r==10?"1 HP / 0,5 с • Возрождение за 50% CE":"1 HP за "+Reverse.cost(r)+" CE каждые "+Reverse.interval(r)/20.0+" с";
   case 0->"+"+(2*r)+" HP   •   Броня +"+r;
   case 1->"Весь исходящий урон +"+(5*r)+"%";
   case 2->"Запас "+Skills.capacity(r)+" CE   •   Реген. "+Skills.recovery(r)+" CE/с";
   case 4->"Стяжение   •   Урон "+(4+2*r)+"   •   Радиус "+(4+r);
   case 5->"Отталкивание   •   Урон "+(8+3*r)+"   •   Радиус "+(3+r);
   case 6->"Пробитие   •   Урон "+(20+6*r)+"   •   Дальность "+(22+4*r);
   case 8->"Барьер   •   "+(36-4*r)+" CE/с   •   Радиус "+(155+15*r)/100.0+" бл.";
   case 9->"Полёт   •   "+(17-2*r)+" CE/с   •   Скорость +"+(10*r)+"%";
   case 7->"CE Fist   •   +"+(4+r)+" урона за удар";
   default->"CE Output −"+(30+r)+"% входящего урона";
  };
 }
 static final int WHITE=0xfffcf7ff,GRAY=0xffb8aecb,ACTIVE=0xff72ee96;
 void text(DrawContext d,String s,int x,int y,int col){d.drawTextWithShadow(textRenderer,s,x,y,col);}
 void edge(DrawContext d,int b,int r,int col){
  int x=nx(b,r),y=ny(b,r),px=nx(b,r-1),py=ny(b,r-1);
  if(b>=11){
   if(r==1){
    d.fill(px,py-1,221,py+2,col);
    d.fill(219,py,222,y+2,col);px=220;
   }
   d.fill(px,y-1,x,y+2,col);
   for(int j=0;j<5;j++)d.fill(x-19-j,y-j,x-18-j,y+j+1,col);
   return;
  }
  if(b==7){
   int mid=(py+y)/2;
   d.fill(px-1,py,px+2,mid+2,col);
   d.fill(Math.min(px,x),mid-1,Math.max(px,x)+2,mid+2,col);
   d.fill(x-1,mid,x+2,y,col);
   for(int j=0;j<5;j++)d.fill(x-j,y-19-j,x+j+1,y-18-j,col);
   return;
  }
  if(b>=4){
   if(b==4&&r==1){px=0;py=0;}
   int n=Math.max(Math.abs(x-px),Math.abs(y-py));
   for(int j=1;j<=n;j++){
    int u=px+(x-px)*j/n,v=py+(y-py)*j/n;
    d.fill(u-1,v-1,u+2,v+2,col);
   }
   int u=x-(x-px)*21/n,v=y-(y-py)*21/n;
   for(int j=0;j<5;j++){
    if(b==10)d.fill(u-j,v,u-j+1,v+j+1,col);
    if(b==4){d.fill(u,v,u+j+1,v+1,col);d.fill(u,v,u+1,v+j+1,col);}
    if(b==5||b==8)d.fill(u+j,v-j,u+j+1,v+j+1,col);
    if(b==6||b==9)d.fill(u-j,v+j,u+j+1,v+j+1,col);
   }
   return;
  }
  if(b<2){
   d.fill(px-1,Math.min(y,py)-1,px+2,Math.max(y,py)+2,col);
   d.fill(Math.min(x,px),y-1,Math.max(x,px)+1,y+2,col);
  }else{
   d.fill(Math.min(x,px)-1,py-1,Math.max(x,px)+2,py+2,col);
   d.fill(x-1,Math.min(y,py),x+2,Math.max(y,py)+1,col);
  }
  int sign=b%2==0?-1:1;
  for(int k=0;k<5;k++){
   int q=sign*(19+k);
   if(b<2)d.fill(x-q,y-k,x-q+1,y+k+1,col);else d.fill(x-k,y-q,x+k+1,y-q+1,col);
  }
 }
 void node(DrawContext d,int id,int hover){
  int b=branch(id),r=rank(id),x=nx(b,r),y=ny(b,r),n=skills.rank(b);
  boolean done=r<=n,next=skills.ready(b,r);
  int col=colors[b],rim=done?ACTIVE:next?col:0xff524d63;
  if(id==selected||id==hover)d.fill(x-17,y-17,x+17,y+17,id==hover?WHITE:0xfff8d579);
  d.fill(x-15,y-15,x+15,y+15,0xff070511);
  d.fill(x-14,y-14,x+14,y+14,rim);
  d.fill(x-12,y-12,x+12,y+12,Glyph.mix(0x110f1b,col,done?30:next?17:5));
  if(shrine&&Shrine.slot(b)>0)Glyph.paint(d::fill,x-10,y-12,Shrine.slot(b)-1,0,done,0,0);
  else{
  var s=art[b];
  for(int k=0;k<s.length();k++){
   char ch=s.charAt(k);if(ch!='#'&&ch!='w')continue;
   int u=x-8+k%9*2,v=y-9+k/9*2;
   d.fill(u,v,u+2,v+2,done||next?(ch=='w'?WHITE:col):Glyph.mix(col,0x272331,58));
  }
  }
  d.fill(x-8,y+6,x+9,y+16,0xff0c0a14);
  label(d,""+r,x,y+7,done?ACTIVE:next?WHITE:GRAY);
  if(r==Skills.cap(b))label(d,"МАКС",x,(b==2||b==6||b==9||b==10)?y-29:y+20,0xffffd880);
  if(b>=11){
   if(r==1)label(d,nameOf(b),x+16,y-30,col);
   return;
  }
  if(b>=8){
   if(r==1)label(d,nameOf(b),b==9?x-46:x-5,b==9?y-29:y+21,col);
   return;
  }
  if(b>=4){
   if(r==1)label(d,b==4?(shrine?"Shrine":"Безграничность"):nameOf(b),b==6||b==7?x+51:x,b==7?y-20:b==6?y-4:y+22,col);
   return;
  }
  if(r==1){
   int lx=b<2?x:x+43,ly=b<2?y-28:y-4;
   label(d,nameOf(b),lx,ly,col);
  }
 }
 public void render(DrawContext d,int mx,int my,float delta){
  int h=height-FOOT,hover=held?0:hit(mx,my);
  d.fill(0,0,width,height,0xf60c0816);
  d.fill(3,3,width-3,height-3,0xff572079);
  d.fill(5,5,width-5,height-5,0xff1c102b);
  d.fill(6,6,width-6,TOP-2,0xff471663);
  if(width>=420)text(d,(shrine?"Shrine ":"Void ")+skills.mastery()+"/20",12,14,skills.unlocked(9)?ACTIVE:WHITE);
  text(d,"Очки "+skills.points,width>=420?90:11,14,0xffefceff);
  int xp=client.player.experienceLevel,amount=skills.available(xp),over=exchangeButton(mx,my);
  text(d,"Ур. "+xp,width-232,14,ACTIVE);
  d.fill(width-146,7,width-88,28,amount>0?(over==0?0xff34865c:0xff225640):0xff30243e);
  label(d,"1 уровень",width-117,14,amount>0?WHITE:GRAY);
  d.fill(width-85,7,width-8,28,amount>0?(over==Skills.ALL?0xff437bdf:0xff3057ab):0xff30243e);
  label(d,"Все уровни",width-47,14,amount>0?WHITE:GRAY);
  d.enableScissor(7,TOP,width-7,h);
  d.fill(7,TOP,width-7,h,0xff0c0a13);
  for(int i=(int)(cx()+panX)%30-30;i<width;i+=30)for(int j=(int)(cy()+panY)%30-30;j<h;j+=30){
   d.fill(i+1,j+1,i+30,j+30,0xff12101c);d.fill(i,j,i+2,j+2,0xff332a44);
  }
  var mat=d.getMatrices();mat.push();mat.translate(cx()+panX,cy()+panY,0);mat.scale((float)zoom,(float)zoom,1);
  for(int b=0;b<13;b++)for(int r=1;r<=Skills.cap(b);r++)edge(d,b,r,r<=skills.rank(b)?ACTIVE:skills.ready(b,r)?colors[b]:0xff41384e);
  for(int i=1;i<=Skills.NODES;i++)node(d,i,hover);
  d.fill(-16,-16,16,16,0xffb781fa);d.fill(-14,-14,14,14,0xff2b1243);
  orb(d,0,0,12,self()==null?0x14cbff:self().color(),75);
  mat.pop();d.disableScissor();
  int id=selected>0?selected:hover;
  if(over!=1){
   int count=over==0?Math.min(amount,1):amount;
   label(d,"Уровни опыта −"+count+"    •    Очки +"+count,cx(),h+7,WHITE);
   label(d,"После обмена останется уровней: "+(xp-count),cx(),h+21,ACTIVE);
  }else if(confirm){
   label(d,"Вернуть очки за все улучшения?",cx(),h+7,WHITE);
   label(d,"Повторный сброс вернёт "+skills.spent()+" очк. без возврата XP",cx(),h+21,0xffffc778);
  }else if(id==0){
   label(d,"ЛКМ — двигать карту   •   Колесо — масштаб",cx(),h+7,WHITE);
   label(d,"Выбери узел для изучения   •   "+Math.round(zoom*100)+"%",cx(),h+21,GRAY);
  }else{
   int b=branch(id),r=rank(id),n=skills.rank(b);
   int price=skills.price(id);
   boolean chain=(b>=11&&skills.rank(7)==0)||r>n+1||skills.rank(4)<Skills.prereq(b);
   String status=r<=n?"Изучено":(chain?"Весь путь ":"Цена ")+price+" очк.";
   label(d,nameOf(b)+"   "+r+"/"+Skills.cap(b)+"    •    "+status,cx(),h+7,colors[b]);
   label(d,effect(b,r)+(b>=4&&b<=6?"  •  "+Charge.maximum(r)+"%":""),cx(),h+21,WHITE);
  }
  String[] buttons={"В центр",confirm?"Да, сброс":"Сброс",canBuy(selected)?"Изучить":selected==0?"Выбери узел":skills.price(selected)==0?"Изучено":"Нужно +"+(skills.price(selected)-skills.points),"Назад"};
  for(int i=0;i<4;i++){
   int a=9+(width-18)*i/4,z=9+(width-18)*(i+1)/4-2;
   boolean ok=i!=2||canBuy(selected);
   d.fill(a,height-27,z,height-7,!ok?0xff2c2438:button(mx,my)==i?0xff77469e:i==2?0xff23694b:0xff49335f);
   label(d,buttons[i],(a+z)/2,height-21,ok?WHITE:0xff92849f);
  }
 }
}
