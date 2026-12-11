package carpet.mixin;

import carpet.util.SpawnDiagnostics;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.SpawnListEntry;
import net.minecraft.WeightedRandomItem;
import net.minecraft.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;
import java.util.Random;

// RIC owns getSuitableCreature; inject into its completed implementation.
@Mixin(value = WorldServer.class, priority = 1100)
public class WorldServerMixin {

    @WrapOperation(method = "getSuitableCreature", at = @At(value = "INVOKE", target = "Lnet/minecraft/WeightedRandom;getRandomItem(Ljava/util/Random;Ljava/util/Collection;)Lnet/minecraft/WeightedRandomItem;"))
    private WeightedRandomItem selectDiagnosticCandidate(Random random, Collection<?> entries, Operation<WeightedRandomItem> original) {
        SpawnListEntry candidate = SpawnDiagnostics.candidate();
        return candidate != null && entries.contains(candidate) ? candidate : original.call(random, entries);
    }
}
