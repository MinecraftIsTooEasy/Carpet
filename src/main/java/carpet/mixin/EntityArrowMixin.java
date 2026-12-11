package carpet.mixin;

import carpet.logging.TrajectoryLog;
import net.minecraft.EntityArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityArrow.class)
public class EntityArrowMixin {

    @Shadow private boolean inGround;

    @Inject(method = "onUpdate", at = @At("RETURN"))
    private void finishTrajectoryOnHit(CallbackInfo ci) {
        if (this.inGround) {
            TrajectoryLog.finish((EntityArrow) (Object) this);
        }
    }
}
