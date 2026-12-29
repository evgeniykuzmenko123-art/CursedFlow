package ce;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import ce.CE.Msg;

public class Client implements ClientModInitializer {
 static KeyBinding alt,guide;
 static int timers;
 static final int[] held=new int[9];
 static void releases(MinecraftClient c){
  for(int i=0;i<held.length;i++)if(held[i]!=0&&(!active()||c.currentScreen!=null||!c.isWindowFocused()||!c.options.hotbarKeys[i].isPressed())){
   send(7,held[i]);held[i]=0;
  }
 }
 static int slotId(int i){int id=layout.slots[i];return skills.unlocked(id)?id:0;}
 public static final java.util.Map<Integer,Integer> injuries=new java.util.HashMap<>();
 static boolean shrine;static int choice;static int shrineData,oldColor=-1;
 static int status;
 static boolean zoned(){return (status&255)>0;}
 static int fee(int n){return Domain.price(n,zoned());}
 static void indicator(net.minecraft.client.gui.DrawContext d,int w,int y,String name,int sec,int max,int c){
  if(sec==0)return;
  if(y<54&&!mc().player.getStatusEffects().isEmpty())y+=54;
  int x=w-120;
  d.fill(x,y,w-6,y+16,0xcf090817);
  d.fill(x,y+14,x+114*sec/max,y+16,c);
  d.drawTextWithShadow(mc().textRenderer,name,x+4,y+3,c);
  d.drawTextWithShadow(mc().textRenderer,sec+" с",w-32,y+3,0xffffffff);
 }
 static int cooldown(int id){
  if(shrine&&(id==6||id==7)){int n=Shrine.cd(id);return (((shrineData>>>(id==6?1:9))&255)*30+n-1)/n;}
  if(id==9)return ((status>>>8&255)*30+89)/90;
  if(id<3||id>5)return 0;
  int n=Limitless.cooldown(id);
  return (((timers>>((id-3)*8))&255)*30+n-1)/n;
 }
 static final Skills skills=new Skills();
 static final Loadout layout=new Loadout();
 static MinecraftClient mc(){return MinecraftClient.getInstance();}
 public static Msg self(){return mc().player==null?null:CE.view.get(mc().player.getId());}
 public static boolean stunned(){return FlowFX.stun>0||(shrineData&(1<<18))!=0;}
 public static boolean active(){return self()!=null&&(self().bits()&1)!=0;}
 static void send(int action,int col){ClientPlayNetworking.send(new Msg(0,col,0,action));}
 public static void keys(){
  var c=mc();if(c.player==null||c.currentScreen!=null)return;
  releases(c);
  if(Scene.active()||stunned()){
   while(guide.wasPressed()){}while(alt.wasPressed()){}
   for(var k:c.options.hotbarKeys)while(k.wasPressed()){}
   return;
  }
  if(guide.wasPressed()&&self()!=null&&self().color()>=0){
   while(guide.wasPressed()){}
   c.setScreen(new Guide());return;
  }
  boolean switched=false;
  while(alt.wasPressed()){send(0,0);switched=true;}
  if(!active()&&!switched)return;
  var o=c.options;
  for(int i=0;i<9;i++)while(o.hotbarKeys[i].wasPressed()){
   int id=slotId(i);
   if(id!=0&&!switched){
    if(id==2&&(self().bits()&4)==0&&self().energy()<fee(Skills.OUTPUT))c.player.sendMessage(Text.literal("Нужно "+fee(Skills.OUTPUT)+" CE"),true);
    else if(Charge.supported(id)&&!(shrine&&id==4)){
     if(held[i]==0){held[i]=id;send(6,id);}
    }
    else if(id>=3)send(6,id);else send(id,0);
   }
  }
  for(var k:new KeyBinding[]{o.inventoryKey,o.swapHandsKey,o.dropKey,o.pickItemKey,o.useKey})while(k.wasPressed()){}
 }
 public void onInitializeClient(){
  Shortcuts.register();
  guide=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.ce.guide",InputUtil.Type.KEYSYM,82,"category.ce"));
  ClientPlayConnectionEvents.JOIN.register((h,s,c)->layout.load(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("cursed_flow").resolve(c.player.getUuid()+".txt")));
  ClientPlayNetworking.registerGlobalReceiver(Terrain.Debris.ID,(m,ctx)->Fragments.receive(m));
  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(Fragments::draw);
  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(Orbs::draw);
  ClientPlayNetworking.registerGlobalReceiver(Limitless.Pulse.ID,(m,ctx)->SpellFX.receive(m));
  ParticleFactoryRegistry.getInstance().register(CE.GLOW,s->{SpellFX.sprites=s;return (type,w,x,y,z,r,g,b)->new SpellFX(w,x,y,z,0xffffff,.1f);});
  ClientPlayNetworking.registerGlobalReceiver(CE.Impact.ID,(m,ctx)->Spark.impact(m));
  alt=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.ce.mode",InputUtil.Type.KEYSYM,342,"category.ce"));
  ParticleFactoryRegistry.getInstance().register(CE.FLAME,s->(type,w,x,y,z,r,g,b)->new Spark(w,x,y,z,r,g,b,s));
  LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type,renderer,helper,ctx)->{
   if(renderer instanceof PlayerEntityRenderer player)helper.register(new Aura(player));
  });
  ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{java.util.Arrays.fill(held,0);choice=status=shrineData=0;shrine=false;oldColor=-1;Shortcuts.reset();FlowFX.clear();ShrineFX.live.clear();Hollow.clear(true);VoidFX.fields.clear();Barrier.clientCenters.clear();SpellFX.bursts.clear();Fragments.live.clear();Scene.scenes.clear();Orbs.live.clear();Orbs.flashes.clear();CastPose.clips.clear();Limbs.starts.clear();injuries.clear();CE.view.clear();skills.read(0);timers=0;});
  ClientPlayNetworking.registerGlobalReceiver(Msg.ID,(m,ctx)->{
   if(m.bits()==-12){choice=m.energy();return;}
   if(m.bits()==-11){CastPose.receive(m);return;}
   if(m.bits()==-10){Limbs.change(m.entity(),m.color(),m.energy());if(m.color()==0)injuries.remove(m.entity());else injuries.put(m.entity(),m.color());return;}
   if(m.bits()==-9){oldColor=m.color();shrineData=m.energy();shrine=(shrineData&1)!=0;return;}
   if(m.bits()==-8){
    if(m.color()>0)FlowFX.stun=m.color();
    else if(m.energy()>0)FlowFX.rush=m.energy();
    else if(FlowFX.stun<=1)FlowFX.stun=0;
    return;
   }
   if(m.bits()==-7){status=m.energy();return;}
   if(m.bits()<=Finish.START){Scene.receive(m);return;}
   if(m.bits()==-3){timers=m.energy();return;}
   if(m.bits()==-2){skills.read(m.color(),m.energy());return;}
   CE.view.put(m.entity(),m);
  });
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   Scene.update();
   Shortcuts.tick();
   if(c.world==null||self()==null)return;
   releases(c);SpellFX.tickFX();Fragments.tick();Orbs.tick();
   if(c.currentScreen instanceof Picker menu&&self().color()>=0&&(menu.ticket!=choice||choice==0))c.setScreen(null);
   if(choice!=0&&c.currentScreen==null&&c.player.isAlive()&&!Scene.active())c.setScreen(new Picker());
   if(self().color()<0&&c.currentScreen==null&&c.player.isAlive())c.setScreen(new Picker());
   for(var p:c.world.getPlayers()){
    Msg m=CE.view.get(p.getId());
    if(m!=null&&(m.bits()&2)!=0)Spark.spawn(p,m.color());
    if(m!=null&&(m.bits()&(8200|Domain.ON|Reverse.HEAL|Reverse.RISE))!=0)SpellFX.orbit(p,m.bits());
   }
  });
  HudRenderCallback.EVENT.register((d,t)->{
   var m=self();if(Scene.active()||m==null||m.color()<0||mc().options.hudHidden||mc().player.isSpectator())return;
   if(mc().currentScreen==null&&DomainIntro.draw(d,t.getTickDelta(false)))return;
   int w=d.getScaledWindowWidth(),h=d.getScaledWindowHeight(),r=Math.min(29,Math.max(17,(w-198)/4));
   int x=w-r-10,y=h-r-10;
   if(mc().currentScreen==null){
    if(FlowFX.stun>0||FlowFX.rush>0){
     int timer=FlowFX.stun>0?FlowFX.stun:FlowFX.rush;
     int yy=(mc().player.getStatusEffects().isEmpty()?0:54)+(zoned()?26:7);
     int color=FlowFX.stun>0?0xffff7887:0xffaa91ff;
     String title=FlowFX.stun>0?"Стан":"0,2 Расширение территории";
     int span=Math.max(114,mc().textRenderer.getWidth(title)+46),left=w-6-span;
     d.fill(left,yy,w-6,yy+16,0xcf090817);
     d.fill(left,yy+14,left+span*Math.min(150,timer)/150,yy+16,color);
     int tenths=(timer+1)/2;
     d.drawTextWithShadow(mc().textRenderer,title,left+4,yy+3,color);
     d.drawTextWithShadow(mc().textRenderer,tenths/10+","+(tenths%10)+" с",w-40,yy+3,0xffffffff);
    }
    indicator(d,w,7,"The Zone",status&255,60,0xffff5269);
    indicator(d,w,zoned()?26:7,shrine?(VoidFX.fields.containsKey(m.entity())&&VoidFX.fields.get(m.entity()).pulse.rank()>0?"Без барьера":"Святилище"):"Пустота",status>>>16,12,0xffaf97ff);
   }
   if((shrineData&(1<<19))!=0)d.fill(w/2-4,h/2+9,w/2+4,h/2+11,0xffff3045);
   int casting=(m.bits()>>10)&7;
   if(Charge.supported(casting)&&mc().currentScreen==null){
    int age=(m.bits()>>14)&255,rank=skills.rank(casting+1),col=shrine?0xff4357:Charge.color(casting);
    int bar=w/2-55,by=h/2+(casting==5?Math.min(62,h/2-47):24);
    double bonus=Charge.bonus(casting,rank,age);
    String pct=(100+(int)Math.round(100*bonus))+"% / "+Charge.maximum(rank)+"%  •  "+Domain.price(Charge.price(casting,rank,age),(m.bits()&Domain.DISCOUNT)!=0)+" CE";
    if(shrine&&casting==3)pct="Порезы ×"+Shrine.count(bonus)+"  •  "+Domain.price(Charge.price(casting,rank,age),(m.bits()&Domain.DISCOUNT)!=0)+" CE";
    label(d,pct,w/2,by-11,0xffffff);
    d.fill(bar-1,by-1,bar+111,by+5,0xec080917);
    for(int j=0;j<5;j++){
     int a=bar+j*22;
     d.fill(a,by,a+20,by+4,j<rank?Glyph.mix(0x161629,col,42):0xff292934);
     int fill=Math.clamp((int)Math.round(bonus*100)-20*j,0,20);
     if(fill>0)d.fill(a,by,a+fill,by+4,Glyph.mix(col,0xffffff,22));
    }
   }
   orb(d,x,y,r,m.color(),m.energy()==0?0:Math.max(1,100*m.energy()/skills.max()));
   label(d,"CE "+m.energy()+"/"+skills.max(),Math.min(w-55,x),y-r-12,0xffffff);
  });
 }
 static void label(DrawContext d,String t,int x,int y,int c){d.drawCenteredTextWithShadow(mc().textRenderer,t,x,y,c|0xff000000);}
 static int tint(int c,double k){
  int rgb=0;for(int i=0;i<24;i+=8)rgb|=(int)Math.min(255,((c>>i)&255)*k)<<i;return rgb|0xff000000;
 }
 static void orb(DrawContext d,int x,int y,int r,int col,int e){
  double t=Util.getMeasuringTimeMs()*.003;
  for(int i=-r;i<=r;i++){
   int a=(int)Math.sqrt(r*r-i*i),u=x+i;
   d.fill(u,y-a,u+1,y+a+1,0xff050913);
   if(Math.abs(i)>r-2)continue;
   int b=(int)Math.sqrt((r-2)*(r-2)-i*i);
   d.fill(u,y-b,u+1,y+b+1,tint(col,.18));
   double level=(r-2)*(1-e*.02),amp=Math.min(1,Math.min(e,100-e)/7.)*r*.075;
   for(int j=0;j<2;j++){
    int top=e==100?-b:Math.max(-b,(int)Math.round(level+amp*(Math.sin(i*.18+t*(j==0?1:-1))+.38*Math.cos(i*.32-t)+j-.6)));
    if(e==0||top>b)continue;
    d.fill(u,y+top,u+1,y+b+1,tint(col,j==0?.61:1.02-.28*Math.pow((double)i/r,2)));
    if(j==1&&top>-b)d.fill(u,y+top,u+1,y+top+1,0x99ffffff);
    if(j==1&&b>5)d.fill(u,y+Math.max(top,b-3),u+1,y+b+1,0x41000b39);
   }
   if(i<0&&i>-.82*r){
    int v=(int)Math.sqrt(.68*r*r-i*i);
    d.fill(u,y-v,u+1,y-v+2,0xbaffffff);
   }
  }
  d.fill(x-r/2,y-r/2,x-r/2+3,y-r/2+3,0xdaffffff);
 }
 public static void bar(DrawContext d){
  var m=self();if(m==null)return;
  int x=d.getScaledWindowWidth()/2-90,y=d.getScaledWindowHeight()-21,c=m.color();
  d.fill(x-1,y-1,x+181,y+21,0xff050912);
  for(int i=0;i<9;i++){
   int a=x+20*i,id=slotId(i);boolean on=shrine&&id==4?(shrineData&(1<<19))!=0:id==9?(status>>>16)>0:id==8?(m.bits()&Reverse.ON)!=0:id==6?(m.bits()&8)!=0:id==7?(m.bits()&8192)!=0:id>0&&id<=2&&(m.bits()&(1<<id))!=0;
   d.fill(a,y,a+20,y+20,on?tint(c,1):0xff555963);
   d.fill(a+1,y+1,a+19,y+19,on?tint(c,.34):0xff121622);
   if(id==0)continue;
   Glyph.paint(d::fill,a,y,id-1,c,on,id==2?(m.bits()>>4)&63:cooldown(id),Util.getMeasuringTimeMs());
  }

 }
 static class Picker extends Screen{
  int selected=0,school=-1;
  final int ticket=choice;
  Picker(){super(Text.literal("Проклятая техника"));
   if(ticket!=0){
    school=shrine?1:0;
    for(int i=0;i<CE.COLORS.length;i++)if(self().color()==CE.COLORS[i])selected=i;
   }
  }
  public void removed(){
   if(ticket!=0&&ticket==choice){
    choice=0;if(mc().getNetworkHandler()!=null)ClientPlayNetworking.send(new Msg(0,0,ticket,12));
   }
   super.removed();
  }
  public boolean shouldCloseOnEsc(){return ticket!=0;}
  public boolean shouldPause(){return false;}
  public void render(DrawContext d,int mx,int my,float dt){
   int x=width/2,y=height/2;
   d.fill(0,0,width,height,0xc3050410);
   d.fill(x-154,y-110,x+154,y+110,0xff080d18);
   label(d,title.getString(),x,y-100,0xffffff);
   for(int i=0;i<2;i++){
    int a=x-147+i*149,col=i==0?0xff71cfff:0xffff5649;
    boolean hover=mx>=a&&mx<a+145&&my>=y-83&&my<y+5;
    d.fill(a,y-83,a+145,y+5,school==i?col:hover?0xffbfc1ca:0xff3b3547);
    d.fill(a+2,y-81,a+143,y+3,i==0?0xff0a1932:0xff29101a);
    label(d,i==0?"LIMITLESS":"SHRINE",a+72,y-74,col);
    for(int j=0;j<5;j++)Glyph.paint(d::fill,a+14+j*24,y-57,j+2,0,school==i,0,Util.getMeasuringTimeMs(),i==1);
    label(d,i==0?"Притяжение и полёт":"Разрезы и огонь",a+72,y-29,0xfff2eaff);
    label(d,i==0?"Unlimited Void":"Malevolent Shrine",a+72,y-14,col);
   }
   label(d,oldColor>=0?"Цвет сохранён • уровни переносятся":"Цвет проклятой энергии",x,y+12,0xffbccbe1);
   for(int i=0;i<9;i++){
    int a=x-98+22*i;
    d.fill(a,y+26,a+20,y+46,(oldColor<0?i==selected:oldColor==CE.COLORS[i])?0xffffffff:0xff293148);
    d.fill(a+2,y+28,a+18,y+44,tint(CE.COLORS[i],1));
   }
   label(d,ticket!=0?"Esc — отмена • Уровни сохранятся":"Выбор сохраняется для этого мира",x,y+55,0xffa8b4c9);
   d.fill(x-99,y+72,x+99,y+98,school<0?0xff303341:school==0?0xff215493:0xff93213b);
   label(d,school<0?"Выбери технику":school==0?"Подтвердить Limitless":"Подтвердить Shrine",x,y+81,0xffffff);
  }
  public boolean mouseClicked(double mx,double my,int b){
   int x=(int)mx-width/2,y=(int)my-height/2;
   if(b!=0)return false;
   if(y>=-83&&y<5&&Math.abs(x)<=147&&Math.abs(x)>=2)school=x>0?1:0;
   if(oldColor<0&&y>=26&&y<46&&x>=-98&&x<100)selected=(x+98)/22;
   if(school>=0&&y>=72&&y<98&&Math.abs(x)<99)ClientPlayNetworking.send(new Msg(0,selected+school*CE.COLORS.length,ticket,3));
   return true;
  }
 }
}
