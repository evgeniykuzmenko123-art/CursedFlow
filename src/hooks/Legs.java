package hooks;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(QuadrupedEntityModel.class)
public interface Legs{
 @Accessor("rightFrontLeg") ModelPart ce$rf();
 @Accessor("leftFrontLeg") ModelPart ce$lf();
 @Accessor("rightHindLeg") ModelPart ce$rh();
 @Accessor("leftHindLeg") ModelPart ce$lh();
}
