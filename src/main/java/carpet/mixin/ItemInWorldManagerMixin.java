package carpet.mixin;

import carpet.helpers.ToolDurabilityProtection;
import carpet.util.FakePlayerController;
import net.minecraft.ItemInWorldManager;
import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemInWorldManager.class)
public abstract class ItemInWorldManagerMixin {

    @Shadow public ServerPlayer thisPlayerMP;

    @Inject(method = "tryHarvestBlock(III)Z", at = @At("HEAD"), cancellable = true)
    private void protectToolBeforeHarvest(int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        // Native tree felling recursively harvests more blocks during the same commanded action.
        if (FakePlayerController.isExecutingAction(this.thisPlayerMP) && !ToolDurabilityProtection.canMine(this.thisPlayerMP, x, y, z)) {
            cir.setReturnValue(false);
        }
    }
}
