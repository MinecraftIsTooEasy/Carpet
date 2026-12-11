package carpet.mixin;

import carpet.logging.LoggerRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.ILogAgent;
import net.minecraft.NetHandler;
import net.minecraft.Packet;
import net.minecraft.TcpConnection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.net.Socket;

@Mixin(TcpConnection.class)
public class TcpConnectionMixin {

    @Shadow private NetHandler theNetHandler;

    @WrapOperation(method = "readPacket", at = @At(value = "INVOKE", target = "Lnet/minecraft/Packet;readPacket(Lnet/minecraft/ILogAgent;Ljava/io/DataInput;ZLjava/net/Socket;)Lnet/minecraft/Packet;"))
    private Packet countIncoming(ILogAgent log, DataInput input, boolean server, Socket socket, Operation<Packet> original) throws IOException {
        Packet packet = original.call(log, input, server, socket);
        if (server && packet != null) {
            LoggerRegistry.incomingPacket();
        }
        return packet;
    }

    @WrapOperation(method = "sendPacket", at = @At(value = "INVOKE", target = "Lnet/minecraft/Packet;writePacket(Lnet/minecraft/Packet;Ljava/io/DataOutput;)V"))
    private void countOutgoing(Packet packet, DataOutput output, Operation<Void> original) throws IOException {
        original.call(packet, output);
        if (this.theNetHandler.isServerHandler()) {
            LoggerRegistry.outgoingPacket();
        }
    }
}
