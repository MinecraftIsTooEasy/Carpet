package carpet.mixin;

import carpet.util.CarpetProfiler;
import carpet.util.FakePlayerController;
import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {

    @Unique private long carpet$profileStart;

    @Inject(method = "onUpdateEntity", at = @At("HEAD"))
    private void startProfile(CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        this.carpet$profileStart = FakePlayerController.isFakePlayer(player) ? 0 : CarpetProfiler.startSection(player.worldObj);
    }

    @Inject(method = "onUpdateEntity", at = @At("RETURN"))
    private void endProfile(CallbackInfo ci) {
        CarpetProfiler.finish((ServerPlayer) (Object) this, this.carpet$profileStart);
        this.carpet$profileStart = 0;
    }
}
