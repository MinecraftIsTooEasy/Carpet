package carpet.util;

import carpet.network.S2C.S2CPathLogPacket;
import moddedmite.rustedironcore.network.Network;
import net.minecraft.ChunkCoordinates;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EntityVillager;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.MathHelper;
import net.minecraft.NBTTagCompound;
import net.minecraft.ServerPlayer;
import net.minecraft.Vec3;
import net.minecraft.Village;
import net.minecraft.VillageDoorInfo;
import net.minecraft.World;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;

public class MobAI {

    private static final EnumSet<Aspect> tracking = EnumSet.noneOf(Aspect.class);
    private static final Map<EntityVillager, Display> displays = new WeakHashMap<>();

    public enum Aspect {

        IRON_GOLEM_SPAWNING, BREEDING
    }

    public static void start(Aspect aspect) {
        tracking.add(aspect);
    }

    public static boolean isTracking(Aspect aspect) {
        return tracking.contains(aspect);
    }

    public static void clear() {
        displays.forEach((villager, display) -> {
            if (villager.getCustomNameTag().equals(display.lastText)) {
                villager.setCustomNameTag(display.name);
                villager.setAlwaysRenderNameTag(display.visible);
            }
        });
        displays.clear();
        tracking.clear();
    }

    private static Village village(EntityVillager villager) {
        return villager.worldObj.villageCollectionObj.findNearestVillage(MathHelper.floor_double(villager.posX),
                MathHelper.floor_double(villager.posY), MathHelper.floor_double(villager.posZ), 0);
    }

    public static void update(Entity entity) {
        if (!(entity instanceof EntityVillager villager) || entity.worldObj.isRemote || tracking.isEmpty()) return;
        Display display = displays.computeIfAbsent(villager, ignored -> new Display(villager.getCustomNameTag(), villager.getAlwaysRenderNameTag()));
        if (display.lastText != null && !villager.getCustomNameTag().equals(display.lastText)) {
            display.name = villager.getCustomNameTag();
            display.visible = villager.getAlwaysRenderNameTag();
        }
        Village village = village(villager);
        int villagers = village == null ? 0 : village.getNumVillagers();
        int doors = village == null ? 0 : village.getNumVillageDoors();
        if (tracking.contains(Aspect.IRON_GOLEM_SPAWNING)) {
            int golems = village == null ? 0 : ((VillageAccess) village).carpet$getGolemCount();
            int cap = villagers / 10;
            display.lastText = (doors > 20 && golems < cap ? "\u00a7a" : "\u00a7c") + "G: " + golems + "/" + cap + " | V: " + villagers + " | D: " + doors;
        } else {
            int cap = (int) ((float) doors * 0.35D);
            boolean available = village != null && village.isMatingSeason() && villagers < cap && villager.getGrowingAge() == 0;
            display.lastText = (available ? "\u00a7a" : "\u00a7c") + "Age: " + villager.getGrowingAge() + " | V: " + villagers + "/" + cap + " | D: " + doors
                    + (villager.isMating() ? " | \u2665" : "");
        }
        villager.setCustomNameTag(display.lastText);
        villager.setAlwaysRenderNameTag(true);
    }

    public static void preserveName(EntityVillager villager, NBTTagCompound tag) {
        Display display = displays.get(villager);
        if (display == null || !villager.getCustomNameTag().equals(display.lastText)) return;
        tag.setString("CustomName", display.name);
        tag.setBoolean("CustomNameVisible", display.visible);
    }

    public static boolean interact(EntityVillager villager, EntityPlayer player, ItemStack stack) {
        if (!tracking.contains(Aspect.BREEDING)) return false;
        if (player instanceof ServerPlayer serverPlayer) {
            Village village = village(villager);
            if (village == null) {
                Network.sendToClient(serverPlayer, line(villager, villager.posX, villager.posY + 2, villager.posZ, false));
            } else if (stack != null && stack.getItem() == Item.emerald) {
                ChunkCoordinates center = village.getCenter();
                Network.sendToClient(serverPlayer, line(villager, center.posX + 0.5, center.posY + 0.5, center.posZ + 0.5, true));
            } else if (stack != null && stack.getItem() == Item.doorWood) {
                for (Object object : village.getVillageDoorInfoList()) {
                    VillageDoorInfo door = (VillageDoorInfo) object;
                    Network.sendToClient(serverPlayer, line(villager, door.posX + 0.5, door.posY + 1, door.posZ + 0.5, true));
                }
            }
        }
        return true;
    }

    private static S2CPathLogPacket line(EntityVillager villager, double x, double y, double z, boolean success) {
        return new S2CPathLogPacket(villager.posX, villager.posY + 1, villager.posZ, x, y, z, 1, success);
    }

    public static void golemAttempt(World world, Village village, Vec3 result) {
        if (world.isRemote || !tracking.contains(Aspect.IRON_GOLEM_SPAWNING)) return;
        ChunkCoordinates center = village.getCenter();
        for (Object object : world.playerEntities) {
            if (object instanceof ServerPlayer player && player.getDistanceSq(center.posX, center.posY, center.posZ) < 32 * 32) {
                Network.sendToClient(player, new S2CPathLogPacket(center.posX, center.posY + 2, center.posZ,
                        result == null ? center.posX : result.xCoord, result == null ? center.posY + 3 : result.yCoord,
                        result == null ? center.posZ : result.zCoord, 1, result != null));
            }
        }
    }

    private static class Display {

        private String name;
        private boolean visible;
        private String lastText;

        private Display(String name, boolean visible) {
            this.name = name;
            this.visible = visible;
        }
    }
}
