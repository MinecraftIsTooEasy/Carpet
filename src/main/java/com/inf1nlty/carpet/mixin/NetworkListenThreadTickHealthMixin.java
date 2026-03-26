package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.util.TickController;
import net.minecraft.NetworkListenThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetworkListenThread.class)
public class NetworkListenThreadTickHealthMixin {

    @Unique
    private long tickController$startNanos = 0L;

    @Inject(method = "networkTick", at = @At("HEAD"))
    private void tickController$onNetworkTickStart(CallbackInfo ci) {
        this.tickController$startNanos = System.nanoTime();
    }

    @Inject(method = "networkTick", at = @At("RETURN"))
    private void tickController$onNetworkTickEnd(CallbackInfo ci) {
        if (this.tickController$startNanos != 0L) {
            TickController.recordSectionNanos(TickController.SECTION_NETWORK,
                    System.nanoTime() - this.tickController$startNanos);
            this.tickController$startNanos = 0L;
        }
    }
}
