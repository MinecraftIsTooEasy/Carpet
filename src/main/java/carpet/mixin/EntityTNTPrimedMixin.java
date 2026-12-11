package carpet.mixin;

import carpet.logging.LogChannel;
import carpet.logging.LoggerRegistry;
import carpet.logging.EventCounter;
import net.minecraft.EntityTNTPrimed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

import static carpet.util.CommandMessages.send;

@Mixin(EntityTNTPrimed.class)
public class EntityTNTPrimedMixin {

    @Unique private double[] carpet$primed;

    @Inject(method = "onUpdate", at = @At("HEAD"))
    private void capturePriming(CallbackInfo ci) {
        EntityTNTPrimed tnt = (EntityTNTPrimed) (Object) this;
        if (!tnt.worldObj.isRemote && this.carpet$primed == null && LoggerRegistry.hasSubscribers(LogChannel.tnt)) {
            this.carpet$primed = new double[] {tnt.posX, tnt.posY, tnt.posZ, tnt.motionX, tnt.motionY, tnt.motionZ};
        }
    }

    @Inject(method = "explode", at = @At("HEAD"))
    private void logDetonation(CallbackInfo ci) {
        if (this.carpet$primed == null) {
            return;
        }
        EntityTNTPrimed tnt = (EntityTNTPrimed) (Object) this;
        int number = EventCounter.next(tnt.worldObj, LogChannel.tnt);
        LoggerRegistry.forEach(LogChannel.tnt, (player, option) -> {
            String format = option.equals("full") ? "%.17g" : "%.3f";
            Object[] arguments = new Object[option.equals("full") ? 11 : 9];
            int offset = option.equals("full") ? 2 : 0;
            if (offset > 0) {
                arguments[0] = tnt.worldObj.getTotalWorldTime();
                arguments[1] = number;
            }
            for (int i = 0; i < 6; i++) {
                arguments[i + offset] = String.format(Locale.ROOT, format, this.carpet$primed[i]);
            }
            arguments[6 + offset] = String.format(Locale.ROOT, format, tnt.posX);
            arguments[7 + offset] = String.format(Locale.ROOT, format, tnt.posY);
            arguments[8 + offset] = String.format(Locale.ROOT, format, tnt.posZ);
            send(player, option.equals("full") ? "carpet.log.tnt" : "carpet.log.tnt.brief", arguments);
        });
    }
}
