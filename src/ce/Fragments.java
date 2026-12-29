package ce;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.*;
import net.minecraft.util.math.*;
import net.minecraft.client.render.OverlayTexture;
final class Fragments {
 static final ArrayDeque<Fragments> live=new ArrayDeque<>();
 final Vec3d center,start;
 final BlockState state;
 final int type,life;
 final double spin;
 int age;
 Fragments(Terrain.Debris fx,Terrain.Piece piece){
  center=fx.point();start=piece.pos().toCenterPos();state=Block.getStateFromRawId(piece.state());type=fx.kind();
  life=type==3?11:type==4?15:5;spin=(piece.pos().asLong()&1)==0?1:-1;
 }
 static void receive(Terrain.Debris msg){
  for(var piece:msg.blocks()){
   if(live.size()>=256)live.removeFirst();
   live.addLast(new Fragments(msg,piece));
  }
 }
 static void tick(){live.removeIf(f->++f.age>=f.life);}
 static Vec3d travel(Vec3d from,Vec3d at,int type,double spin,double t){
  Vec3d ray=from.subtract(at);
  if(type==3)return at.add(ray.rotateY((float)(spin*t*t*2.6)).multiply(1-t*t)).add(0,Math.sin(Math.PI*t)*.9,0);
  if(type==4)return from.add(ray.normalize().multiply(t*3.5)).add(0,6*t-5*t*t,0);
  return from.lerp(at,t*t*.45);
 }
 static void draw(WorldRenderContext ctx){
  var stack=ctx.matrixStack();var consumers=ctx.consumers();
  if(live.isEmpty()||stack==null||consumers==null)return;
  var cam=ctx.camera().getPos();float partial=ctx.tickCounter().getTickDelta(false);
  var renderer=Client.mc().getBlockRenderManager();
  for(var f:live){
   float t=Math.min(1,(f.age+partial)/f.life);
   Vec3d pos=travel(f.start,f.center,f.type,f.spin,t).subtract(cam);
   if(pos.lengthSquared()<.45)continue;
   float scale=(1-t*t)*(f.type==3?.93f:f.type==4?.58f:.69f);
   stack.push();stack.translate(pos.x,pos.y,pos.z);
   stack.multiply(RotationAxis.POSITIVE_Y.rotation((float)(t*f.spin*5)));
   stack.multiply(RotationAxis.POSITIVE_X.rotation((float)(t*f.spin*3)));
   stack.scale(scale,scale,scale);stack.translate(-.5,-.5,-.5);
   renderer.renderBlockAsEntity(f.state,stack,consumers,15728880,OverlayTexture.DEFAULT_UV);
   stack.pop();
  }
 }
}
