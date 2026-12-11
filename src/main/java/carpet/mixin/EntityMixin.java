package carpet.mixin;

import carpet.inventory.FakePlayerContainer;
import carpet.inventory.FakePlayerSettingsContainer;
import carpet.util.FakePlayerClientAccess;
import carpet.util.FakePlayerController;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;
import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin implements FakePlayerClientAccess {

    @Unique
    private boolean carpet$fakePlayer;

    @Override
    public boolean carpet$isFakePlayer() {
        return this.carpet$fakePlayer;
    }

    @Override
    public void carpet$markFakePlayer() {
        this.carpet$fakePlayer = true;
    }

    @Inject(method = "onEntityRightClicked(Lnet/minecraft/EntityPlayer;Lnet/minecraft/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void openFakeInventory(EntityPlayer player, ItemStack heldStack, CallbackInfoReturnable<Boolean> cir) {
        if (player.worldObj.isRemote && carpet$isFakePlayer() && (Object) this != player) {
            // MITE sends the native entity-interaction packet only after client-side success.
            cir.setReturnValue(true);
            return;
        }
        if (player instanceof ServerPlayer viewer && (Object) this instanceof ServerPlayer fake
                && viewer != fake && FakePlayerController.isFakePlayer(fake)) {
            boolean opened = viewer.isSneaking() ? FakePlayerSettingsContainer.open(viewer, fake) : FakePlayerContainer.open(viewer, fake);
            if (opened || viewer.isSneaking()) {
                cir.setReturnValue(true);
            }
        }
    }
}
