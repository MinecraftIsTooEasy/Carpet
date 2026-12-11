package carpet.mixin;

import carpet.util.MobAI;
import carpet.util.VillageAccess;
import net.minecraft.Vec3;
import net.minecraft.Village;
import net.minecraft.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Village.class)
public abstract class VillageMixin implements VillageAccess {

    @Shadow private World worldObj;

    @Override
    @Accessor("numIronGolems")
    public abstract int carpet$getGolemCount();

    @Inject(method = "tryGetIronGolemSpawningLocation", at = @At("RETURN"))
    private void showGolemAttempt(int x, int y, int z, int width, int height, int depth, CallbackInfoReturnable<Vec3> cir) {
        MobAI.golemAttempt(this.worldObj, (Village) (Object) this, cir.getReturnValue());
    }
}
