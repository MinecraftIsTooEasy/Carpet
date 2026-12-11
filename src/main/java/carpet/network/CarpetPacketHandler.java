package carpet.network;

import carpet.network.S2C.S2CTickStatePacket;
import carpet.network.S2C.S2COpenFakeInventoryPacket;
import carpet.network.S2C.S2CFakePlayerPacket;
import moddedmite.rustedironcore.network.PacketReader;
import carpet.network.S2C.S2COpenFakeSettingsPacket;
import carpet.network.C2S.C2SFakeSettingsClickPacket;
import carpet.network.S2C.S2CPathLogPacket;

public class CarpetPacketHandler {

    public static void registerAllPackets() {
        PacketReader.registerClientPacketReader(S2CTickStatePacket.CHANNEL, S2CTickStatePacket::new);
        PacketReader.registerClientPacketReader(S2CPathLogPacket.CHANNEL, S2CPathLogPacket::new);
        PacketReader.registerClientPacketReader(S2COpenFakeInventoryPacket.CHANNEL, S2COpenFakeInventoryPacket::new);
        PacketReader.registerClientPacketReader(S2CFakePlayerPacket.CHANNEL, S2CFakePlayerPacket::new);
        PacketReader.registerClientPacketReader(S2COpenFakeSettingsPacket.CHANNEL, S2COpenFakeSettingsPacket::new);
        PacketReader.registerServerPacketReader(C2SFakeSettingsClickPacket.CHANNEL, C2SFakeSettingsClickPacket::new);
    }
}
