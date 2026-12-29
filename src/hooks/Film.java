package hooks;
import ce.Scene;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Camera.class)
abstract class Film {
 @Shadow(remap=false) private boolean field_18719;
 @Shadow(remap=false) protected abstract void method_19325(float yaw,float pitch);
 @Shadow(remap=false) protected abstract void method_19322(Vec3d pos);
 @Inject(method="method_19321",at=@At("TAIL"),remap=false)
 private void ce$camera(BlockView world,Entity player,boolean third,boolean reversed,float partial,CallbackInfo ci){
  var shot=Scene.camera(player,partial);
  if(shot!=null){field_18719=true;method_19322(shot.eye());method_19325(shot.yaw(),shot.pitch());}
 }
}
@Mixin(net.minecraft.client.render.entity.EntityRenderDispatcher.class)
abstract class Squash{
 @Inject(method="method_3950",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$frame(Entity e,Frustum frustum,double x,double y,double z,CallbackInfoReturnable<Boolean> ci){
  if(Scene.charged(e))ci.setReturnValue(true);
 }
 @Inject(method="method_3954",at=@At("HEAD"),remap=false)
 private void ce$position(Entity e,double x,double y,double z,float yaw,float partial,MatrixStack mat,VertexConsumerProvider v,int light,CallbackInfo ci){
  mat.push();Scene.transform(e,mat,x,y,z,partial);
 }
 @Inject(method="method_3954",at=@At("RETURN"),remap=false)
 private void ce$restore(Entity e,double x,double y,double z,float yaw,float partial,MatrixStack mat,VertexConsumerProvider v,int light,CallbackInfo ci){mat.pop();}
}
@Mixin(GameRenderer.class)
abstract class NoHand{
 @Inject(method="method_3172",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$hand(CallbackInfo ci){if(Scene.active())ci.cancel();}
}
@Mixin(net.minecraft.client.input.KeyboardInput.class)
abstract class Still{
 @Inject(method="method_3129",at=@At("TAIL"),remap=false)
 private void ce$still(CallbackInfo ci){
  if(!Scene.active()&&!ce.Client.stunned())return;
  var a=(net.minecraft.client.input.Input)(Object)this;
  a.movementForward=a.movementSideways=0;a.pressingForward=a.pressingBack=a.pressingLeft=a.pressingRight=a.jumping=a.sneaking=false;
 }
}
@Mixin(net.minecraft.client.gui.hud.InGameHud.class)
abstract class FilmHud{
 @Inject(method="method_1753",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$film(net.minecraft.client.gui.DrawContext d,RenderTickCounter t,CallbackInfo ci){
  if(Scene.active()){Scene.overlay(d);ci.cancel();}
 }
}
@Mixin(net.minecraft.client.render.entity.LivingEntityRenderer.class)
abstract class React{
 @Inject(method="method_4054",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$portrait(net.minecraft.entity.LivingEntity e,float yaw,float partial,MatrixStack mat,VertexConsumerProvider v,int light,CallbackInfo ci){
  if(Scene.portrait(e))ci.cancel();
 }
 @ModifyVariable(method="method_4054",at=@At("HEAD"),argsOnly=true,ordinal=0,remap=false)
 private int ce$lighting(int light,net.minecraft.entity.LivingEntity e,float yaw,float partial,MatrixStack mat,VertexConsumerProvider v,int original){
  return Scene.light(e,light);
 }
 @Inject(method="method_4054",at=@At(value="INVOKE",target="Lnet/minecraft/class_583;method_2819(Lnet/minecraft/class_1297;FFFFF)V",shift=At.Shift.AFTER,remap=false),remap=false)
 private void ce$react(net.minecraft.entity.LivingEntity e,float yaw,float partial,MatrixStack mat,VertexConsumerProvider v,int light,CallbackInfo ci){
  var renderer=(net.minecraft.client.render.entity.LivingEntityRenderer<?,?>)(Object)this;
  Scene.react(e,renderer.getModel());
  ce.Limbs.apply(e.getId(),renderer.getModel());
 }
 @Inject(method="method_4054",at=@At("RETURN"),remap=false)
 private void ce$limbs(CallbackInfo ci){ce.Limbs.restore();
 }
}
