package carpet.mixin;

import carpet.util.FakePlayerController;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.ServerConfigurationManager;
import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ServerConfigurationManager.class)
public abstract class ServerConfigurationManagerMixin {

    @Shadow public List<?> playerEntityList;

    @Shadow public abstract ServerPlayer getPlayerForUsername(String name);

    @WrapOperation(method = "allowUserToConnect", at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"))
    private int reserveExistingFakeSlot(List<?> players, Operation<Integer> original, @Local(argsOnly = true) String name) {
        int count = original.call(players);
        ServerPlayer existing = getPlayerForUsername(name);
        return players == this.playerEntityList && existing != null && FakePlayerController.isFakePlayer(existing) ? count - 1 : count;
    }

    @Inject(method = "createPlayerForUser", at = @At("HEAD"))
    private void releaseFakeBeforeRealLogin(String name, CallbackInfoReturnable<ServerPlayer> cir) {
        FakePlayerController.preparePlayerLogin(name);
    }
}
