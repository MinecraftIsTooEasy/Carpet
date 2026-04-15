package com.inf1nlty.carpet.network.S2C;

import com.inf1nlty.carpet.CarpetMod;
import com.inf1nlty.carpet.util.ClientTickRateState;
import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.EntityPlayer;
import net.minecraft.ResourceLocation;

public class S2CTickStatePacket implements Packet {

    public static final ResourceLocation CHANNEL = new ResourceLocation(CarpetMod.NAMESPACE, "s2c_tick_state");

    private final float serverTps;
    private final float timerSpeed;
    private final boolean autoSync;

    public S2CTickStatePacket(float serverTps, float timerSpeed, boolean autoSync) {
        this.serverTps = clampTps(serverTps);
        this.timerSpeed = clampTimerSpeed(timerSpeed);
        this.autoSync = autoSync;
    }

    public S2CTickStatePacket(PacketByteBuf buf) {
        this.serverTps = clampTps(buf.readFloat());
        this.timerSpeed = clampTimerSpeed(buf.readFloat());
        this.autoSync = buf.readBoolean();
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeFloat(serverTps);
        buf.writeFloat(timerSpeed);
        buf.writeBoolean(autoSync);
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void apply(EntityPlayer player) {
        ClientTickRateState.setServerTps(serverTps);
        ClientTickRateState.setTimerSpeed(timerSpeed);
        ClientTickRateState.setAutoSync(autoSync);
    }

    @Override
    public ResourceLocation getChannel() {
        return CHANNEL;
    }

    private static float clampTps(float tps) {
        if (Float.isNaN(tps) || Float.isInfinite(tps)) return 20.0F;
        return Math.max(0.1F, Math.min(10000.0F, tps));
    }

    private static float clampTimerSpeed(float speed) {
        if (Float.isNaN(speed) || Float.isInfinite(speed)) return 1.0F;
        return Math.max(0.1F, Math.min(20.0F, speed));
    }
}
