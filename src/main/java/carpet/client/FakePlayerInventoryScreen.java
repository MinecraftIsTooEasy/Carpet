package carpet.client;

import carpet.inventory.FakePlayerContainer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.EntityPlayer;
import net.minecraft.GuiChest;
import net.minecraft.InventoryBasic;
import net.minecraft.Slot;

@Environment(EnvType.CLIENT)
public final class FakePlayerInventoryScreen extends GuiChest {

    public FakePlayerInventoryScreen(EntityPlayer player, int windowId, String ownerName, boolean canEquipArmor) {
        this(player, new InventoryBasic(ownerName, true, FakePlayerContainer.INVENTORY_SIZE), windowId, canEquipArmor);
    }

    private FakePlayerInventoryScreen(EntityPlayer player, InventoryBasic inventory, int windowId, boolean canEquipArmor) {
        super(player, inventory);
        this.ySize += 4;
        this.inventorySlots = new FakePlayerContainer(player, inventory, null, canEquipArmor);
        this.inventorySlots.windowId = windowId;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTick, int mouseX, int mouseY) {
        super.drawGuiContainerBackgroundLayer(partialTick, mouseX, mouseY);
        int hotbarY = this.inventorySlots.getSlot(FakePlayerContainer.INVENTORY_SIZE - 9).yDisplayPosition - 1;
        int hotbarTextureY = hotbarY - 4;
        // Insert vanilla's four-pixel hotbar gap and shift the remaining chest background to match the slots.
        drawTexturedModalRect(this.guiLeft, this.guiTop + hotbarTextureY, 0, 5, this.xSize, 4);
        drawTexturedModalRect(this.guiLeft, this.guiTop + hotbarY, 0, hotbarTextureY, this.xSize, 18);
        drawTexturedModalRect(this.guiLeft, this.guiTop + hotbarY + 18, 0, 126, this.xSize, 96);

        Slot firstHidden = this.inventorySlots.getSlot(4);
        Slot lastHidden = this.inventorySlots.getSlot(8);
        int x = firstHidden.xDisplayPosition - 1;
        int y = firstHidden.yDisplayPosition - 1;
        int width = lastHidden.xDisplayPosition - firstHidden.xDisplayPosition + 18;
        // Reuse the active chest texture's blank header strip to cover the five unused slots.
        drawTexturedModalRect(this.guiLeft + x, this.guiTop + y, x, 5, width, 9);
        drawTexturedModalRect(this.guiLeft + x, this.guiTop + y + 9, x, 5, width, 9);
    }
}
