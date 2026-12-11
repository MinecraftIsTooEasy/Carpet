package carpet.mixin;

import carpet.inventory.FakePlayerSettingsContainer;
import carpet.inventory.FakePlayerContainer;
import net.minecraft.NetServerHandler;
import net.minecraft.Packet102WindowClick;
import net.minecraft.Packet81RightClick;
import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetServerHandler.class)
public abstract class NetServerHandlerMixin {

    @Shadow public ServerPlayer playerEntity;

    @Inject(method = "handleRightClick(Lnet/minecraft/Packet81RightClick;)V", at = @At("HEAD"), cancellable = true)
    private void cancelItemUseWhileViewingSettings(Packet81RightClick packet, CallbackInfo ci) {
        if (this.playerEntity.openContainer instanceof FakePlayerSettingsContainer) {
            ci.cancel();
        }
    }

    @Inject(method = "handleWindowClick(Lnet/minecraft/Packet102WindowClick;)V", at = @At("HEAD"), cancellable = true)
    private void closeInvalidFakeInventory(Packet102WindowClick packet, CallbackInfo ci) {
        if (this.playerEntity.openContainer instanceof FakePlayerSettingsContainer menu) {
            if (!menu.canInteractWith(this.playerEntity)) {
                this.playerEntity.closeScreen();
            } else {
                // Menu actions use a slot-intent packet; never execute vanilla item transactions here.
                this.playerEntity.sendContainerToPlayer(menu);
            }
            ci.cancel();
            return;
        }
        if (this.playerEntity.openContainer instanceof FakePlayerContainer container && !container.canInteractWith(this.playerEntity)) {
            this.playerEntity.closeScreen();
            ci.cancel();
        }
    }
}
