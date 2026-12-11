package carpet.network.S2C;

import carpet.CarpetClient;
import carpet.CarpetMod;
import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import net.minecraft.EntityPlayer;
import net.minecraft.ResourceLocation;

public final class S2COpenFakeSettingsPacket implements Packet {

    public static final ResourceLocation CHANNEL = new ResourceLocation(CarpetMod.NAMESPACE, "s2c_food");

    private final int windowId;
    // Retained in the packet format for compatibility with existing clients.
    private final String ownerName;

    public S2COpenFakeSettingsPacket(int windowId, String ownerName) {
        this.windowId = windowId;
        this.ownerName = ownerName;
    }

    public S2COpenFakeSettingsPacket(PacketByteBuf buf) {
        this.windowId = buf.readInt();
        this.ownerName = buf.readString();
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(this.windowId);
        buf.writeString(this.ownerName);
    }

    @Override
    public void apply(EntityPlayer player) {
        if (player.worldObj.isRemote) {
            CarpetClient.openFakeSettings(player, this.windowId);
        }
    }

    @Override
    public ResourceLocation getChannel() {
        return CHANNEL;
    }
}
