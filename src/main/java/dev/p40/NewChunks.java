package dev.p40;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.WorldChunk;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class NewChunks {
    private static final Map<Long, Long> pending = new HashMap<>();   // chunk -> load time
    private static final Map<Long, Boolean> result = new HashMap<>(); // chunk -> is new
    private static final Set<Long> stashes = new HashSet<>();
    private static ClientWorld world;
    private static Path chunkFile, stashFile;

    static void init() {
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Toggle chunk map", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "Pitch40"));

        ClientChunkEvents.CHUNK_LOAD.register((w, chunk) -> {
            reset(w);
            long key = chunk.getPos().toLong();
            if (!result.containsKey(key)) pending.put(key, System.currentTimeMillis());
            scan(chunk);
        });
        ClientChunkEvents.CHUNK_UNLOAD.register((w, chunk) -> pending.remove(chunk.getPos().toLong()));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) Feature.MAP.toggle();
            if (client.world == null || client.world != world) return;
            long now = System.currentTimeMillis();
            pending.entrySet().removeIf(e -> {
                if (now - e.getValue() < Pitch40.cfg("window_ms")) return false;
                record(e.getKey(), false);
                return true;
            });
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            var client = MinecraftClient.getInstance();
            if (client.player == null) return;
            int RADIUS = Pitch40.cfg("radius"), CELL = Pitch40.cfg("zoom");
            int size = (RADIUS * 2 + 1) * CELL;
            if (!Pitch40.status.isEmpty())
                ctx.drawTextWithShadow(client.textRenderer, Pitch40.status, 4, Feature.MAP.on ? size + 8 : 4, 0xFFFFFFFF);
            if (!Feature.MAP.on) return;
            ChunkPos me = client.player.getChunkPos();
            ctx.fill(4, 4, 4 + size, 4 + size, 0x90000000);
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    long key = ChunkPos.toLong(me.x + dx, me.z + dz);
                    Boolean isNew = result.get(key);
                    boolean stash = stashes.contains(key);
                    if (isNew == null && !stash) continue;
                    int x = 4 + (dx + RADIUS) * CELL, y = 4 + (dz + RADIUS) * CELL;
                    int color = stash ? 0xFFFFDD00 : isNew ? 0xFFDD3333 : 0xFF33CC55;
                    ctx.fill(x, y, x + CELL, y + CELL, color);
                }
            }
            int c = 4 + RADIUS * CELL;
            ctx.fill(c, c, c + CELL, c + CELL, 0xFFFFFFFF);
        });
    }

    public static void blockUpdate(BlockPos pos, BlockState state) {
        var fluid = state.getFluidState();
        if (fluid.isEmpty() || fluid.isStill()) return;
        long key = new ChunkPos(pos).toLong();
        if (pending.remove(key) != null) record(key, true);
    }

    private static void scan(WorldChunk chunk) {
        if (!Feature.BASE_FINDER.on) return;
        int maxY = Pitch40.cfg("max_y");
        int containers = 0, valuables = 0, rotated = 0;
        boolean structure = false;
        BlockPos at = null;
        for (var be : chunk.getBlockEntities().values()) {
            BlockState state = be.getCachedState();
            if (state.isOf(Blocks.TRIAL_SPAWNER) || state.isOf(Blocks.VAULT)
                    || state.isOf(Blocks.SCULK_SHRIEKER)) structure = true;
            if (be.getPos().getY() >= maxY) continue;
            if (state.getBlock() instanceof ShulkerBoxBlock || state.isOf(Blocks.ENDER_CHEST)
                    || state.isOf(Blocks.ENCHANTING_TABLE) || state.isOf(Blocks.BEACON)) valuables++;
            else if (state.isOf(Blocks.CHEST) || state.isOf(Blocks.TRAPPED_CHEST) || state.isOf(Blocks.BARREL)
                    || state.isOf(Blocks.HOPPER) || state.getBlock() instanceof AbstractFurnaceBlock) containers++;
            else continue;
            at = be.getPos();
        }
        // Natural deepslate is upright, so sideways deepslate points to a player
        var pos = new BlockPos.Mutable();
        int x0 = chunk.getPos().getStartX(), z0 = chunk.getPos().getStartZ();
        for (int y = chunk.getBottomY(); y < maxY; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    BlockState state = chunk.getBlockState(pos.set(x0 + x, y, z0 + z));
                    if (state.isOf(Blocks.DEEPSLATE) && state.get(PillarBlock.AXIS) != Direction.Axis.Y) {
                        rotated++;
                        if (at == null) at = pos.toImmutable();
                    }
                }
            }
        }
        if (structure) containers = 0; // trial chamber / deep dark loot
        if (at == null || containers + valuables * 10 + rotated * 2 < Pitch40.cfg("stash_score")
                || !stashes.add(chunk.getPos().toLong())) return;
        append(stashFile, at.getX() + "," + at.getY() + "," + at.getZ() + ","
                + containers + "," + valuables + "," + rotated);
        var player = MinecraftClient.getInstance().player;
        if (player != null) Pitch40.alert(player, "Base signs at " + at.getX() + " " + at.getY() + " " + at.getZ()
                + ": " + containers + " containers, " + valuables + " valuables, " + rotated + " sideways deepslate");
    }

    private static void reset(ClientWorld w) {
        if (w == world) return;
        world = w;
        pending.clear();
        result.clear();
        stashes.clear();
        var server = MinecraftClient.getInstance().getCurrentServerEntry();
        String id = ((server == null ? "local" : server.address) + "_" + w.getRegistryKey().getValue())
                .replaceAll("[^A-Za-z0-9.-]", "_");
        Path dir = FabricLoader.getInstance().getGameDir().resolve("pitch40");
        chunkFile = dir.resolve(id + "_chunks.csv");
        stashFile = dir.resolve(id + "_stashes.csv");
        try {
            Files.createDirectories(dir);
            if (Files.exists(chunkFile)) {
                for (String line : Files.readAllLines(chunkFile)) {
                    String[] s = line.split(",");
                    if (s.length == 3) result.put(
                            ChunkPos.toLong(Integer.parseInt(s[0]), Integer.parseInt(s[1])), s[2].equals("new"));
                }
            }
            if (Files.exists(stashFile)) {
                for (String line : Files.readAllLines(stashFile)) {
                    String[] s = line.split(",");
                    if (s.length >= 5 && Integer.parseInt(s[1]) < Pitch40.cfg("max_y")) stashes.add(
                            ChunkPos.toLong(Integer.parseInt(s[0]) >> 4, Integer.parseInt(s[2]) >> 4));
                }
            }
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }
    }

    private static void record(long key, boolean isNew) {
        result.put(key, isNew);
        ChunkPos p = new ChunkPos(key);
        append(chunkFile, p.x + "," + p.z + "," + (isNew ? "new" : "old"));
    }

    private static void append(Path file, String line) {
        try {
            Files.writeString(file, line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
