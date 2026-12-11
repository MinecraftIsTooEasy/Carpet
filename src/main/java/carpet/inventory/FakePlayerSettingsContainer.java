package carpet.inventory;

import carpet.network.S2C.S2COpenFakeSettingsPacket;
import carpet.util.FakePlayerController;
import carpet.util.FakePlayerEatingController;
import carpet.util.FakePlayerEatingSettings;
import carpet.util.FoodFilterEntry;
import moddedmite.rustedironcore.network.Network;
import net.minecraft.Block;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ContainerChest;
import net.minecraft.EntityPlayer;
import net.minecraft.ServerPlayer;
import net.minecraft.IInventory;
import net.minecraft.InventoryBasic;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.Slot;

import java.util.List;

public final class FakePlayerSettingsContainer extends ContainerChest {

    public static final int MENU_SIZE = 27;
    public static final String ICON_KEY = "CarpetMenu";
    private static final int TOGGLE_SLOT = 2;
    private static final int FILTER_MODE_SLOT = 4;
    private static final int CLEAR_FILTERS_SLOT = 6;
    private final ServerPlayer owner;
    private int revision = -1;

    public FakePlayerSettingsContainer(EntityPlayer viewer, InventoryBasic display, ServerPlayer owner) {
        super(viewer, display);
        this.owner = owner;
        @SuppressWarnings("unchecked")
        List<Slot> slots = this.inventorySlots;
        for (int index = 0; index < slots.size(); index++) {
            Slot previous = slots.get(index);
            IInventory inventory = index < MENU_SIZE ? display : viewer.inventory;
            int inventoryIndex = index < MENU_SIZE ? index : index < MENU_SIZE + 27 ? index - MENU_SIZE + 9 : index - MENU_SIZE - 27;
            Slot replacement = new FakePlayerMenuSlot(inventory, inventoryIndex,
                    previous.xDisplayPosition, previous.yDisplayPosition).setContainer(this);
            replacement.slotNumber = index;
            slots.set(index, replacement);
        }
        if (owner != null) {
            refresh();
        }
    }

    public static boolean open(ServerPlayer viewer, ServerPlayer owner) {
        FakePlayerSettingsContainer container = new FakePlayerSettingsContainer(viewer,
                new InventoryBasic(owner.getCommandSenderName(), true, MENU_SIZE), owner);
        if (!container.canInteractWith(viewer)) {
            viewer.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "commands.carpet.player.not_owner", owner.getCommandSenderName()));
            return false;
        }
        if (viewer.openContainer != viewer.inventoryContainer) {
            viewer.closeScreen();
        }
        viewer.incrementWindowID();
        container.windowId = viewer.currentWindowId;
        Network.sendToClient(viewer, new S2COpenFakeSettingsPacket(container.windowId, owner.getCommandSenderName()));
        viewer.openContainer = container;
        container.addCraftingToCrafters(viewer);
        return true;
    }

    @Override
    public boolean canInteractWith(EntityPlayer viewer) {
        return this.owner == null || viewer instanceof ServerPlayer && viewer.isEntityAlive()
                && this.owner.isEntityAlive() && FakePlayerController.isFakePlayer(this.owner)
                && viewer.worldObj == this.owner.worldObj
                && this.owner.worldObj.getEntityByID(this.owner.entityId) == this.owner
                && this.owner.inventory.isUseableByPlayer(viewer)
                && FakePlayerController.canManageFake((ServerPlayer) viewer, this.owner.getCommandSenderName());
    }

    public void handleClick(ServerPlayer viewer, int index) {
        if (this.owner == null || index < 0 || index >= this.inventorySlots.size()) {
            return;
        }
        if (!canInteractWith(viewer)) {
            viewer.closeScreen();
            return;
        }
        FakePlayerEatingSettings settings = FakePlayerController.getEatingSettings(this.owner);
        int previousRevision = settings.getRevision();
        if (index == TOGGLE_SLOT) {
            settings.toggleEnabled();
        } else if (index == FILTER_MODE_SLOT) {
            settings.toggleWhitelist();
        } else if (index == CLEAR_FILTERS_SLOT) {
            settings.clearFilters();
        } else if (index >= 9 && index < 9 + settings.getFilters().size()) {
            settings.removeFilter(index - 9);
        } else if (index >= MENU_SIZE) {
            ItemStack sample = getSlot(index).getStack();
            if (FakePlayerEatingController.isFood(sample, this.owner) && !settings.toggleFood(sample)) {
                viewer.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                        "menu.carpet.food.full", FakePlayerEatingSettings.FILTER_LIMIT));
            }
        }
        if (settings.getRevision() != previousRevision) {
            FakePlayerController.saveEatingSettings(this.owner);
            detectAndSendChanges();
        }
    }

    @Override
    public void detectAndSendChanges() {
        if (this.owner != null && FakePlayerController.getEatingSettings(this.owner).getRevision() != this.revision) {
            refresh();
        }
        super.detectAndSendChanges();
    }

    private void refresh() {
        FakePlayerEatingSettings settings = FakePlayerController.getEatingSettings(this.owner);
        IInventory display = getLowerChestInventory();
        for (int index = 0; index < MENU_SIZE; index++) {
            display.setInventorySlotContents(index, null);
        }
        display.setInventorySlotContents(TOGGLE_SLOT, icon(new ItemStack(Block.lever),
                settings.isEnabled() ? "menu.carpet.food.enabled" : "menu.carpet.food.disabled"));
        display.setInventorySlotContents(FILTER_MODE_SLOT, icon(new ItemStack(Item.paper),
                settings.isWhitelist() ? "menu.carpet.food.whitelist" : "menu.carpet.food.blacklist"));
        display.setInventorySlotContents(CLEAR_FILTERS_SLOT, icon(new ItemStack(Item.bucketIronLava), "menu.carpet.food.clear"));
        List<FoodFilterEntry> filters = settings.getFilters();
        for (int index = 0; index < FakePlayerEatingSettings.FILTER_LIMIT; index++) {
            display.setInventorySlotContents(9 + index, index < filters.size()
                    ? icon(filters.get(index).icon(), "menu.carpet.food.filter")
                    : icon(new ItemStack(Block.thinGlass), "menu.carpet.food.empty"));
        }
        this.revision = settings.getRevision();
    }

    private static ItemStack icon(ItemStack stack, String key) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(ICON_KEY, key);
        stack.setTagCompound(tag);
        return stack;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        return null;
    }

    @Override
    public boolean canDragIntoSlot(Slot slot) {
        return false;
    }
}
