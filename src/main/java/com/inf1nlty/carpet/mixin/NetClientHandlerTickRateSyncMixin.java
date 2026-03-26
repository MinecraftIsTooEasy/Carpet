package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.util.ClientTickRateState;
import com.inf1nlty.carpet.util.TickRateSyncNetwork;
import net.minecraft.NetClientHandler;
import net.minecraft.Packet250CustomPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetClientHandler.class)
public class NetClientHandlerTickRateSyncMixin {

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void carpet$handleTickRatePayload(Packet250CustomPayload packet, CallbackInfo ci) {
        if (!TickRateSyncNetwork.CHANNEL.equals(packet.channel)) {
            return;
        }

        ClientTickRateState.setTimerSpeed(TickRateSyncNetwork.decodeClientTimerSpeed(packet.data));
        ci.cancel();
    }
}
