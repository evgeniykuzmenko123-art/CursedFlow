package ce;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.math.RotationAxis;
import static java.lang.Math.*;

final class DomainIntro {
 static double ease(double x){x=Math.clamp(x,0,1);return x*x*x*(x*(6*x-15)+10);}
 static boolean draw(DrawContext d,float delta){
  var player=Client.mc().player;
  var f=VoidFX.fields.get(player.getId());
  if(f==null||f.pulse.rank()>0||!f.intro||f.elapsed>=36)return false;
  boolean red=f.pulse.id()==12;
  double t=f.elapsed+delta,in=ease(t/7),out=ease((t-27)/9);
  float open=(float)(in*(1-out));
  int w=d.getScaledWindowWidth(),h=d.getScaledWindowHeight();
  var s=d.getMatrices();
  d.fill(0,0,w,h,((int)(80*open)<<24)|0x090220);
  s.push();
  s.translate(w*.5,h*.37,230);
  s.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-7));
  float k=min(w/640f,h/325f);
  s.scale(k,k*max(.005f,open),k);
  int edge=(int)(w/k/2)+40;
  d.fill(-edge,-76,edge,76,0xff09051d);
  d.fill(-edge,-73,edge,73,0xffedfbff);
  d.fillGradient(-edge,-69,edge,69,red?0xff721028:0xff241457,red?0xff170306:0xff04081c);
  // Light trails converge on the silhouette.
  for(int i=0;i<230;i++){
   double v=(i*.618034+t*.019)%1;
   int x=(int)(v*v*edge),y=(int)(sin(i*47.13)*v*64);
   int len=1+(int)(v*(i%6==0?86:13));
   int col=red?(i%4==0?0xffffbd5c:0xff9e162f):i%5==0?0xffb6ecff:i%3==0?0xff806cff:0xff414697;
   d.fill(i%2==0?x:-x-len,y,i%2==0?x+len:-x,y+1,col);
  }
  for(int j=0;j<3;j++)for(int i=-67;i<=67;i++){
   double a=sqrt(1-i*i/4900.);
   int x=(int)((75+j*10)*a+6*sin(i*.1+t*.23+j));
   d.fill(-x-3,i,-x,i+1,red?0xffff4935:j==0?0xffdfffff:0xff6088f7);
   d.fill(x,i,x+3,i+1,red?0xffff4935:j==0?0xffdfffff:0xff6088f7);
  }
  d.draw();
  com.mojang.blaze3d.systems.RenderSystem.setShaderLights(new org.joml.Vector3f(-.38f,-.45f,.82f),new org.joml.Vector3f(.68f,.32f,.48f));
  try{portrait(d,player,t,f);}finally{DiffuseLighting.enableGuiDepthLighting();}
  s.translate(0,0,100);
  title(d,"DOMAIN EXPANSION",(float)(-130-160*(1-in)+out*100),-72,1.95f,0xffffffff);
  title(d,red?"MALEVOLENT SHRINE":"UNLIMITED VOID",(float)(125+175*(1-ease((t-2)/6))-out*100),70,red?2.12f:2.45f,red?0xffffb478:0xffbdf6ff);
  s.pop();
  double flash=max(0,1-abs(t-34)/2);
  if(flash>0)d.fill(0,0,w,h,((int)(155*flash)<<24)|0xe9faff);
  return true;
 }
 static void title(DrawContext d,String text,float x,float y,float size,int color){
  var s=d.getMatrices();s.push();s.translate(x,y,0);s.scale(size,size,1);
  var font=Client.mc().textRenderer;
  int left=-font.getWidth(text)/2;
  d.fill(left-3,-6,-left+3,5,0xff0b061c);
  for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)if(i!=0||j!=0)
   d.drawText(font,text,left+i,j-4,0xff09051b,false);
  d.drawText(font,text,left,-4,color,false);s.pop();
 }
 static void portrait(DrawContext d,AbstractClientPlayerEntity player,double t,VoidFX.Field field){
  var skin=player.getSkinTextures();
  boolean slim=skin.model()==SkinTextures.Model.SLIM;
  if(field.model==null){
   var root=Client.mc().getEntityModelLoader().getModelPart(slim?EntityModelLayers.PLAYER_SLIM:EntityModelLayers.PLAYER);
   field.model=new PlayerEntityModel<AbstractClientPlayerEntity>(root,slim);
  }
  var model=field.model;
  var s=d.getMatrices();
  s.push();
  s.translate(12+26*(1-ease(t/13)),30+6*(1-ease(t/14))-3*sin(PI*t/36),22);
  float size=(float)(163+10*ease(t/30));
  s.scale(size,size,-size);
  s.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)(16-12*ease(t/19)+6*ease((t-22)/10))));
  model.head.yaw=(float)(.51-.62*ease(t/22));model.head.pitch=(float)(.18-.32*ease((t-3)/14)+.2*ease((t-21)/10));
  model.body.yaw=(float)(.43-.57*ease(t/21));model.jacket.copyTransform(model.body);
  model.hat.copyTransform(model.head);
  var arm=model.rightArm;
  arm.pitch=(float)(-1.21-1.43*ease(t/16)+1.39*ease((t-23)/11));
  arm.roll=(float)(-.42+.39*ease(t/19)-.32*ease((t-22)/11));arm.yaw=(float)(.34-.29*ease(t/18));
  arm.pivotZ=-3;arm.pivotY=1;
  model.rightSleeve.copyTransform(arm);
  if(field.pulse.id()==12)OpenShrine.sign(model,ease(t/18));
  var buffer=d.getVertexConsumers().getBuffer(RenderLayer.getEntityTranslucent(skin.texture()));
  int light=15728880,uv=OverlayTexture.DEFAULT_UV;
  s.push();s.scale(1,.245f,1);
  model.body.render(s,buffer,light,uv);model.jacket.render(s,buffer,light,uv);s.pop();
  model.head.render(s,buffer,light,uv);model.hat.render(s,buffer,light,uv);
  if(field.pulse.id()==12){model.leftArm.render(s,buffer,light,uv);model.leftSleeve.render(s,buffer,light,uv);}
  arm.render(s,buffer,light,uv);model.rightSleeve.render(s,buffer,light,uv);
  d.draw();s.pop();
 }
}
