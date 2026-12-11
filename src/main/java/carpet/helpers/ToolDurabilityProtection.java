package carpet.helpers;

import net.minecraft.Block;
import net.minecraft.BlockBreakInfo;
import net.minecraft.Curse;
import net.minecraft.Entity;
import net.minecraft.EntityDragonPart;
import net.minecraft.EntityLivingBase;
import net.minecraft.EntitySheep;
import net.minecraft.ItemHoe;
import net.minecraft.ItemMattock;
import net.minecraft.ItemShears;
import net.minecraft.ItemStack;
import net.minecraft.ItemTool;
import net.minecraft.RaycastCollision;
import net.minecraft.ServerPlayer;

/** Checks native wear before Unbreaking so random damage reduction cannot risk the final point. */
public final class ToolDurabilityProtection {

    public static boolean canMine(ServerPlayer player, int x, int y, int z) {
        ItemStack stack = player.getHeldItemStack();
        if (!isDamageableTool(stack) || player.inCreativeMode()) {
            return true;
        }
        Block block = player.worldObj.getBlock(x, y, z);
        if (block == null) {
            return true;
        }
        int metadata = player.worldObj.getBlockMetadata(x, y, z);
        ItemTool tool = (ItemTool) stack.getItem();
        if (block.getBlockHardness(metadata) <= 0 || block.isPortable(player.worldObj, player, x, y, z)
                || tool.getStrVsBlock(block, metadata) <= 1) {
            return true;
        }
        BlockBreakInfo info = new BlockBreakInfo(player.worldObj, x, y, z).setHarvestedBy(player);
        return canSpend(player, stack, tool.getToolDecayFromBreakingBlock(info));
    }

    public static boolean canAttack(ServerPlayer player, Entity target) {
        ItemStack stack = player.getHeldItemStack();
        if (!isDamageableTool(stack) || player.inCreativeMode()) {
            return true;
        }
        if (target instanceof EntityDragonPart part && part.entityDragonObj instanceof EntityLivingBase dragon) {
            target = dragon;
        }
        return !(target instanceof EntityLivingBase living)
                || canSpend(player, stack, ((ItemTool) stack.getItem()).getToolDecayFromAttackingEntity(stack, living));
    }

    public static boolean canUse(ServerPlayer player, RaycastCollision target) {
        ItemStack stack = player.getHeldItemStack();
        if (!isDamageableTool(stack) || player.inCreativeMode()) {
            return true;
        }
        if (stack.getRemainingDurability() <= 1) {
            return false;
        }
        ItemTool tool = (ItemTool) stack.getItem();
        if (tool instanceof ItemHoe || tool instanceof ItemMattock) {
            return canSpend(player, stack, 50);
        }
        if (tool instanceof ItemShears && target != null) {
            if (target.isEntity() && target.getEntityHit() instanceof EntitySheep sheep && !sheep.getSheared() && !sheep.isChild()) {
                return canSpend(player, stack, 50);
            }
            if (target.isBlock() && target.getBlockHit().canSilkHarvest(target.block_hit_metadata)
                    && tool.isEffectiveAgainstBlock(target.getBlockHit(), target.block_hit_metadata)) {
                BlockBreakInfo info = new BlockBreakInfo(player.worldObj, target.block_hit_x, target.block_hit_y, target.block_hit_z)
                        .setHarvestedBy(player);
                return canSpend(player, stack, tool.getToolDecayFromBreakingBlock(info));
            }
        }
        return true;
    }

    public static boolean isDamageableTool(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemTool && stack.isItemStackDamageable();
    }

    private static boolean canSpend(ServerPlayer player, ItemStack stack, int damage) {
        long cost = player.hasCurse(Curse.equipment_decays_faster, false) ? (long) damage * 2 : damage;
        return cost <= 0 || stack.getRemainingDurability() > cost;
    }
}
