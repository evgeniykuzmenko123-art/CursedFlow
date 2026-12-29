package ce;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import static ce.Client.*;

class Guide extends Screen {
 static final String[] tabs={"Способности","Дерево прокачки"};
 static final int WHITE=0xffedf5ff,MUTED=0xffa5b6cc,INK=0xff0a1120;
 int page,selected,origin=-1,drag,ax,ay;
 boolean moving,failed;
 int previousMask=layout.mask();
 Guide(){super(Text.literal("Справочник"));}
 public boolean shouldPause(){return false;}
 public boolean keyPressed(int key,int scan,int mods){
  if(guide.matchesKey(key,scan)){close();return true;}
  if(key==256&&selected!=0){clear();return true;}
  return super.keyPressed(key,scan,mods);
 }
 void clear(){selected=drag=0;origin=-1;moving=false;}
 int left(){return width/2-150;}
 int top(){return height/2-110;}
 static boolean in(int x,int y,int u,int v,int w,int h){return x>=u&&x<u+w&&y>=v&&y<v+h;}
 static int slot(int x,int y){return in(x,y,24,145,252,26)?(x-24)/28:-1;}
 static int library(int x,int y){for(int i=0;i<9;i++)if(in(x,y,16+i%4*28,58+i/4*29,26,26))return i+1;return 0;}
 void openTree(){client.setScreen(new Tree(this));}
 void commit(){
  failed=!layout.save();int mask=layout.mask();send(4,mask|(~previousMask&20));previousMask=mask;clear();
 }
 public boolean mouseClicked(double mx,double my,int button){
  int x=(int)mx-left(),y=(int)my-top();
  if(button==0&&in(x,y,268,6,24,18)){close();return true;}
  for(int i=0;i<2;i++)if(button==0&&in(x,y,12+i*140,29,136,20)){clear();if(i==1)openTree();return true;}
  if(page!=0)return false;
  int index=slot(x,y),id=library(x,y);
  if(button==1){
   if(index>=0){layout.slots[index]=0;commit();}else clear();
   return true;
  }
  if(button!=0)return false;
  if(in(x,y,211,121,76,18)){layout.reset();commit();return true;}
  if(selected!=0&&index>=0){layout.place(selected,index);commit();return true;}
  if(index>=0)id=slotId(index);
  if(!skills.unlocked(id)){clear();return true;}
  selected=drag=id;origin=index;ax=x;ay=y;moving=false;return true;
 }
 public boolean mouseDragged(double mx,double my,int b,double dx,double dy){
  if(b==0&&drag!=0){if(Math.hypot(mx-left()-ax,my-top()-ay)>3)moving=true;return true;}return false;
 }
 public boolean mouseReleased(double mx,double my,int b){
  if(b!=0||drag==0)return false;
  int x=(int)mx-left(),y=(int)my-top(),to=slot(x,y);
  if(moving||Math.hypot(x-ax,y-ay)>3){
   if(to>=0){layout.place(drag,to);commit();}
   else if(origin>=0&&in(x,y,10,53,280,65)){layout.slots[origin]=0;commit();}
   else clear();
  }
  drag=0;moving=false;return true;
 }
 void line(DrawContext d,String s,int x,int y,int color){d.drawTextWithShadow(textRenderer,s,left()+x,top()+y,color);}
 void box(DrawContext d,int x,int y,int w,int h,int c){d.fill(left()+x,top()+y,left()+x+w,top()+y+h,c);}
 void icon(DrawContext d,int x,int y,int id,int c,boolean focus){
  box(d,x,y,26,26,focus?0xffffffff:0xff2b3a52);
  box(d,x+1,y+1,24,24,0xff111c30);
  if(id!=0)Glyph.paint(d::fill,left()+x+3,top()+y+3,id-1,c,selected==id,0,Util.getMeasuringTimeMs());
 }
 public void render(DrawContext d,int mx,int my,float delta){
  var m=self();if(m==null)return;
  int c=m.color()|0xff000000,x=mx-left(),y=my-top();
  d.fill(0,0,width,height,0xb0030710);
  box(d,0,0,300,220,0xff394761);box(d,1,1,298,218,INK);
  box(d,12,10,3,10,c);line(d,"Справочник",21,11,WHITE);
  line(d,"CE  "+m.energy()+"/"+skills.max(),163,11,Glyph.mix(c,WHITE,48));
  line(d,"×",277,11,in(x,y,268,6,24,18)?c:MUTED);
  for(int i=0;i<2;i++){
   int a=12+i*140;boolean hover=in(x,y,a,29,136,20);
   box(d,a,29,136,20,page==i?Glyph.mix(INK,c,28):hover?0xff283854:0xff162238);
   if(page==i)box(d,a,47,136,2,c);
   label(d,tabs[i],left()+a+68,top()+35,page==i||hover?WHITE:MUTED);
  }
  if(page==0){
   int index=slot(x,y),id=library(x,y);
   if(index>=0)id=slotId(index);
   if(id==0)id=selected;
   box(d,12,56,276,60,0xff111d31);
   for(int i=0;i<9;i++){
    int u=16+i%4*28,v=58+i/4*29;
    icon(d,u,v,i+1,c,id==i+1);
    if(!skills.unlocked(i+1)){
     box(d,u+1,v+1,24,24,0xb8060816);
     box(d,u+10,v+10,7,6,WHITE);box(d,u+11,v+11,5,5,INK);
     box(d,u+8,v+14,11,7,WHITE);box(d,u+13,v+16,1,3,INK);
    }
   }
   if(id==0){
    line(d,"Проклятые техники",130,66,WHITE);
    line(d,"Наведи на значок.",130,83,MUTED);
    line(d,"Открой приём в дереве.",130,97,MUTED);
   }else if(id<3){
    line(d,id==1?"CE Output":"CE Fist",130,62,Glyph.mix(c,WHITE,50));
    line(d,id==1?(Client.zoned()?"8.4":"12")+" CE/с  •  Вкл. / выкл.":Client.fee(30)+" CE  •  Перезарядка 3 с",130,76,WHITE);
    line(d,id==1?"+2 к урону в ближнем бою.":"Удар рукой +"+skills.extra()+" урона.",130,90,MUTED);
    line(d,id==1?"Получаемый урон −"+skills.guard()+"%.":"Black Flash "+(BlackFlash.chance(skills.rank(11))+(Client.zoned()?10:0))+"% ×"+BlackFlash.label(skills.rank(12)),130,102,MUTED);
   }else if(id==8){
    int r=skills.rank(10),sec=timers>>>24;
    line(d,"Reverse Cursed Technique",130,62,0xff69ffbf);
    line(d,"RCT  "+r+"/10  •  Вкл. / выкл.",130,76,WHITE);
    line(d,r==0?"Открой в дереве":"1 HP за "+Client.fee(Reverse.cost(r))+" CE / "+Reverse.interval(r)/20.0+" с",130,90,MUTED);
    line(d,r<10?"Ур. 10 • Воскрешение":sec>0?"Возрождение через "+sec+" с":"Возрождение • 50% CE",130,102,MUTED);
   }else if(id==9){
    int cd=Client.status>>>8&255;
    line(d,shrine?(Client.zoned()?"Borderless Domain":"Malevolent Shrine"):"Безграничная пустота",130,62,0xffc0a4ff);
    line(d,Client.fee(skills.max()/2)+(!shrine&&Client.zoned()?" CE • 0,2 с • 16 бл.":" CE • 12 с • 16 бл."),130,76,WHITE);
    line(d,shrine?"Разрез каждые 0,5 с":Client.zoned()?"Стан 7,5 с • Скорость III":"Останавливает врагов.",130,90,MUTED);
    line(d,!skills.unlocked(9)?(shrine?"Shrine ":"Limitless ")+skills.mastery()+"/20":cd>0?"Откат ещё "+cd+" с":"Перезарядка 90 с",130,102,0xffc0a4ff);
   }else if(shrine){
    int rank=skills.rank(Shrine.branch(id)),r=Math.max(1,rank);
    line(d,Shrine.names[id-3]+" "+rank+"/5",130,62,0xffff796b);
    line(d,fee(Shrine.cost(id))+(id<=5&&id!=4?"–"+fee(Charge.price(id,r,200)):"")+" CE • "+Shrine.cd(id)/10+" с",130,76,WHITE);
    line(d,Shrine.hints[id-3],130,90,MUTED);
    line(d,rank==0?"Открой в дереве":"Урон "+Shrine.damage(id,r)+" • "+Shrine.range(id,r)+" бл.",130,102,MUTED);
   }else if(id>=6){
    int r=skills.rank(id+2),n=Math.max(1,r);
    line(d,Tree.names[id+2]+"  "+r+"/5",130,62,Glyph.mix(c,WHITE,50));
    line(d,(Client.zoned()?String.valueOf((id==6?Infinity.upkeep(n):Infinity.flightCost(n))*7/10f):String.valueOf(id==6?Infinity.upkeep(n):Infinity.flightCost(n)))+" CE/с  •  Вкл. / выкл.",130,76,WHITE);
    line(d,id==6?"Блокирует весь урон.":"Пробел ↑   Shift ↓",130,90,MUTED);
    line(d,r==0?"Открой в дереве":id==6?"Радиус "+(155+15*n)/100.0+" бл.":"Скорость +"+(10*n)+"%",130,102,r==0?0xffe9bf70:MUTED);
   }else{
    int r=skills.rank(id+1),n=Math.max(1,r);
    line(d,Tree.names[id+1]+"  "+r+"/5",130,62,Glyph.mix(c,WHITE,50));
    line(d,Client.fee(Limitless.cost(id))+"–"+Client.fee(Charge.price(id,n,200))+" CE • "+Limitless.cooldown(id)/10+" с • "+Limitless.radius(id,n)+" бл.",130,76,WHITE);
    line(d,id==3?"200% • тянет и предметы.":id==4?"Малый шар, мощный взрыв.":"Стирает блоки на пути.",130,90,MUTED);
    line(d,r==0?"Открой в дереве прокачки":"Урон "+Limitless.damage(id,n)+" • до "+Charge.maximum(n)+"%",130,102,r==0?0xffe9bf70:MUTED);
   }
   line(d,"Панель техник",48,126,WHITE);
   box(d,211,121,76,18,in(x,y,211,121,76,18)?0xff354b68:0xff1b2a42);
   label(d,"Сбросить",left()+249,top()+126,WHITE);
   for(int i=0;i<9;i++){
    int u=24+i*28;
    icon(d,u,145,slotId(i),c,index==i||selected!=0&&selected==slotId(i));
    label(d,""+(i+1),left()+u+13,top()+174,index==i?WHITE:MUTED);
   }
   label(d,failed?"Ошибка сохранения на диск":selected==0?"ЛКМ — выбрать или перетащить    ПКМ — убрать":"Выбери слот   •   Esc — отменить",left()+150,top()+192,failed?0xffff8877:WHITE);
   label(d,(id>=8||id==7&&!shrine)?Shortcuts.hint(id):"Потяни значок вверх, чтобы снять технику",left()+150,top()+205,MUTED);
   if(moving&&drag!=0)Glyph.paint(d::fill,mx-10,my-10,drag-1,c,true,0,Util.getMeasuringTimeMs());
  }
 }
}
