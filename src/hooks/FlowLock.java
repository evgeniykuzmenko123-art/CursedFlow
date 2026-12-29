package hooks;
import net.minecraft.server.network.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(ServerPlayNetworkHandler.class)
abstract class FlowLock {
 @Shadow(remap=false) public ServerPlayerEntity field_14140;
 @Inject(method={"method_12062","method_12066","method_12046","method_12065"},at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$lock(CallbackInfo ci){
  if(field_14140.getServer().isOnThread()&&ce.Flow.blocked(field_14140))ci.cancel();
 }
}
