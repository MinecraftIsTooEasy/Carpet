package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.util.TickController;
import net.minecraft.ServerConfigurationManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerConfigurationManager.class)
public class ServerConfigurationManagerTickHealthMixin {

    @Unique
    private long tickController$startNanos = 0L;

    @Inject(method = "sendPlayerInfoToAllPlayers", at = @At("HEAD"))
    private void tickController$onPlayersUpdateStart(boolean immediate, CallbackInfo ci) {
        this.tickController$startNanos = System.nanoTime();
    }

    @Inject(method = "sendPlayerInfoToAllPlayers", at = @At("RETURN"))
    private void tickController$onPlayersUpdateEnd(boolean immediate, CallbackInfo ci) {
        if (this.tickController$startNanos != 0L) {
            TickController.recordSectionNanos(TickController.SECTION_PLAYERS,
                    System.nanoTime() - this.tickController$startNanos);
            this.tickController$startNanos = 0L;
        }
    }
}
