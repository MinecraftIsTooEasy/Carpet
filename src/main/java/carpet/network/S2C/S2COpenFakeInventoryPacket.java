package carpet.network.S2C;

import carpet.CarpetClient;
import carpet.CarpetMod;
import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import net.minecraft.EntityPlayer;
import net.minecraft.ResourceLocation;

public final class S2COpenFakeInventoryPacket implements Packet {

    public static final ResourceLocation CHANNEL = new ResourceLocation(CarpetMod.NAMESPACE, "s2c_fake_inv");

    private final int windowId;
    private final String ownerName;
    private final boolean canEquipArmor;

    public S2COpenFakeInventoryPacket(int windowId, String ownerName, boolean canEquipArmor) {
        this.windowId = windowId;
        this.ownerName = ownerName;
        this.canEquipArmor = canEquipArmor;
    }

    public S2COpenFakeInventoryPacket(PacketByteBuf buf) {
        this.windowId = buf.readInt();
        this.ownerName = buf.readString();
        this.canEquipArmor = buf.readBoolean();
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(this.windowId);
        buf.writeString(this.ownerName);
        buf.writeBoolean(this.canEquipArmor);
    }

    @Override
    public void apply(EntityPlayer player) {
        if (player.worldObj.isRemote) CarpetClient.openFakeInventory(player, this.windowId, this.ownerName, this.canEquipArmor);
    }

    @Override
    public ResourceLocation getChannel() {
        return CHANNEL;
    }
}
