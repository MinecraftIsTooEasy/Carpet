package carpet.network.C2S;

import carpet.CarpetMod;
import carpet.inventory.FakePlayerSettingsContainer;
import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import net.minecraft.EntityPlayer;
import net.minecraft.ServerPlayer;
import net.minecraft.ResourceLocation;

public final class C2SFakeSettingsClickPacket implements Packet {

    public static final ResourceLocation CHANNEL = new ResourceLocation(CarpetMod.NAMESPACE, "c2s_food");

    private final int windowId;
    private final int slot;

    public C2SFakeSettingsClickPacket(int windowId, int slot) {
        this.windowId = windowId;
        this.slot = slot;
    }

    public C2SFakeSettingsClickPacket(PacketByteBuf buf) {
        this.windowId = buf.readInt();
        this.slot = buf.readInt();
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(this.windowId);
        buf.writeInt(this.slot);
    }

    @Override
    public void apply(EntityPlayer player) {
        if (!player.worldObj.isRemote && player instanceof ServerPlayer viewer
                && viewer.openContainer instanceof FakePlayerSettingsContainer menu && menu.windowId == this.windowId) {
            menu.handleClick(viewer, this.slot);
        }
    }

    @Override
    public ResourceLocation getChannel() {
        return CHANNEL;
    }
}
