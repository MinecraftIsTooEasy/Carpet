package com.inf1nlty.carpet.util;

import net.minecraft.Packet250CustomPayload;
import net.minecraft.ServerPlayer;
import net.minecraft.server.MinecraftServer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class TickRateSyncNetwork {
    public static final String CHANNEL = "CARPET|TR";
    private static final byte VERSION = 1;

    private TickRateSyncNetwork() {
    }

    public static void broadcastClientTimerSpeed(MinecraftServer server, float timerSpeed) {
        if (server == null) {
            return;
        }

        Packet250CustomPayload packet = createClientTimerSpeedPacket(timerSpeed);
        server.getConfigurationManager().sendPacketToAllPlayers(packet);
    }

    public static void sendClientTimerSpeed(ServerPlayer player, float timerSpeed) {
        if (player == null) {
            return;
        }
        player.sendPacket(createClientTimerSpeedPacket(timerSpeed));
    }

    public static float decodeClientTimerSpeed(byte[] data) {
        if (data == null || data.length == 0) {
            return 1.0F;
        }

        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(data))) {
            byte version = input.readByte();
            if (version != VERSION) {
                return 1.0F;
            }
            float speed = input.readFloat();
            if (Float.isNaN(speed) || Float.isInfinite(speed)) {
                return 1.0F;
            }
            return Math.max(0.1F, Math.min(20.0F, speed));
        } catch (IOException ignored) {
            return 1.0F;
        }
    }

    private static Packet250CustomPayload createClientTimerSpeedPacket(float timerSpeed) {
        float clamped = Float.isNaN(timerSpeed) || Float.isInfinite(timerSpeed)
                ? 1.0F
                : Math.max(0.1F, Math.min(20.0F, timerSpeed));

        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             DataOutputStream dos = new DataOutputStream(bos)) {
            dos.writeByte(VERSION);
            dos.writeFloat(clamped);
            return new Packet250CustomPayload(CHANNEL, bos.toByteArray());
        } catch (IOException e) {
            return new Packet250CustomPayload(CHANNEL, new byte[0]);
        }
    }
}
