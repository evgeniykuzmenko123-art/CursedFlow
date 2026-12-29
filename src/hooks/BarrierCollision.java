package hooks;
import ce.Barrier;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.CollisionView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CollisionView.class)
interface BarrierCollision {
 @Inject(method="method_20812",at=@At("RETURN"),cancellable=true,remap=false)
 default void ce$blocks(Entity entity, Box box, CallbackInfoReturnable<Iterable<VoxelShape>> ci){
  if(entity==null||entity.isSpectator()||entity.getWorld()!=(Object)this)return;
  var extra=Barrier.collisions(entity,box);
  if(extra!=null)ci.setReturnValue(com.google.common.collect.Iterables.concat(ci.getReturnValue(),extra));
 }
}
