package hooks;
import java.util.*;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(QuadrupedEntityModel.class)
public interface Legs{
 @Accessor(value="field_27478",remap=false) ModelPart ce$rf();
 @Accessor(value="field_27479",remap=false) ModelPart ce$lf();
 @Accessor(value="field_27476",remap=false) ModelPart ce$rh();
 @Accessor(value="field_27477",remap=false) ModelPart ce$lh();
}
