package carpet.network.S2C;

import carpet.CarpetMod;
import carpet.util.FakePlayerClientAccess;
import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.ResourceLocation;

public final class S2CFakePlayerPacket implements Packet {

    public static final ResourceLocation CHANNEL = new ResourceLocation(CarpetMod.NAMESPACE, "s2c_fake");

    private final int entityId;

    public S2CFakePlayerPacket(int entityId) {
        this.entityId = entityId;
    }

    public S2CFakePlayerPacket(PacketByteBuf buf) {
        this.entityId = buf.readInt();
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(this.entityId);
    }

    @Override
    public void apply(EntityPlayer player) {
        if (player.worldObj.isRemote) {
            Entity entity = player.worldObj.getEntityByID(this.entityId);
            if (entity instanceof EntityPlayer) {
                ((FakePlayerClientAccess) entity).carpet$markFakePlayer();
            }
        }
    }

    @Override
    public ResourceLocation getChannel() {
        return CHANNEL;
    }
}
