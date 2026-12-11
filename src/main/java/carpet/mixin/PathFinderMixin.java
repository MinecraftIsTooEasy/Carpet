package carpet.mixin;

import carpet.logging.LogChannel;
import carpet.logging.LoggerRegistry;
import carpet.network.S2C.S2CPathLogPacket;
import moddedmite.rustedironcore.network.Network;
import net.minecraft.Entity;
import net.minecraft.PathEntity;
import net.minecraft.PathFinder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PathFinder.class)
public class PathFinderMixin {

    @Unique private long carpet$pathStart;

    @Inject(method = "createEntityPathTo(Lnet/minecraft/Entity;DDDF)Lnet/minecraft/PathEntity;", at = @At("HEAD"))
    private void startPathTimer(Entity entity, double x, double y, double z, float range, CallbackInfoReturnable<PathEntity> cir) {
        this.carpet$pathStart = !entity.worldObj.isRemote && LoggerRegistry.hasSubscribers(LogChannel.pathfinding) ? System.nanoTime() : 0;
    }

    @Inject(method = "createEntityPathTo(Lnet/minecraft/Entity;DDDF)Lnet/minecraft/PathEntity;", at = @At("RETURN"))
    private void displaySlowPath(Entity entity, double x, double y, double z, float range, CallbackInfoReturnable<PathEntity> cir) {
        if (this.carpet$pathStart == 0) {
            return;
        }
        double milliseconds = (System.nanoTime() - this.carpet$pathStart) / 1000000.0;
        this.carpet$pathStart = 0;
        LoggerRegistry.forEach(LogChannel.pathfinding, (player, option) -> {
            int threshold = Integer.parseInt(option);
            if (player.dimension == entity.dimension && milliseconds >= threshold
                    && (player.getDistanceSqToEntity(entity) <= 1000 || player.getDistanceSq(x, y, z) <= 1000)) {
                Network.sendToClient(player, new S2CPathLogPacket(entity.posX, entity.posY, entity.posZ, x, y, z,
                        (float) (milliseconds / Math.max(1, threshold)), cir.getReturnValue() != null));
            }
        });
    }
}
