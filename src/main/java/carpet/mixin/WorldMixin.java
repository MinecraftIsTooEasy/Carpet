package carpet.mixin;

import carpet.logging.TrajectoryLog;
import carpet.util.CarpetProfiler;
import carpet.util.MobAI;
import carpet.util.SpawnDiagnostics;
import carpet.util.DrawContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.Entity;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public class WorldMixin {

    @Inject(method = {"notifyBlocksOfNeighborChange(IIII)V", "notifyBlocksOfNeighborChange(IIIII)V", "notifyBlockOfNeighborChange(IIII)V"}, at = @At("HEAD"), cancellable = true)
    private void skipBuildingNeighborUpdates(CallbackInfo ci) {
        if (DrawContext.skipUpdates()) ci.cancel();
    }

    @Inject(method = "spawnEntityInWorld", at = @At("HEAD"), cancellable = true)
    private void preventDiagnosticSpawns(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (SpawnDiagnostics.isProbing()) cir.setReturnValue(false);
    }

    @Inject(method = "onEntityRemoved", at = @At("HEAD"))
    private void discardTrajectory(Entity entity, CallbackInfo ci) {
        TrajectoryLog.removed(entity);
    }

    @WrapOperation(method = {"updateEntityWithOptionalForce", "updateEntities"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/Entity;onUpdate()V"))
    private void profileEntity(Entity entity, Operation<Void> original) {
        MobAI.update(entity);
        long start = entity instanceof ServerPlayer ? 0 : CarpetProfiler.startSection(entity.worldObj);
        TrajectoryLog.beforeTick(entity);
        try {
            original.call(entity);
        } finally {
            CarpetProfiler.finish(entity, start);
            TrajectoryLog.afterTick(entity);
        }
    }

    @WrapOperation(method = "updateEntityWithOptionalForce", at = @At(value = "INVOKE", target = "Lnet/minecraft/Entity;updateRidden()V"))
    private void profilePassenger(Entity entity, Operation<Void> original) {
        MobAI.update(entity);
        long start = entity instanceof ServerPlayer ? 0 : CarpetProfiler.startSection(entity.worldObj);
        try {
            original.call(entity);
        } finally {
            CarpetProfiler.finish(entity, start);
        }
    }

    @WrapOperation(method = "updateEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/TileEntity;updateEntity()V"))
    private void profileBlockEntity(TileEntity entity, Operation<Void> original) {
        long start = CarpetProfiler.startSection(entity.getWorldObj());
        try {
            original.call(entity);
        } finally {
            CarpetProfiler.finish(entity, start);
        }
    }
}
