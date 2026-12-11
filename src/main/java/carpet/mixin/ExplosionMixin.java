package carpet.mixin;

import carpet.logging.LogChannel;
import carpet.logging.LoggerRegistry;
import carpet.logging.EventCounter;
import net.minecraft.Entity;
import net.minecraft.EntityList;
import net.minecraft.Explosion;
import net.minecraft.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static carpet.util.CommandMessages.decimal;
import static carpet.util.CommandMessages.send;

@Mixin(Explosion.class)
public class ExplosionMixin {

    @Shadow private World worldObj;
    @Shadow public double explosionX;
    @Shadow public double explosionY;
    @Shadow public double explosionZ;
    @Shadow public float explosion_size_vs_blocks;
    @Shadow public float explosion_size_vs_living_entities;
    @Shadow public boolean isFlaming;
    @Shadow public boolean isSmoking;
    @Shadow public List<?> affectedBlockPositions;
    @Unique private Map<Entity, double[]> carpet$velocities;

    @Inject(method = "doExplosionA", at = @At("HEAD"))
    private void captureMotion(CallbackInfo ci) {
        if (this.worldObj.isRemote || !LoggerRegistry.hasSubscribers(LogChannel.explosions)) {
            return;
        }
        this.carpet$velocities = new IdentityHashMap<>();
        for (Object object : this.worldObj.loadedEntityList) {
            if (object instanceof Entity entity) {
                this.carpet$velocities.put(entity, new double[] {entity.motionX, entity.motionY, entity.motionZ});
            }
        }
    }

    @Inject(method = "doExplosionA", at = @At("RETURN"))
    private void logExplosion(CallbackInfo ci) {
        if (this.carpet$velocities == null) {
            return;
        }
        int number = EventCounter.next(this.worldObj, LogChannel.explosions);
        LoggerRegistry.forEach(LogChannel.explosions, (player, option) -> {
            send(player, "carpet.log.explosion", this.worldObj.getTotalWorldTime(), number, decimal(this.explosionX), decimal(this.explosionY), decimal(this.explosionZ), Boolean.toString(this.isSmoking));
            if (option.equals("full")) {
                send(player, "carpet.log.explosion.details", decimal(this.explosion_size_vs_blocks), decimal(this.explosion_size_vs_living_entities),
                        Boolean.toString(this.isFlaming), Boolean.toString(this.isSmoking), this.affectedBlockPositions.size());
                this.carpet$velocities.forEach((entity, motion) -> {
                    double dx = entity.motionX - motion[0];
                    double dy = entity.motionY - motion[1];
                    double dz = entity.motionZ - motion[2];
                    if (dx != 0 || dy != 0 || dz != 0) {
                        String name = EntityList.getEntityString(entity);
                        send(player, "carpet.log.explosion.entity", name == null ? entity.getClass().getSimpleName() : name,
                                decimal(entity.posX), decimal(entity.posY), decimal(entity.posZ), decimal(dx), decimal(dy), decimal(dz));
                    }
                });
            }
        });
        this.carpet$velocities = null;
    }
}
