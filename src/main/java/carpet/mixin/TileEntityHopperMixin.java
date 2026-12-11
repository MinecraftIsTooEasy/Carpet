package carpet.mixin;

import carpet.config.CarpetConfig;
import carpet.util.HopperCounters;
import net.minecraft.Block;
import net.minecraft.BlockHopper;
import net.minecraft.Facing;
import net.minecraft.ItemStack;
import net.minecraft.TileEntityHopper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TileEntityHopper.class)
public class TileEntityHopperMixin {

    @Inject(method = "insertItemToInventory", at = @At("HEAD"), cancellable = true)
    private void countWoolOutput(CallbackInfoReturnable<Boolean> cir) {
        if (!CarpetConfig.hopperCounters.getBooleanValue()) {
            return;
        }
        TileEntityHopper hopper = (TileEntityHopper) (Object) this;
        int facing = BlockHopper.getDirectionFromMetadata(hopper.getBlockMetadata());
        int x = hopper.xCoord + Facing.offsetsXForSide[facing];
        int y = hopper.yCoord + Facing.offsetsYForSide[facing];
        int z = hopper.zCoord + Facing.offsetsZForSide[facing];
        if (hopper.getWorldObj().getBlockId(x, y, z) != Block.cloth.blockID) {
            return;
        }
        int color = hopper.getWorldObj().getBlockMetadata(x, y, z);
        for (int slot = 0; slot < hopper.getSizeInventory(); slot++) {
            ItemStack stack = hopper.getStackInSlot(slot);
            if (stack != null) {
                HopperCounters.add(color, stack);
                hopper.setInventorySlotContents(slot, null);
            }
        }
        hopper.onInventoryChanged();
        cir.setReturnValue(true);
    }
}
