package carpet.client;

import carpet.inventory.FakePlayerSettingsContainer;
import carpet.network.C2S.C2SFakeSettingsClickPacket;
import moddedmite.rustedironcore.network.Network;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumChatFormatting;
import net.minecraft.GuiChest;
import net.minecraft.I18n;
import net.minecraft.InventoryBasic;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.Slot;

import java.util.List;

@Environment(EnvType.CLIENT)
public final class FakePlayerSettingsScreen extends GuiChest {

    public FakePlayerSettingsScreen(EntityPlayer player, int windowId) {
        this(player, new InventoryBasic(I18n.getString("menu.carpet.food.title"),
                true, FakePlayerSettingsContainer.MENU_SIZE), windowId);
    }

    private FakePlayerSettingsScreen(EntityPlayer player, InventoryBasic display, int windowId) {
        super(player, display);
        this.inventorySlots = new FakePlayerSettingsContainer(player, display, null);
        this.inventorySlots.windowId = windowId;
    }

    @Override
    protected void handleMouseClick(Slot slot, int index, int button, int mode) {
        if ((mode == 0 || mode == 1) && (button == 0 || button == 1) && slot != null) {
            Network.sendToServer(new C2SFakeSettingsClickPacket(this.inventorySlots.windowId, slot.slotNumber));
        }
    }

    @Override
    protected void drawItemStackTooltip(ItemStack stack, int x, int y, Slot slot) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(FakePlayerSettingsContainer.ICON_KEY)) {
            super.drawItemStackTooltip(stack, x, y, slot);
            return;
        }
        String key = tag.getString(FakePlayerSettingsContainer.ICON_KEY);
        String title = key.equals("menu.carpet.food.filter") ? stack.getDisplayName() : I18n.getString(key);
        func_102021_a(List.of(
                EnumChatFormatting.WHITE + title,
                EnumChatFormatting.DARK_PURPLE + I18n.getString(key + ".hint")
        ), x, y);
    }
}
