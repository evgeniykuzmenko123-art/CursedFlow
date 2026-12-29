package hooks;
import ce.Hollow;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.chunk.*;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(World.class)
abstract class HollowWorld {
 @Inject(method="method_8320",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$air(BlockPos pos,CallbackInfoReturnable<BlockState> ci){
  if(Hollow.air((World)(Object)this,pos))ci.setReturnValue(Blocks.AIR.getDefaultState());
 }
 @Inject(method="method_8316",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$dry(BlockPos pos,CallbackInfoReturnable<FluidState> ci){
  if(Hollow.air((World)(Object)this,pos))ci.setReturnValue(Fluids.EMPTY.getDefaultState());
 }
 @Inject(method="method_8321",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$storage(BlockPos pos,CallbackInfoReturnable<BlockEntity> ci){
  if(Hollow.air((World)(Object)this,pos))ci.setReturnValue(null);
 }
 @Inject(method="method_30092",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$keep(BlockPos pos,BlockState state,int flags,int depth,CallbackInfoReturnable<Boolean> ci){
  World w=(World)(Object)this;
  if(!w.isClient&&Hollow.air(w,pos))ci.setReturnValue(false);
 }
 @Redirect(method="method_18471",at=@At(value="INVOKE",target="Lnet/minecraft/class_5562;method_31703()V",remap=false),remap=false)
 private void ce$pause(BlockEntityTickInvoker ticker){
  if(!Hollow.air((World)(Object)this,ticker.getPos()))ticker.tick();
 }
}

@Mixin(BlockCollisionSpliterator.class)
abstract class HollowSpace {
 @Redirect(method="computeNext",at=@At(value="INVOKE",target="Lnet/minecraft/class_1922;method_8320(Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;",remap=false),remap=false)
 private BlockState ce$pass(BlockView chunk,BlockPos pos){
  if(chunk instanceof WorldChunk wc&&Hollow.air(wc.getWorld(),pos))return Blocks.AIR.getDefaultState();
  return chunk.getBlockState(pos);
 }
}

@Mixin(ServerWorld.class)
abstract class HollowTicks {
 @Inject(method="method_14189",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$block(BlockPos p,Block b,CallbackInfo ci){
  var w=(ServerWorld)(Object)this;
  if(Hollow.air(w,p)){w.scheduleBlockTick(p,b,1);ci.cancel();}
 }
 @Inject(method="method_14171",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$fluid(BlockPos p,Fluid f,CallbackInfo ci){
  var w=(ServerWorld)(Object)this;
  if(Hollow.air(w,p)){w.scheduleFluidTick(p,f,1);ci.cancel();}
 }
}
