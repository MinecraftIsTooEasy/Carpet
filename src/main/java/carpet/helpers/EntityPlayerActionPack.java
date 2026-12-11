package carpet.helpers;

import carpet.inventory.FakePlayerInventory;
import net.minecraft.Block;
import net.minecraft.EnchantmentHelper;
import net.minecraft.EnumEntityReachContext;
import net.minecraft.ItemStack;
import net.minecraft.RaycastCollision;
import net.minecraft.RightClickFilter;
import net.minecraft.ServerPlayer;
import net.minecraft.Slot;
import net.minecraft.World;

import java.util.EnumMap;
import java.util.Iterator;
import java.util.Map;

/** Server-side player inputs, adapted from Carpet to MITE's native interaction APIs. */
public final class EntityPlayerActionPack {

    private final ServerPlayer player;
    private final Map<PlayerActionType, PlayerAction> actions = new EnumMap<>(PlayerActionType.class);
    private float forward;
    private float strafing;
    private boolean sneaking;
    private boolean sprinting;
    private ItemStack usingStack;
    private int useCooldown;
    private int blockHitDelay;
    private World miningWorld;
    private Block miningBlock;
    private int miningMetadata;
    private int blockX;
    private int blockY;
    private int blockZ;
    private ItemStack miningTool;
    private float blockDamage;
    private boolean executingAction;

    public EntityPlayerActionPack(ServerPlayer player) {
        this.player = player;
    }

    public void start(PlayerActionType type, PlayerAction action) {
        if (type == PlayerActionType.ATTACK) {
            stopMining();
        } else if (type == PlayerActionType.USE) {
            releaseUse();
            this.useCooldown = 0;
        }
        this.actions.put(type, action);
    }

    public boolean isActive() {
        return !this.actions.isEmpty() || this.usingStack != null || this.miningBlock != null
                || this.forward != 0 || this.strafing != 0 || this.sneaking || this.sprinting;
    }

    public boolean isExecutingAction() {
        return this.executingAction;
    }

    public void move(float forward, float strafing) {
        this.forward = forward;
        this.strafing = strafing;
    }

    public void setSneaking(boolean sneaking) {
        this.sneaking = sneaking;
        if (sneaking) {
            this.sprinting = false;
        }
    }

    public void setSprinting(boolean sprinting) {
        this.sprinting = sprinting;
        if (sprinting) {
            this.sneaking = false;
        }
    }

    public void stopMovement() {
        this.forward = 0;
        this.strafing = 0;
        this.sneaking = false;
        this.sprinting = false;
        this.player.moveForward = 0;
        this.player.moveStrafing = 0;
        this.player.setSneaking(false);
        this.player.setSprinting(false);
    }

    public void drop(int selectedSlot, boolean wholeStack) {
        if (selectedSlot == -2) {
            for (int slot = this.player.inventory.getSizeInventory() - 1; slot >= 0; slot--) {
                dropItemFromSlot(slot, wholeStack);
            }
        } else {
            dropItemFromSlot(selectedSlot == -1 ? this.player.inventory.currentItem : selectedSlot, wholeStack);
        }
        this.player.inventory.onInventoryChanged();
        this.player.inventoryContainer.detectAndSendChanges();
    }

    private void dropItemFromSlot(int slot, boolean wholeStack) {
        ItemStack stack = this.player.inventory.getStackInSlot(slot);
        if (stack == null) {
            return;
        }
        for (Object candidate : this.player.inventoryContainer.inventorySlots) {
            if (candidate instanceof Slot inventorySlot && inventorySlot.isSlotInInventory(this.player.inventory, slot)) {
                if (inventorySlot.canTakeStack(this.player)) {
                    ItemStack dropped = inventorySlot.decrStackSize(wholeStack ? stack.stackSize : 1);
                    this.player.dropPlayerItemWithRandomChoice(dropped, false);
                    inventorySlot.onPickupFromSlot(this.player, dropped);
                }
                return;
            }
        }
    }

    public void stopAll() {
        this.actions.clear();
        stopMovement();
        pause();
        if (this.player.openContainer != this.player.inventoryContainer) {
            this.player.closeScreen();
        }
    }

    public void pause() {
        if (this.usingStack != null && this.player.getItemInUse() == this.usingStack) {
            this.player.clearItemInUse();
        }
        this.usingStack = null;
        stopMining();
        this.player.moveForward = 0;
        this.player.moveStrafing = 0;
        this.player.setJumping(false);
    }

    public void tick() {
        if (!this.player.isEntityAlive() || this.player.isSleeping() || FakePlayerInventory.isOpen(this.player)
                || this.player.openContainer != this.player.inventoryContainer || this.player.inventory.getItemStack() != null) {
            pause();
            return;
        }
        if (this.player.isUsingItem() && this.player.getItemInUse() != this.usingStack) {
            pause();
            return;
        }
        if (this.usingStack != null && !this.actions.containsKey(PlayerActionType.USE)) {
            releaseUse();
        }
        if (!this.actions.containsKey(PlayerActionType.ATTACK)) {
            stopMining();
        }
        this.player.setSneaking(this.sneaking);
        this.player.setSprinting(this.sprinting);
        float speed = this.sneaking ? 0.3F : 1.0F;
        if (this.player.isUsingItem()) {
            speed *= 0.2F;
        }
        this.player.moveForward = this.forward * speed;
        this.player.moveStrafing = this.strafing * speed;
        this.player.setJumping(false);
        if (this.useCooldown > 0) {
            this.useCooldown--;
        }
        if (this.blockHitDelay > 0) {
            this.blockHitDelay--;
        }

        boolean used = false;
        Iterator<Map.Entry<PlayerActionType, PlayerAction>> iterator = this.actions.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<PlayerActionType, PlayerAction> entry = iterator.next();
            PlayerActionType type = entry.getKey();
            PlayerAction action = entry.getValue();
            if (!action.tick()) {
                if (type == PlayerActionType.USE) {
                    releaseUse();
                } else if (type == PlayerActionType.ATTACK) {
                    stopMining();
                }
                continue;
            }
            this.executingAction = true;
            try {
                switch (type) {
                    case USE -> used = use();
                    case ATTACK -> {
                        if (!used && !this.player.isUsingItem()) {
                            attack(action.isContinuous());
                        }
                    }
                    case JUMP -> this.player.setJumping(true);
                    case DROP_ITEM -> this.player.dropOneItem(false);
                    case DROP_STACK -> this.player.dropOneItem(true);
                }
            } finally {
                this.executingAction = false;
            }
            if (action.isOnce()) {
                iterator.remove();
            }
            if (this.player.openContainer != this.player.inventoryContainer) {
                break;
            }
        }
    }

    private boolean use() {
        if (this.useCooldown > 0 || this.player.isUsingItem()) {
            return true;
        }
        this.player.clearRightClickCancelled();
        RaycastCollision target = this.player.getSelectedObject(1.0F, false, false, EnumEntityReachContext.FOR_INTERACTION);
        if (!ToolDurabilityProtection.canUse(this.player, target)) {
            return true;
        }
        RightClickFilter result = this.player.onPlayerRightClickChecked(target, new RightClickFilter(), 1.0F, false);
        if (result.allowsNoActions()) {
            return false;
        }
        this.usingStack = this.player.isUsingItem() ? this.player.getItemInUse() : null;
        this.useCooldown = 4;
        this.player.swingArm();
        return true;
    }

    private void attack(boolean continuous) {
        RaycastCollision target = this.player.getSelectedObject(1.0F, false, false, EnumEntityReachContext.FOR_MELEE_ATTACK);
        if (target == null) {
            stopMining();
            return;
        }
        if (target.isEntity()) {
            stopMining();
            // Carpet's continuous attack holds left click; repeated entity hits use interval mode.
            if (!continuous && target.getEntityHit().isEntityAlive()
                    && this.player.canReachEntity(target, EnumEntityReachContext.FOR_MELEE_ATTACK)
                    && ToolDurabilityProtection.canAttack(this.player, target.getEntityHit())) {
                this.player.attackTargetEntityWithCurrentItem(target.getEntityHit());
                this.player.swingArm();
            }
            return;
        }
        int x = target.block_hit_x;
        int y = target.block_hit_y;
        int z = target.block_hit_z;
        if (y >= this.player.mcServer.getBuildLimit() || !this.player.canMineAndEditBlock(x, y, z)
                || this.player.mcServer.isBlockProtected(this.player.worldObj, x, y, z, this.player)
                || !ToolDurabilityProtection.canMine(this.player, x, y, z)) {
            stopMining();
            return;
        }
        if (this.blockHitDelay > 0) {
            return;
        }
        Block block = target.getBlockHit();
        if (this.player.theItemInWorldManager.isCreative()) {
            stopMining();
            this.player.theItemInWorldManager.onBlockClicked(x, y, z, target.face_hit);
            this.blockHitDelay = 5;
        } else if (this.miningWorld != this.player.worldObj || this.blockX != x || this.blockY != y || this.blockZ != z
                || this.miningBlock != block || this.miningMetadata != this.player.worldObj.getBlockMetadata(x, y, z)
                || this.miningTool != this.player.getHeldItemStack()) {
            stopMining();
            float damage = this.player.getDamageVsBlock(x, y, z, true);
            if (damage <= 0) {
                return;
            }
            this.player.theItemInWorldManager.onBlockClicked(x, y, z, target.face_hit);
            if (damage >= 1) {
                this.blockHitDelay = 5;
                addMiningHunger();
            } else if (this.player.worldObj.getBlock(x, y, z) == block) {
                this.miningWorld = this.player.worldObj;
                this.miningBlock = block;
                this.miningMetadata = this.player.worldObj.getBlockMetadata(x, y, z);
                this.blockX = x;
                this.blockY = y;
                this.blockZ = z;
                this.miningTool = this.player.getHeldItemStack();
            }
        } else {
            this.blockDamage += this.player.getDamageVsBlock(x, y, z, true);
            addMiningHunger();
            if (this.blockDamage >= 1) {
                this.player.theItemInWorldManager.tryHarvestBlock(x, y, z);
                stopMining();
                this.blockHitDelay = 5;
            } else {
                this.miningWorld.destroyBlockInWorldPartially(this.player.entityId, x, y, z,
                        Block.getStageOfBlockDestruction(this.blockDamage));
            }
        }
        this.player.swingArm();
    }

    private void addMiningHunger() {
        this.player.addHungerServerSide(0.01F * EnchantmentHelper.getEnduranceModifier(this.player));
    }

    private void stopMining() {
        if (this.miningWorld != null) {
            this.miningWorld.destroyBlockInWorldPartially(this.player.entityId, this.blockX, this.blockY, this.blockZ, -1);
        }
        this.miningWorld = null;
        this.miningBlock = null;
        this.miningTool = null;
        this.blockDamage = 0;
    }

    private void releaseUse() {
        if (this.usingStack != null && this.player.getItemInUse() == this.usingStack) {
            this.player.stopUsingItem();
        }
        this.usingStack = null;
    }
}
