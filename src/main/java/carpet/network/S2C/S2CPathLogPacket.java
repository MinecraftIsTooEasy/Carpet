package carpet.network.S2C;

import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumParticle;
import net.minecraft.ResourceLocation;

public class S2CPathLogPacket implements Packet {

    public static final ResourceLocation CHANNEL = new ResourceLocation("carpet", "path_log");
    private final double x;
    private final double y;
    private final double z;
    private final double targetX;
    private final double targetY;
    private final double targetZ;
    private final float severity;
    private final boolean success;

    public S2CPathLogPacket(double x, double y, double z, double targetX, double targetY, double targetZ, float severity, boolean success) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
        this.severity = severity;
        this.success = success;
    }

    public S2CPathLogPacket(PacketByteBuf buf) {
        this(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readBoolean());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeDouble(this.targetX);
        buf.writeDouble(this.targetY);
        buf.writeDouble(this.targetZ);
        buf.writeFloat(this.severity);
        buf.writeBoolean(this.success);
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void apply(EntityPlayer player) {
        double dx = this.targetX - this.x;
        double dy = this.targetY - this.y;
        double dz = this.targetZ - this.z;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!Double.isFinite(length)) {
            return;
        }
        int points = Math.min(4096, Math.max(1, (int) Math.ceil(length * 2)));
        for (int i = 0; i <= points; i++) {
            double progress = (double) i / points;
            player.worldObj.spawnParticle(EnumParticle.reddust, this.x + dx * progress, this.y + dy * progress, this.z + dz * progress,
                    1.0D, this.severity < 2 ? 1 : this.severity < 4 ? 0.47D : 0, 0);
        }
        for (int i = 0; i < 5; i++) {
            player.worldObj.spawnParticle(this.success ? EnumParticle.happyVillager : EnumParticle.angryVillager,
                    this.targetX, this.targetY, this.targetZ, 0, 0, 0);
        }
    }

    @Override
    public ResourceLocation getChannel() {
        return CHANNEL;
    }
}
