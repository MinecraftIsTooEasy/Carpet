package carpet.inventory;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.EntityPlayer;
import net.minecraft.Block;
import net.minecraft.IInventory;
import net.minecraft.Icon;
import net.minecraft.Item;
import net.minecraft.ItemArmor;
import net.minecraft.ItemStack;
import net.minecraft.Slot;

/** Live native armor slots on the server; owner-specific armor eligibility in client snapshots. */
final class FakePlayerEquipmentSlot extends Slot {

    private final Slot equipment;
    private final int armorType;
    private final boolean canEquipArmor;

    FakePlayerEquipmentSlot(IInventory inventory, int index, int x, int y, Slot equipment, boolean canEquipArmor) {
        super(inventory, index, x, y);
        this.equipment = equipment;
        this.armorType = index;
        this.canEquipArmor = canEquipArmor;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public Icon getBackgroundIconIndex() {
        return this.armorType < 4 ? ItemArmor.func_94602_b(this.armorType) : null;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public boolean func_111238_b() {
        return this.armorType < 4;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        if (this.armorType >= 4 || !super.isItemValid(stack)) return false;
        if (this.equipment != null) return this.equipment.isItemValid(stack);
        if (!this.canEquipArmor || stack == null) return false;
        // Match MITE's SlotArmor without using the viewing player's curse state.
        return stack.getItem() instanceof ItemArmor armor ? armor.armorType == this.armorType
                : this.armorType == 0 && (stack.itemID == Block.pumpkin.blockID || stack.itemID == Item.skull.itemID);
    }

    @Override
    public int getSlotStackLimit() {
        return this.armorType >= 4 ? 0 : 1;
    }

    @Override
    public boolean canTakeStack(EntityPlayer player) {
        return this.armorType < 4 && super.canTakeStack(player)
                && (this.equipment == null || this.equipment.canTakeStack(player));
    }

    @Override
    public void onSlotChanged() {
        super.onSlotChanged();
        // Only the live server inventory should notify the owner's equipment slot.
        if (this.equipment != null && this.inventory instanceof FakePlayerInventory) {
            this.equipment.onSlotChanged();
        }
    }
}
