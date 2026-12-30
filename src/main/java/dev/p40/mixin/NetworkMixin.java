package dev.p40.mixin;

import dev.p40.NewChunks;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// TAIL runs on the client thread only
@Mixin(ClientPlayNetworkHandler.class)
public class NetworkMixin {
    @Inject(method = "onBlockUpdate", at = @At("TAIL"))
    private void p40$block(BlockUpdateS2CPacket packet, CallbackInfo ci) {
        NewChunks.blockUpdate(packet.getPos(), packet.getState());
    }

    @Inject(method = "onChunkDeltaUpdate", at = @At("TAIL"))
    private void p40$delta(ChunkDeltaUpdateS2CPacket packet, CallbackInfo ci) {
        packet.visitUpdates(NewChunks::blockUpdate);
    }
}
