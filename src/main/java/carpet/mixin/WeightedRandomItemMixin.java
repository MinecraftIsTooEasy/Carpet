package carpet.mixin;

import net.minecraft.WeightedRandomItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WeightedRandomItem.class)
public interface WeightedRandomItemMixin {

    @Accessor("itemWeight")
    int carpet$getWeight();
}
