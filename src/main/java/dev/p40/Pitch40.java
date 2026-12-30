package dev.p40;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class Pitch40 implements ClientModInitializer {
    static final Map<String, Integer> CFG = new LinkedHashMap<>();
    static String status = "";
    private boolean spiralActive, bright, climbing;
    private final Map<String, BlockPos> seen = new HashMap<>();
    private Object seenWorld;
    private double wx, wz;
    private int leg;

    public static int cfg(String key) { return CFG.get(key); }

    @Override
    public void onInitializeClient() {
        loadConfig();
        NewChunks.init();
        KeyBinding fly = key("Toggle Pitch40", GLFW.GLFW_KEY_P);
        KeyBinding auto = key("Toggle spiral search", GLFW.GLFW_KEY_O);
        KeyBinding menu = key("Open menu", GLFW.GLFW_KEY_RIGHT_SHIFT);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var p = client.player;
            if (p == null) {
                Feature.PITCH40.on = Feature.SPIRAL.on = spiralActive = false;
                status = "";
                return;
            }
            while (menu.wasPressed()) client.setScreen(new Menu());
            while (fly.wasPressed()) Feature.PITCH40.toggle();
            while (auto.wasPressed()) Feature.SPIRAL.toggle();

            if (Feature.FULLBRIGHT.on) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
                bright = true;
            } else if (bright) {
                p.removeStatusEffect(StatusEffects.NIGHT_VISION);
                bright = false;
            }

            if (Feature.SPIRAL.on && !spiralActive) {
                leg = 0;
                wx = p.getX();
                wz = p.getZ();
            }
            spiralActive = Feature.SPIRAL.on;

            trackPlayers(client, p);

            boolean flying = Feature.PITCH40.on || Feature.SPIRAL.on;
            if (flying && p.getY() < cfg("low")) {
                Feature.PITCH40.on = Feature.SPIRAL.on = flying = false;
                alert(p, "Too low. Get above Y " + cfg("high") + " first.");
            }
            if (!flying) climbing = false;
            status = Feature.SPIRAL.on ? "SPIRAL leg " + leg : flying ? "PITCH40" : "";
            if (flying) tick(client, p);
        });
    }

    // Alerts when the server stops sending a player, with their last position
    private void trackPlayers(MinecraftClient client, ClientPlayerEntity p) {
        if (client.world != seenWorld) {
            seenWorld = client.world;
            seen.clear();
        }
        var visible = new HashMap<String, BlockPos>();
        for (var other : client.world.getPlayers()) {
            if (other != p) visible.put(other.getName().getString(), other.getBlockPos());
        }
        if (Feature.PLAYER_ESP.on && cfg("last_seen") == 1) {
            seen.forEach((name, pos) -> {
                if (!visible.containsKey(name)) alert(p, name + " last seen at " + pos.toShortString());
            });
        }
        seen.clear();
        seen.putAll(visible);
    }

    private void tick(MinecraftClient client, ClientPlayerEntity p) {
        var chest = p.getEquippedStack(EquipmentSlot.CHEST);
        boolean hurt = p.getHealth() + p.getAbsorptionAmount() <= cfg("logout_health");
        boolean worn = chest.isOf(Items.ELYTRA) && chest.getMaxDamage() - chest.getDamage() < cfg("elytra_min");
        if (Feature.AUTO_LOGOUT.on && (hurt || worn)) {
            Feature.PITCH40.on = Feature.SPIRAL.on = false;
            client.getNetworkHandler().getConnection().disconnect(
                    Text.literal("Pitch40 auto-logout: " + (hurt ? "low health" : "elytra almost broken")));
            return;
        }
        if (!p.isGliding()) return;

        if (p.getY() <= cfg("low")) climbing = true;
        else if (p.getY() >= cfg("high")) climbing = false;
        p.setPitch(p.getPitch() + MathHelper.clamp((climbing ? -cfg("angle") : cfg("angle")) - p.getPitch(), -cfg("pitch_speed"), cfg("pitch_speed")));
        if (!Feature.SPIRAL.on) return;

        double dx = wx - p.getX(), dz = wz - p.getZ();
        if (dx * dx + dz * dz < 48 * 48) {
            leg++;
            int len = cfg("spacing") * ((leg + 1) / 2);
            switch ((leg - 1) % 4) {
                case 0 -> wx += len;
                case 1 -> wz += len;
                case 2 -> wx -= len;
                default -> wz -= len;
            }
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        p.setYaw(p.getYaw() + MathHelper.clamp(MathHelper.wrapDegrees(yaw - p.getYaw()), -cfg("turn"), cfg("turn")));
    }

    static void alert(ClientPlayerEntity p, String msg) {
        p.sendMessage(Text.literal("[P40] " + msg), false);
        p.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding(name, InputUtil.Type.KEYSYM, code, "Pitch40"));
    }

    private static void loadConfig() {
        for (Setting s : Setting.values()) CFG.put(s.key, s.def);
        try {
            if (Files.exists(configFile())) {
                for (String line : Files.readAllLines(configFile())) {
                    String[] kv = line.split("=", 2);
                    if (kv.length == 2 && CFG.containsKey(kv[0].trim()) && kv[1].trim().matches("-?\\d{1,6}"))
                        CFG.put(kv[0].trim(), Integer.parseInt(kv[1].trim()));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        for (Setting s : Setting.values()) CFG.put(s.key, Math.clamp(cfg(s.key), s.min, s.max));
        saveConfig();
    }

    static void saveConfig() {
        var lines = new ArrayList<String>();
        CFG.forEach((k, v) -> lines.add(k + "=" + v));
        try {
            Files.write(configFile(), lines);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("pitch40.properties");
    }
}
