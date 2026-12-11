package carpet.util;

import carpet.inventory.FakePlayerInventory;
import net.minecraft.EntityPlayer;
import net.minecraft.ServerPlayer;
import net.minecraft.EnumItemInUseAction;
import net.minecraft.InventoryPlayer;
import net.minecraft.ItemStack;
import net.minecraft.Packet16BlockItemSwitch;

/** One online fake's transient use-item state; no timers or background threads. */
public final class FakePlayerEatingController {

    private final ServerPlayer player;
    private final FakePlayerEatingSettings settings;
    private ItemStack activeFood;
    private int previousSlot;
    private int eatingSlot;
    private int scanDelay;

    FakePlayerEatingController(ServerPlayer player, FakePlayerEatingSettings settings) {
        this.player = player;
        this.settings = settings;
    }

    public static boolean isFood(ItemStack stack, EntityPlayer player) {
        return stack != null && stack.stackSize > 0
                && (stack.getItemInUseAction(player) == EnumItemInUseAction.EAT || stack.getItemInUseAction(player) == EnumItemInUseAction.DRINK)
                && (stack.getSatiation(player) > 0 || stack.getNutrition() > 0);
    }

    void tick() {
        if (this.activeFood != null) {
            updateActiveFood();
            return;
        }
        if (!this.settings.isEnabled() || this.scanDelay-- > 0) {
            return;
        }
        this.scanDelay = 10;
        tryEat();
    }

    /** Starts or continues managed eating; returns true while eating and reserves nothing on failure. */
    boolean tryEat() {
        if (FakePlayerInventory.isOpen(this.player)) {
            stop();
            return false;
        }
        if (this.activeFood != null) {
            updateActiveFood();
            if (this.activeFood != null) {
                return true;
            }
        }
        if (!this.settings.isEnabled() || !this.player.isEntityAlive() || this.player.isSleeping() || this.player.isUsingItem()
                || this.player.fishEntity != null || this.player.openContainer != this.player.inventoryContainer
                || this.player.inventory.getItemStack() != null || this.player.hasMaxFoodEnergy()) {
            return false;
        }
        int missingSatiation = this.player.getSatiationLimit() - this.player.getSatiation();
        int missingNutrition = this.player.getNutritionLimit() - this.player.getNutrition();
        int bestSlot = -1;
        int bestRestored = 0;
        int fallbackSlot = -1;
        int leastOverflow = Integer.MAX_VALUE;
        int bestFallbackRestored = 0;
        InventoryPlayer inventory = this.player.inventory;
        for (int index = 0; index < inventory.mainInventory.length; index++) {
            ItemStack stack = inventory.getStackInSlot(index);
            if (isFood(stack, this.player) && this.settings.allows(stack) && this.player.canIngest(stack)) {
                int satiation = stack.getSatiation(this.player);
                int nutrition = stack.getNutrition();
                if (this.player.isStarving() && nutrition <= 0) {
                    continue;
                }
                int restored = satiation + nutrition;
                if (satiation <= missingSatiation && nutrition <= missingNutrition && restored > bestRestored) {
                    bestSlot = index;
                    bestRestored = restored;
                } else if (this.player.isStarving() && nutrition > 0) {
                    int overflow = Math.max(0, satiation - missingSatiation) + Math.max(0, nutrition - missingNutrition);
                    int useful = Math.min(satiation, missingSatiation) + Math.min(nutrition, missingNutrition);
                    if (overflow < leastOverflow || overflow == leastOverflow && useful > bestFallbackRestored) {
                        fallbackSlot = index;
                        leastOverflow = overflow;
                        bestFallbackRestored = useful;
                    }
                }
            }
        }
        if (bestSlot < 0) {
            bestSlot = fallbackSlot;
        }
        if (bestSlot < 0) {
            return false;
        }
        start(bestSlot);
        return this.activeFood != null;
    }

    private void updateActiveFood() {
        if (FakePlayerInventory.isOpen(this.player) || !this.settings.isEnabled() || !this.settings.allows(this.activeFood) || !this.player.isEntityAlive()
                || this.player.inventory.currentItem != this.eatingSlot) {
            stop();
        } else if (!this.player.isUsingItem() || this.player.getItemInUse() != this.activeFood) {
            finish();
        }
    }

    private void start(int source) {
        InventoryPlayer inventory = this.player.inventory;
        this.previousSlot = inventory.currentItem;
        this.eatingSlot = source;
        if (source >= 9) {
            this.eatingSlot = (this.previousSlot + 1) % 9;
            for (int index = 0; index < 9; index++) {
                if (index != this.previousSlot && inventory.getStackInSlot(index) == null) {
                    this.eatingSlot = index;
                    break;
                }
            }
            ItemStack food = inventory.getStackInSlot(source);
            ItemStack displaced = inventory.getStackInSlot(this.eatingSlot);
            inventory.setInventorySlotContents(source, displaced);
            inventory.setInventorySlotContents(this.eatingSlot, food);
            inventory.onInventoryChanged();
        }
        selectSlot(this.eatingSlot);
        ItemStack food = inventory.getStackInSlot(this.eatingSlot);
        this.player.setHeldItemInUse();
        if (this.player.isUsingItem() && this.player.getItemInUse() == food) {
            this.activeFood = food;
        } else {
            finish();
        }
    }

    void stop() {
        if (this.activeFood != null && this.player.getItemInUse() == this.activeFood) {
            this.player.stopUsingItem();
        }
        if (this.activeFood != null) {
            finish();
        }
    }

    void onSettingsChanged() {
        if (this.activeFood != null && (!this.settings.isEnabled() || !this.settings.allows(this.activeFood))) {
            stop();
        }
    }

    private void finish() {
        if (this.player.inventory.currentItem == this.eatingSlot) {
            selectSlot(this.previousSlot);
        }
        this.activeFood = null;
        this.scanDelay = 10;
    }

    private void selectSlot(int index) {
        this.player.inventory.currentItem = index;
        this.player.playerNetServerHandler.sendPacketToPlayer(new Packet16BlockItemSwitch(index));
    }
}
