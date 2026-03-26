package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.util.ClientTickRateState;
import net.minecraft.Minecraft;
import net.minecraft.Timer;
import net.minecraft.WorldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftClientTickRateMixin {
    @Shadow private Timer timer;
    @Shadow public WorldClient theWorld;

    @Inject(method = "runGameLoop", at = @At("HEAD"))
    private void carpet$applyClientTimerSpeed(CallbackInfo ci) {
        if (this.theWorld == null) {
            ClientTickRateState.reset();
            this.timer.timerSpeed = 1.0F;
            return;
        }

        this.timer.timerSpeed = ClientTickRateState.getTimerSpeed();
    }
}
