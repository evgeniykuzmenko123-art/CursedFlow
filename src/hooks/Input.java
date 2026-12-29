package hooks;
import ce.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(MinecraftClient.class)
abstract class Input {
 @Inject(method="method_1536",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$attack(CallbackInfoReturnable<Boolean> ci){if(Scene.active()||Client.stunned())ci.setReturnValue(false);}
 @Inject(method="method_1590",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$dig(boolean active,CallbackInfo ci){if(Scene.active()||Client.stunned())ci.cancel();}
 @Inject(method="method_1508",at=@At("HEAD"),remap=false)
 private void ce$keys(CallbackInfo ci){Client.keys();}
 @Inject(method={"method_1583","method_1511"},at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$use(CallbackInfo ci){if(Client.active()||Client.stunned())ci.cancel();}
}
@Mixin(Mouse.class)
abstract class Scroll{
 @org.spongepowered.asm.mixin.Shadow(remap=false) private double field_1789;
 @org.spongepowered.asm.mixin.Shadow(remap=false) private double field_1787;
 @Inject(method="method_1606",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$mouse(double dt,CallbackInfo ci){if(Scene.active()){field_1789=field_1787=0;ci.cancel();}}
 @Inject(method="method_1598",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$scroll(long w,double x,double y,CallbackInfo ci){if(Client.active()&&MinecraftClient.getInstance().currentScreen==null)ci.cancel();}
}
@Mixin(InGameHud.class)
abstract class Bar{
 @Inject(method="method_1759",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$bar(DrawContext d,RenderTickCounter t,CallbackInfo ci){if(Client.active()){Client.bar(d);ci.cancel();}}
}
@Mixin(PlayerEntityRenderer.class)
abstract class Sleeve{
 @Inject(method="method_23205",at=@At("TAIL"),remap=false)
 private void ce$arm(MatrixStack s,VertexConsumerProvider v,int l,AbstractClientPlayerEntity p,ModelPart arm,ModelPart sleeve,CallbackInfo ci){
  Aura.outline(s,v,p,arm);
  Aura.draw(s,v,p,sleeve);
 }
}
@Mixin(net.minecraft.client.render.entity.model.PlayerEntityModel.class)
abstract class Gestures{
 @Inject(method="method_17087",at=@At("TAIL"),remap=false)
 private void ce$cast(net.minecraft.entity.LivingEntity p,float a,float b,float c,float d,float e,CallbackInfo ci){
  CastPose.arms((net.minecraft.client.render.entity.model.PlayerEntityModel<?>)(Object)this,p,c);
 }
}
@Mixin(net.minecraft.client.render.item.HeldItemRenderer.class)
abstract class FirstCast{
 @Inject(method="method_3219",at=@At("HEAD"),remap=false)
 private void ce$start(MatrixStack s,VertexConsumerProvider v,int light,float equip,float swing,net.minecraft.util.Arm arm,CallbackInfo ci){
  s.push();CastPose.first(s,arm);
 }
 @Inject(method="method_3219",at=@At("RETURN"),remap=false)
 private void ce$finish(MatrixStack s,VertexConsumerProvider v,int light,float equip,float swing,net.minecraft.util.Arm arm,CallbackInfo ci){s.pop();}
}
