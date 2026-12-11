package carpet;

import carpet.client.FakePlayerInventoryScreen;
import carpet.client.FakePlayerSettingsScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.EntityPlayer;
import net.minecraft.Minecraft;

@Environment(EnvType.CLIENT)
public final class CarpetClient {

    public static void openFakeSettings(EntityPlayer player, int windowId) {
        Minecraft.getMinecraft().displayGuiScreen(new FakePlayerSettingsScreen(player, windowId));
    }

    public static void openFakeInventory(EntityPlayer player, int windowId, String ownerName, boolean canEquipArmor) {
        Minecraft.getMinecraft().displayGuiScreen(new FakePlayerInventoryScreen(player, windowId, ownerName, canEquipArmor));
    }
}
