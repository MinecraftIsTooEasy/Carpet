package carpet.mixin;

import carpet.util.TickController;
import carpet.util.FakePlayerController;
import carpet.util.CarpetProfiler;
import carpet.util.HopperCounters;
import carpet.util.SpawnReporter;
import carpet.util.CarpetRules;
import carpet.util.MobAI;
import carpet.logging.LoggerRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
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
        CarpetRules.resetTemporary();
        MobAI.clear();
        TickController.resetAdjustedClock();
        FakePlayerController.reset();
        CarpetProfiler.reset();
        TickController.resetHealthReport();
        SpawnReporter.reset();
        LoggerRegistry.reset();
        HopperCounters.reset(null);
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

    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;tick()V"))
    private void profileCompleteTick(MinecraftServer server, Operation<Void> original) {
        CarpetProfiler.beginTick();
        LoggerRegistry.beginTick();
        try {
            original.call(server);
        } finally {
            SpawnReporter.tick();
            CarpetProfiler.endTick();
            LoggerRegistry.endTick(server);
        }
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void stopFakeEatingBeforeSave(CallbackInfo ci) {
        FakePlayerController.stopEating();
    }

    @Inject(method = "stopServer", at = @At("RETURN"))
    private void clearFakePlayers(CallbackInfo ci) {
        CarpetRules.resetTemporary();
        MobAI.clear();
        FakePlayerController.reset();
        CarpetProfiler.reset();
        TickController.resetHealthReport();
        SpawnReporter.reset();
        LoggerRegistry.reset();
        HopperCounters.reset(null);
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
