package carpet.inventory;

import carpet.network.S2C.S2COpenFakeInventoryPacket;
import carpet.util.FakePlayerController;
import moddedmite.rustedironcore.network.Network;
import net.minecraft.Container;
import net.minecraft.ContainerChest;
import net.minecraft.Curse;
import net.minecraft.EntityPlayer;
import net.minecraft.IInventory;
import net.minecraft.ItemStack;
import net.minecraft.ServerPlayer;
import net.minecraft.Slot;

import java.util.List;

public final class FakePlayerContainer extends ContainerChest {

    public static final int INVENTORY_SIZE = 45;

    public FakePlayerContainer(EntityPlayer viewer, IInventory inventory, Container equipmentContainer, boolean canEquipArmor) {
        super(viewer, inventory);
        @SuppressWarnings("unchecked")
        List<Slot> slots = this.inventorySlots;
        for (int index = 0; index < 9; index++) {
            Slot previous = getSlot(index);
            Slot equipment = index < 4 && equipmentContainer != null ? equipmentContainer.getSlot(5 + index) : null;
            Slot replacement = new FakePlayerEquipmentSlot(inventory, index,
                    previous.xDisplayPosition, previous.yDisplayPosition, equipment, canEquipArmor).setContainer(this);
            replacement.slotNumber = index;
            slots.set(index, replacement);
        }
        // Keep vanilla's four-pixel gap before the fake player's hotbar.
        for (int index = INVENTORY_SIZE - 9; index < slots.size(); index++) {
            slots.get(index).yDisplayPosition += 4;
        }
    }

    public static boolean open(ServerPlayer viewer, ServerPlayer owner) {
        boolean canEquipArmor = !owner.hasCurse(Curse.cannot_wear_armor);
        FakePlayerContainer container = new FakePlayerContainer(viewer, new FakePlayerInventory(owner), owner.inventoryContainer, canEquipArmor);
        if (!container.canInteractWith(viewer)) return false;
        if (viewer.openContainer != viewer.inventoryContainer) viewer.closeScreen();
        FakePlayerController.stopEating(owner);
        FakePlayerController.pauseActions(owner);
        viewer.incrementWindowID();
        container.windowId = viewer.currentWindowId;
        Network.sendToClient(viewer, new S2COpenFakeInventoryPacket(container.windowId, owner.getCommandSenderName(), canEquipArmor));
        viewer.openContainer = container;
        container.addCraftingToCrafters(viewer);
        return true;
    }

    @Override
    protected boolean mergeItemStack(ItemStack stack, int first, int limit, boolean reverse) {
        boolean merged = false;
        int start = reverse ? limit - 1 : first;
        int step = reverse ? -1 : 1;
        // Keep MITE's stack comparison and slot locks, including armor stack limits.
        for (int pass = 0; pass < 2 && stack.stackSize > 0; pass++) {
            for (int index = start; index >= first && index < limit && stack.stackSize > 0; index += step) {
                Slot slot = getSlot(index);
                if (!slot.isItemValid(stack)) continue;
                ItemStack existing = slot.getStack();
                int capacity = Math.min(stack.getMaxStackSize(), slot.getSlotStackLimit());
                if (pass == 0 && stack.isStackable() && existing != null
                        && ItemStack.areItemStacksEqual(existing, stack, true, false, true)) {
                    int moved = Math.min(stack.stackSize, capacity - existing.stackSize);
                    if (moved > 0) {
                        existing.stackSize += moved;
                        stack.stackSize -= moved;
                        slot.onSlotChanged();
                        merged = true;
                    }
                } else if (pass == 1 && existing == null && capacity > 0) {
                    int moved = Math.min(stack.stackSize, capacity);
                    slot.putStack(stack.splitStack(moved));
                    merged = true;
                }
            }
        }
        return merged;
    }
}
