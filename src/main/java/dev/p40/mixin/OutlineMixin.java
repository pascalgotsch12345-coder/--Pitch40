package dev.p40.mixin;

import dev.p40.Feature;
import dev.p40.Pitch40;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Player ESP: the vanilla glow outline, visible through walls
@Mixin(MinecraftClient.class)
public class OutlineMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void p40$esp(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Feature.PLAYER_ESP.on && entity instanceof PlayerEntity
                && MinecraftClient.getInstance().player != null
                && entity != MinecraftClient.getInstance().player
                && entity.distanceTo(MinecraftClient.getInstance().player) <= Pitch40.cfg("esp_range")) cir.setReturnValue(true);
    }
}
