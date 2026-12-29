package hooks;
import ce.Hollow;
import net.minecraft.block.*;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(net.minecraft.client.render.chunk.ChunkRendererRegion.class)
abstract class HollowRender {
 @Inject(method="method_8320",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$hide(BlockPos pos,CallbackInfoReturnable<BlockState> ci){
  if(Hollow.air(null,pos))ci.setReturnValue(Blocks.AIR.getDefaultState());
 }
 @Inject(method="method_8316",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$dry(BlockPos pos,CallbackInfoReturnable<net.minecraft.fluid.FluidState> ci){
  if(Hollow.air(null,pos))ci.setReturnValue(net.minecraft.fluid.Fluids.EMPTY.getDefaultState());
 }
}
