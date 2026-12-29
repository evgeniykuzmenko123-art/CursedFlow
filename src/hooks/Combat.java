package hooks; import ce.CE;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin({LivingEntity.class,PlayerEntity.class})
abstract class Combat {
 @ModifyVariable(method="method_6074",at=@At("HEAD"),argsOnly=true,ordinal=0,remap=false)
 private float ce$modify(float amount,DamageSource source,float original){return CE.damage((LivingEntity)(Object)this,source,amount);}
}
@Mixin(PlayerEntity.class)
abstract class Hand {
 @Inject(method="method_6118",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$empty(EquipmentSlot slot,CallbackInfoReturnable<ItemStack> ci){
  if(slot==EquipmentSlot.MAINHAND&&CE.locked((PlayerEntity)(Object)this))ci.setReturnValue(ItemStack.EMPTY);
 }
}
@Mixin(LivingEntity.class)
abstract class Shield {
 @Inject(method="method_5643",at=@At(value="INVOKE",target="Lnet/minecraft/class_1309;method_6078(Lnet/minecraft/class_1282;)V",remap=false),cancellable=true,remap=false)
 private void ce$fatal(DamageSource d,float amount,CallbackInfoReturnable<Boolean> ci){
  if(ce.Finish.begin((LivingEntity)(Object)this,d))ci.setReturnValue(true);
 }
 @Inject(method="method_5643",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$guard(DamageSource d,float amount,CallbackInfoReturnable<Boolean> ci){
  if(ce.Domain.immune(this)||ce.Finish.held((LivingEntity)(Object)this)||ce.Infinity.block(this,d))ci.setReturnValue(false);
 }
}
@Mixin(net.minecraft.server.network.ServerPlayerEntity.class)
abstract class FlightSave {
 @Inject(method="method_5652",at=@At("TAIL"),remap=false)
 private void ce$flightSave(net.minecraft.nbt.NbtCompound n,CallbackInfo ci){ce.Infinity.save(this,n);}
}

@Mixin(net.minecraft.server.world.ServerWorld.class)
abstract class HoldMob {
 @Inject(method="method_18762",at=@At("HEAD"),cancellable=true,remap=false)
 private void ce$hold(Entity e,CallbackInfo ci){if(ce.Finish.held(e)||ce.Domain.hold(e))ci.cancel();}
}
