package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.util.TickController;
import net.minecraft.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldServer.class)
public class WorldServerTickControllerMixin {

    @Unique
    private long tickController$worldTickStartNanos = 0L;

    @Unique
    private long tickController$entityTickStartNanos = 0L;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tickController$onWorldTickStart(CallbackInfo ci) {
        if (!TickController.shouldProcessWorldTickThisServerTick()) {
            ci.cancel();
            return;
        }
        this.tickController$worldTickStartNanos = System.nanoTime();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void tickController$onWorldTickEnd(CallbackInfo ci) {
        if (this.tickController$worldTickStartNanos != 0L) {
            TickController.recordSectionNanos(TickController.SECTION_WORLD_TICK,
                    System.nanoTime() - this.tickController$worldTickStartNanos);
            this.tickController$worldTickStartNanos = 0L;
        }
    }

    @Inject(method = "updateEntities", at = @At("HEAD"), cancellable = true)
    private void tickController$onUpdateEntitiesStart(CallbackInfo ci) {
        if (!TickController.shouldProcessWorldTickThisServerTick()) {
            ci.cancel();
            return;
        }
        this.tickController$entityTickStartNanos = System.nanoTime();
    }

    @Inject(method = "updateEntities", at = @At("RETURN"))
    private void tickController$onUpdateEntitiesEnd(CallbackInfo ci) {
        if (this.tickController$entityTickStartNanos != 0L) {
            TickController.recordSectionNanos(TickController.SECTION_WORLD_ENTITIES,
                    System.nanoTime() - this.tickController$entityTickStartNanos);
            this.tickController$entityTickStartNanos = 0L;
        }
    }
}
