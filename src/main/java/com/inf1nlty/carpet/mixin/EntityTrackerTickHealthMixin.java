package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.util.TickController;
import net.minecraft.EntityTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityTracker.class)
public class EntityTrackerTickHealthMixin {

    @Unique
    private long tickController$startNanos = 0L;

    @Inject(method = "updateTrackedEntities", at = @At("HEAD"))
    private void tickController$onTrackerUpdateStart(CallbackInfo ci) {
        this.tickController$startNanos = System.nanoTime();
    }

    @Inject(method = "updateTrackedEntities", at = @At("RETURN"))
    private void tickController$onTrackerUpdateEnd(CallbackInfo ci) {
        if (this.tickController$startNanos != 0L) {
            TickController.recordSectionNanos(TickController.SECTION_ENTITY_TRACKER,
                    System.nanoTime() - this.tickController$startNanos);
            this.tickController$startNanos = 0L;
        }
    }
}
