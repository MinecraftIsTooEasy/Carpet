package carpet.mixin;

import carpet.util.MobAI;
import net.minecraft.EntityPlayer;
import net.minecraft.EntityVillager;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityVillager.class)
public class EntityVillagerMixin {

    @Inject(method = "writeEntityToNBT", at = @At("RETURN"))
    private void saveOriginalName(NBTTagCompound tag, CallbackInfo ci) {
        MobAI.preserveName((EntityVillager) (Object) this, tag);
    }

    @Inject(method = "onEntityRightClicked", at = @At("HEAD"), cancellable = true)
    private void displayVillageLinks(EntityPlayer player, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (MobAI.interact((EntityVillager) (Object) this, player, stack)) cir.setReturnValue(true);
    }
}
