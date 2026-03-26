package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.util.TickController;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerTickControllerMixin {

    @Unique
    private long tickController$updateTimeStartNanos = 0L;

    @Unique
    private long tickController$saveStartNanos = 0L;

    @Inject(method = "run", at = @At("HEAD"))
    private void tickController$resetClockOnRunStart(CallbackInfo ci) {
        TickController.resetAdjustedClock();
    }

    @Redirect(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;getSystemTimeMillis()J"))
    private long tickController$adjustedServerClock() {
        return TickController.getAdjustedTimeMillis();
    }

    @Redirect(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V"))
    private void tickController$skipSleepDuringWarp(long millis) throws InterruptedException {
        if (!TickController.isWarpActive()) {
            Thread.sleep(millis);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void tickController$onServerTickStart(CallbackInfo ci) {
        TickController.onServerTickStart((MinecraftServer) (Object) this);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void tickController$onServerTickEnd(CallbackInfo ci) {
        TickController.onServerTickEnd((MinecraftServer) (Object) this);
    }

    @Inject(method = "updateTimeLightAndEntities", at = @At("HEAD"))
    private void tickController$profileUpdateTimeStart(CallbackInfo ci) {
        this.tickController$updateTimeStartNanos = System.nanoTime();
    }

    @Inject(method = "updateTimeLightAndEntities", at = @At("RETURN"))
    private void tickController$profileUpdateTimeEnd(CallbackInfo ci) {
        if (this.tickController$updateTimeStartNanos != 0L) {
            TickController.recordSectionNanos(TickController.SECTION_UPDATE_TIME_ENTITIES,
                    System.nanoTime() - this.tickController$updateTimeStartNanos);
            this.tickController$updateTimeStartNanos = 0L;
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/ServerConfigurationManager;saveAllPlayerData()V", shift = At.Shift.BEFORE))
    private void tickController$profileSaveStart(CallbackInfo ci) {
        this.tickController$saveStartNanos = System.nanoTime();
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;saveAllWorlds(ZZ)V", shift = At.Shift.AFTER))
    private void tickController$profileSaveEnd(CallbackInfo ci) {
        if (this.tickController$saveStartNanos != 0L) {
            TickController.recordSectionNanos(TickController.SECTION_SAVE,
                    System.nanoTime() - this.tickController$saveStartNanos);
            this.tickController$saveStartNanos = 0L;
        }
    }
}
