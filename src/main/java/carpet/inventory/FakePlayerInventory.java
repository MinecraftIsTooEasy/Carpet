package carpet.inventory;

import net.minecraft.EntityPlayer;
import net.minecraft.ServerPlayer;
import net.minecraft.IInventory;
import net.minecraft.ItemStack;

/** Live view of equipment, main inventory and hotbar in a five-row chest layout. */
public final class FakePlayerInventory implements IInventory {

    private final ServerPlayer owner;

    public FakePlayerInventory(ServerPlayer owner) {
        this.owner = owner;
    }

    /** Whether any player is viewing this owner's live inventory. */
    public static boolean isOpen(EntityPlayer owner) {
        for (Object entity : owner.worldObj.playerEntities) {
            if (entity instanceof EntityPlayer viewer && viewer.openContainer instanceof FakePlayerContainer container
                    && container.getLowerChestInventory() instanceof FakePlayerInventory inventory && inventory.owner == owner) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getSizeInventory() {
        return FakePlayerContainer.INVENTORY_SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        int playerSlot = getPlayerSlot(slot);
        return playerSlot < 0 ? null : this.owner.inventory.getStackInSlot(playerSlot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int count) {
        int playerSlot = getPlayerSlot(slot);
        if (playerSlot < 0) return null;
        ItemStack stack = this.owner.inventory.decrStackSize(playerSlot, count);
        onInventoryChanged();
        return stack;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        int playerSlot = getPlayerSlot(slot);
        if (playerSlot < 0) return null;
        ItemStack stack = this.owner.inventory.getStackInSlotOnClosing(playerSlot);
        onInventoryChanged();
        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        int playerSlot = getPlayerSlot(slot);
        if (playerSlot < 0) return;
        this.owner.inventory.setInventorySlotContents(playerSlot, stack);
        onInventoryChanged();
    }

    @Override
    public String getCustomNameOrUnlocalized() {
        return this.owner.getCommandSenderName();
    }

    @Override
    public boolean hasCustomName() {
        return true;
    }

    @Override
    public int getInventoryStackLimit() {
        return this.owner.inventory.getInventoryStackLimit();
    }

    @Override
    public void onInventoryChanged() {
        this.owner.inventory.onInventoryChanged();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return this.owner.isEntityAlive()
                && player.worldObj == this.owner.worldObj
                && this.owner.worldObj.getEntityByID(this.owner.entityId) == this.owner
                && this.owner.inventory.isUseableByPlayer(player);
    }

    @Override
    public void openChest() {
    }

    @Override
    public void closeChest() {
    }

    @Override
    public void destroyInventory() {
        this.owner.inventory.destroyInventory();
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot < 4) {
            return this.owner.inventoryContainer.getSlot(5 + slot).isItemValid(stack);
        }
        int playerSlot = getPlayerSlot(slot);
        return playerSlot >= 0 && this.owner.inventory.isItemValidForSlot(playerSlot, stack);
    }

    private int getPlayerSlot(int slot) {
        if (slot < 4) return 39 - slot;
        if (slot < 9) return -1;
        return slot % this.owner.inventory.mainInventory.length;
    }
}
