package carpet.mixin;

import net.minecraft.EntityOtherPlayerMP;
import net.minecraft.NetClientHandler;
import net.minecraft.Packet20NamedEntitySpawn;
import net.minecraft.SpatialScaler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(NetClientHandler.class)
public abstract class NetClientHandlerMixin {

    @ModifyVariable(method = "handleNamedEntitySpawn(Lnet/minecraft/Packet20NamedEntitySpawn;)V", at = @At("STORE"), ordinal = 0)
    private EntityOtherPlayerMP initializePlayerRotation(EntityOtherPlayerMP player, Packet20NamedEntitySpawn packet) {
        // Initialize defaults before positioning, preserving later changes by other mods.
        float yaw = SpatialScaler.getRotation(packet.scaled_yaw);
        player.prevRotationYawHead = player.rotationYawHead = yaw;
        player.prevRenderYawOffset = player.renderYawOffset = yaw;
        return player;
    }
}
