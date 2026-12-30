package me.anarchy;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

public class AnarchyClient implements ClientModInitializer {
    enum Module {
        FLY("Fly", GLFW.GLFW_KEY_G),
        KILLAURA("KillAura", GLFW.GLFW_KEY_R),
        NOFALL("NoFall", GLFW.GLFW_KEY_N),
        SPRINT("AutoSprint", GLFW.GLFW_KEY_V),
        FULLBRIGHT("Fullbright", GLFW.GLFW_KEY_B),
        CHUNKFINDER("ChunkFinder", GLFW.GLFW_KEY_C),
        PLAYERFINDER("PlayerFinder", GLFW.GLFW_KEY_P),
        FREECAM("Freecam", GLFW.GLFW_KEY_U);

        final String label;
        final int defaultKey;
        KeyBinding key;
        boolean on;
        Module(String label, int defaultKey) { this.label = label; this.defaultKey = defaultKey; }
    }

    @Override
    public void onInitializeClient() {
        for (Module m : Module.values()) {
            m.key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                m.label, InputUtil.Type.KEYSYM, m.defaultKey, "Anarchy Client"));
        }
        ChunkFinder.register();
        Swing.register();
        PlayerEsp.register();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register((ctx, counter) -> Hud.render(ctx));
    }

    private void tick(MinecraftClient mc) {
        var player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) {
            Module.FREECAM.on = false;
            Freecam.stop(mc);
            return;
        }

        for (Module m : Module.values()) {
            while (m.key.wasPressed()) {
                m.on = !m.on;
                if (!m.on) disable(m, mc);
            }
        }

        if (Module.CHUNKFINDER.on) ChunkFinder.tick(mc);
        if (Module.FREECAM.on && (!player.isAlive() || player.hurtTime > 0
                || (Freecam.camera != null && Freecam.camera.getWorld() != mc.world))) {
            Module.FREECAM.on = false; // hit, died or changed world
            Freecam.stop(mc);
        }
        if (Module.FREECAM.on) Freecam.tick(mc);
        Swing.tick();
        if (Module.FLY.on) {
            player.getAbilities().flying = true;
            player.getAbilities().setFlySpeed(0.1f);
        }
        if (Module.NOFALL.on && player.fallDistance > 2f) {
            player.networkHandler.sendPacket(
                new PlayerMoveC2SPacket.OnGroundOnly(true, player.horizontalCollision));
        }
        if (Module.SPRINT.on && player.forwardSpeed > 0 && !player.horizontalCollision) {
            player.setSprinting(true);
        }
        if (Module.FULLBRIGHT.on) {
            player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
        }
        if (Module.KILLAURA.on && mc.currentScreen == null
                && player.getAttackCooldownProgress(0f) >= 1f) {
            for (Entity e : mc.world.getEntities()) {
                boolean target = e instanceof PlayerEntity || e instanceof HostileEntity;
                if (e != player && target && e.isAlive() && player.distanceTo(e) <= 3.5f) {
                    mc.interactionManager.attackEntity(player, e);
                    player.swingHand(Hand.MAIN_HAND);
                    break;
                }
            }
        }
    }

    private void disable(Module m, MinecraftClient mc) {
        var player = mc.player;
        if (m == Module.FLY) {
            player.getAbilities().setFlySpeed(0.05f);
            if (!player.isCreative() && !player.isSpectator()) player.getAbilities().flying = false;
        }
        if (m == Module.FULLBRIGHT) player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        if (m == Module.CHUNKFINDER) ChunkFinder.clear();
        if (m == Module.FREECAM) Freecam.stop(mc);
    }
}
