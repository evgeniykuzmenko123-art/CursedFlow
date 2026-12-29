package ce;
public final class Glyph {
 private static final String[][] ART={{
 "....c........c....",
 "..b..c..cc..b..c..",
 "...ch..####..hc...",
 ".ch.###ssst###.hc.",
 ".b.#TTTttttTTT#.c.",
 "ch#TTTTTttTTTTT#hc",
 "hb#TUU#TTTT#UUT#bc",
 "c.#sst#TUTT#tss#.h",
 "hc#sst#TUTU#tss#ch",
 "ch#stt#TUTU#tts#hc",
 "bc#ssr#UUUT#rss#cb",
 ".c#ttr#UUUT#rtt#c.",
 ".h#str#UUUU#rts#h.",
 "..h###c####c###h..",
 "..bch..cccc..hcb..",
 "....chc....chc....",
 ".....bchwwhcb.....",
 ".......cccc......."
 },{
 "...........h......",
 "...chhhc..c...c...",
 "..chsssshc..bc....",
 ".chsssssthc..h..c.",
 ".hsssstttrhc.h.c..",
 ".hssttttrrrhch.b..",
 ".chttttrrrsthc..c.",
 "b.chrrrsssttthc.h.",
 "ch.chrssstttrrhch.",
 ".hc.chsstttrrTThc.",
 "..h..chtttrTTTTTh.",
 "..chc.chrrTTTTUUh.",
 "...bhc.chTTTTUUUc.",
 ".....chchTTTUUUhc.",
 "...b..bchhTUUUhc..",
 ".....hc..chUUhc...",
 "...cc..b..chhc....",
 "...........cc....."
 }};
 @FunctionalInterface public interface Rect {void draw(int x,int y,int x2,int y2,int color);}
 static int mix(int a,int b,int p){
  int n=0xff000000;
  for(int i=0;i<24;i+=8)n|=((((a>>i)&255)*(100-p)+((b>>i)&255)*p)/100)<<i;
  return n;
 }
 public static void paint(Rect g,int x,int y,int id,int rgb,boolean on,int cd,long time){
  paint(g,x,y,id,rgb,on,cd,time,Client.shrine);
 }
 static void paint(Rect g,int x,int y,int id,int rgb,boolean on,int cd,long time,boolean shrine){
  boolean alt=shrine&&(id>=2&&id<=6||id==8);
  if(alt)rgb=id==4?0xffa025:id==6?0xffdae5:0xff294d;
  else if(id>=2)rgb=id==8?0x9872ff:id==2?Flux.BLUE:id==3?Flux.RED:id==4?Flux.PURPLE:id==7?0x52ffbb:id==5?0x32e7ee:0x91cfff;
  int glow=on? (int)(34+10*Math.sin(time*.006)):12;
  int frame=on?mix(rgb,0xffffff,35):mix(rgb,0x53657b,67);
  int[] colors={0,0xff040817,mix(rgb,0x060c21,54),rgb|0xff000000,mix(rgb,0xffffff,54),0xfff5ffff,0xffffc58f,0xffce895f,0xff854533,0xff16d1ca,0xff06787f};
  g.draw(x,y,x+20,y+20,frame);
  for(int j=0;j<18;j++){
   g.draw(x+1,y+1+j,x+19,y+2+j,mix(0x060919,rgb,glow*(18-Math.abs(9-j))/18));
   if(id>=2){
    for(int i=0;i<18;i++){
     double u=i-8.5,v=j-8.5,dist=Math.hypot(u,v),angle=Math.atan2(v,u);
     double band=id==2?Math.abs(Math.sin(1.5*angle+dist*.52))*dist*.49:
       id==3?Math.min(Math.abs(dist-5),Math.abs(Math.sin(4*angle))*dist*.45):Math.min(Math.abs(dist-6.9),Math.abs(u+v)*.72);
     if(dist>8.5)continue;
     int col=dist<1.65?5:band<.5?4:band<1.03?3:band<1.48?2:0;
     if(id==3&&band<.6)col=5;
     if(id==4&&dist<4)col=dist<2?5:4;
     if(id==5){
      double ring=Math.abs(Math.hypot(u*1.47,v)-7.3);
      col=ring<.65?4:ring<1.65?2:Math.abs(Math.abs(v)-3+Math.abs(u+1)*.6)<.85&&Math.abs(u)<5?5:0;
     }
     if(id==6){
      double xx=Math.abs(u),k=v+.8*xx;
      col=xx<8&&k>0&&k<7&&xx<8-k*.82?(k<1.5?5:k%2.5<1.45?4:2):0;
      if(xx<1.1&&v>-2&&v<7)col=5;
     }
     if(id==7){
      double a=Math.abs(u),b=Math.abs(v);
      col=Math.min(a,b)<1.9&&Math.max(a,b)<5?5:Math.abs(dist-6.6)<.85&&Math.abs(u-v)>1.3?3:Math.abs(dist-6.6)<1.6?2:0;
     }
     if(id==8){
      double eye=Math.abs(v+.25*u)+u*u*.077;
      col=eye>6?0:eye>5?4:dist<3?1:dist<4?5:dist<5?3:2;
      if(Math.abs(v+.25*u)<.65&&dist>2)col=5;
     }
     if(alt){
      double f=switch(id){
       case 2->Math.min(Math.abs(u+v-2),Math.abs(u+v+3));
       case 3->Math.min(Math.abs(u+v),Math.abs(u-v));
       case 4->Math.min(Math.abs(u+v),Math.abs(Math.abs(u-v)-3)+Math.abs(u+v+6));
       case 5->Math.min(Math.abs(Math.sin(4*angle))*dist,Math.min(Math.abs(dist-4),Math.abs(dist-7)));
       case 6->Math.abs(v+.32*u+.65*Math.sin(u));
       default->Math.min(Math.abs(v+5-.65*Math.abs(u)),Math.abs(v-5)+Math.max(0,Math.abs(u)-6));
      };
      col=f<.62?5:f<1.4?3:f<2?2:0;
      if(id==8&&((Math.abs(Math.abs(u)-4)<1&&v>=-2&&v<5)||Math.abs(v+1)<.6))col=3;
      if(id==4&&dist<4)col=dist<2?5:3;
      if(id==6&&Math.abs(dist-5)<.65)col=3;
     }
     if(col!=0&&(id!=4||dist<=8.5))g.draw(x+i+1,y+j+1,x+i+2,y+j+2,colors[col]);
    }
    continue;
   }
   String s=ART[id][j];
   for(int i=0;i<18;){
    char ch=s.charAt(i);int k=i+1;while(k<18&&s.charAt(k)==ch)k++;
    if(ch!='.')g.draw(x+i+1,y+j+1,x+k+1,y+j+2,colors[".#bchwstrTU".indexOf(ch)]);
    i=k;
   }
  }
  if(on){
   for(int a:new int[]{0,16})for(int b:new int[]{0,19})g.draw(x+a,y+b,x+a+4,y+b+1,0xffffffff);
   g.draw(x+5,y+19,x+15,y+20,rgb|0xff000000);
  }
  if(cd>0){
   int h=(18*cd+29)/30;
   g.draw(x+1,y+1,x+19,y+h+1,0xc4080916);
   g.draw(x+1,y+h,x+19,y+h+1,frame);
  }
 }
}
