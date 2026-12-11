package carpet.mixin;

import carpet.network.S2C.S2CFakePlayerPacket;
import carpet.util.FakePlayerController;
import moddedmite.rustedironcore.network.Network;
import net.minecraft.Entity;
import net.minecraft.EntityTrackerEntry;
import net.minecraft.Packet29DestroyEntity;
import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(EntityTrackerEntry.class)
public abstract class EntityTrackerEntryMixin {

    @Shadow public Entity myEntity;

    @Inject(method = "tryStartWachingThis(Lnet/minecraft/ServerPlayer;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/NetServerHandler;sendPacketToPlayer(Lnet/minecraft/Packet;)V", ordinal = 0))
    private void sendPendingFakeRemoval(ServerPlayer viewer, CallbackInfo ci) {
        if (this.myEntity instanceof ServerPlayer fake && FakePlayerController.isFakePlayer(fake)) {
            List<?> pendingRemovals = viewer.destroyedItemsNetCache;
            if (pendingRemovals.removeIf(Integer.valueOf(fake.entityId)::equals)) {
                // Respawns reuse the entity ID; remove the old client entity before spawning its replacement.
                viewer.playerNetServerHandler.sendPacketToPlayer(new Packet29DestroyEntity(fake.entityId));
            }
        }
    }

    @Inject(method = "tryStartWachingThis(Lnet/minecraft/ServerPlayer;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/NetServerHandler;sendPacketToPlayer(Lnet/minecraft/Packet;)V", ordinal = 0, shift = At.Shift.AFTER))
    private void identifyFakePlayer(ServerPlayer viewer, CallbackInfo ci) {
        if (this.myEntity instanceof ServerPlayer fake && FakePlayerController.isFakePlayer(fake)) {
            // Respawning players may be tracked before they rejoin the server's online-player list.
            Network.sendToClient(viewer, new S2CFakePlayerPacket(fake.entityId));
        }
    }
}
