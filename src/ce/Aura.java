package ce;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.*;

public class Aura extends FeatureRenderer<AbstractClientPlayerEntity,PlayerEntityModel<AbstractClientPlayerEntity>>{
 Aura(PlayerEntityRenderer r){super(r);}
 public void render(MatrixStack s,VertexConsumerProvider v,int l,AbstractClientPlayerEntity p,float a,float b,float c,float d,float e,float f){
  var m=getContextModel();boolean r=p.getMainArm()==Arm.RIGHT;
  outline(s,v,p,m.head,m.body,m.leftArm,m.rightArm,m.leftLeg,m.rightLeg);
  var clip=FlowFX.clips.get(p.getId());
  if(clip!=null)sign(s,v,p,m.rightArm,(float)(1-FlowFX.drop(clip.time)));
  else draw(s,v,p,r?m.rightSleeve:m.leftSleeve);
 }
 static void sign(MatrixStack s,VertexConsumerProvider v,AbstractClientPlayerEntity player,ModelPart arm,float k){
  if(k<.05f||player.isInvisible())return;
  var buf=v.getBuffer(RenderLayer.getEntityTranslucent(player.getSkinTextures().texture()));
  s.push();arm.rotate(s);s.scale(.0625f,.0625f,.0625f);
  s.translate(player.getSkinTextures().model()==net.minecraft.client.util.SkinTextures.Model.SLIM?-.5:-1,9.7,0);
  for(int i:new int[]{-1,1}){
   s.push();s.translate(i*.58,0,i*.53);
   s.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotation(i*.32f));
   for(int corner:SIDES){
    float x=(corner&1)==0?-.46f:.46f;
    float y=(corner&2)==0?0:k*3.35f;
    float z=(corner&4)==0?-.46f:.46f;
    point(buf,s.peek(),x,y,z,(45.5f+i*.55f)/64f,30.5f/64f,i==1?0xffffffff:0xffddcfec);
   }
   s.pop();
  }
  s.pop();
 }
 public static void draw(MatrixStack s,VertexConsumerProvider v,AbstractClientPlayerEntity p,ModelPart part){
  var msg=CE.view.get(p.getId());if(msg==null||((msg.bits()&4)==0&&!Scene.charged(p)))return;
  boolean visible=part.visible;part.visible=true;
  for(int i=0;i<2;i++){
   float k=1.03f+i*.07f+.018f*(float)Math.sin(Util.getMeasuringTimeMs()*.01);
   s.push();s.translate(part.pivotX/16f,part.pivotY/16f,part.pivotZ/16f);s.scale(k,k,k);s.translate(-part.pivotX/16f,-part.pivotY/16f,-part.pivotZ/16f);
   part.render(s,v.getBuffer(RenderLayer.getEntityTranslucent(Identifier.of("ce","textures/shell.png"))),15728880,OverlayTexture.DEFAULT_UV,msg.color()|(i==0?0x60000000:0x30000000));
   s.pop();
  }
  part.visible=visible;
  flames(s,v,p,part,msg.color());
 }
 static final Identifier FIRE=Identifier.of("ce","textures/particle/flame.png");
 static final Identifier WHITE=Identifier.of("ce","textures/shell.png");
 // Draw only the inner faces of the expanded boxes. The player model hides their centres.
 public static void outline(MatrixStack s,VertexConsumerProvider v,AbstractClientPlayerEntity p,ModelPart... parts){
  var msg=CE.view.get(p.getId());
  if(msg==null||(msg.bits()&2)==0||p.isInvisible()||p.isSpectator())return;
  var buf=v.getBuffer(RenderLayer.getEntityTranslucentCull(WHITE));
  int rgb=msg.color()&0xffffff;
  float pulse=(float)Math.sin(Util.getMeasuringTimeMs()*.006);
  for(var part:parts){
   if(!part.visible)continue;
   part.forEachCuboid(s,(m,path,index,c)->{
    float pad=.44f+.045f*pulse;
    if(c.maxX-c.minX>=7&&c.maxY-c.minY<=9)pad+=.2f;
    hull(buf,m,c,pad+.22f,rgb|0x37000000);
    hull(buf,m,c,pad,Glyph.mix(rgb,0xffffff,17)&0xffffff|0x9a000000);
   });
  }
 }
 static final int[] SIDES={0,1,3,2, 4,6,7,5, 0,2,6,4, 1,5,7,3, 0,4,5,1, 2,3,7,6};
 static void hull(VertexConsumer buf,MatrixStack.Entry m,ModelPart.Cuboid c,float delta,int color){
  for(int corner:SIDES){
   float x=(corner&1)==0?c.minX-delta:c.maxX+delta;
   float y=(corner&2)==0?c.minY-delta:c.maxY+delta;
   float z=(corner&4)==0?c.minZ-delta:c.maxZ+delta;
   point(buf,m,x/16f,y/16f,z/16f,.5f,.5f,color);
  }
 }
 static void flames(MatrixStack s,VertexConsumerProvider v,AbstractClientPlayerEntity p,ModelPart part,int rgb){
  boolean slim=p.getSkinTextures().model()==net.minecraft.client.util.SkinTextures.Model.SLIM;
  float sign=p.getMainArm()==Arm.RIGHT?-1:1;
  s.push();part.rotate(s);s.scale(.0625f,.0625f,.0625f);s.translate(sign*(slim?.5f:1f),0,0);
  var buffer=v.getBuffer(RenderLayer.getEntityTranslucent(FIRE));
  double time=Util.getMeasuringTimeMs()*.004;
  for(int face=0;face<4;face++){
   s.push();s.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(face*90));
   float depth=slim&&face%2==1?1.86f:2.36f;
   for(int j=0;j<5;j++){
    double phase=time+face*1.85+j*2.41;
    float u=(float)(phase/(Math.PI*2)%1);
    float x=(float)(Math.sin(phase)*.46+(j%2==0?-.95:.95));
    float y=10.6f-j*2.18f-u*1.55f;
    float w=1.35f+.55f*(float)Math.cos(phase*2);
    float height=2.3f+1.85f*(float)Math.sin(Math.PI*u);
    float z=depth+.25f*u;
    int color=rgb|((int)(238*Math.sin(Math.PI*u))<<24);
    var m=s.peek();
    float dx=.55f*(float)Math.cos(phase);
    point(buffer,m,x-w,y,z,0,1,color);
    point(buffer,m,x+w,y,z,1,1,color);
    point(buffer,m,x+w+dx,y-height,z+1.15f,1,0,color);
    point(buffer,m,x-w+dx,y-height,z+1.15f,0,0,color);
   }
   s.pop();
  }
  s.pop();
 }
 static void point(VertexConsumer b,MatrixStack.Entry m,float x,float y,float z,float u,float v,int color){
  b.vertex(m,x,y,z).color(color).texture(u,v).overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(m,0,0,1);
 }
}
