package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.network.S2C.S2CTickStatePacket;
import com.inf1nlty.carpet.util.TickController;
import moddedmite.rustedironcore.network.Network;
import net.minecraft.INetworkManager;
import net.minecraft.ServerConfigurationManager;
import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerConfigurationManager.class)
public class ServerConfigurationManagerClientRateSyncMixin {

    @Inject(method = "initializeConnectionToPlayer", at = @At("RETURN"))
    private void carpet$syncClientRateOnJoin(INetworkManager networkManager, ServerPlayer player, CallbackInfo ci) {
        Network.sendToClient(player, new S2CTickStatePacket(
                (float) TickController.getTargetTps(),
                TickController.getClientTimerSpeed(),
                TickController.isClientRateAutoSync()
        ));
    }
}
