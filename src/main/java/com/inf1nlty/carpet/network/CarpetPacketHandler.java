package com.inf1nlty.carpet.network;

import com.inf1nlty.carpet.network.S2C.S2CTickStatePacket;
import moddedmite.rustedironcore.network.PacketReader;

public class CarpetPacketHandler {

    public static void registerAllPackets() {
        PacketReader.registerClientPacketReader(S2CTickStatePacket.CHANNEL, S2CTickStatePacket::new);
    }
}
