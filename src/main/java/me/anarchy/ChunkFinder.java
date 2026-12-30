package me.anarchy;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.entity.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.block.entity.BeaconBlockEntityRenderer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import java.util.ArrayList;
import java.util.List;

public class ChunkFinder {
    static final int THRESHOLD = 50; // chests + hoppers in one chunk
    private static final List<ChunkPos> found = new ArrayList<>();
    private static int timer;

    static void tick(MinecraftClient mc) {
        if (timer++ % 40 != 0) return;
        found.clear();
        ChunkPos me = mc.player.getChunkPos();
        int r = mc.options.getViewDistance().getValue();
        for (int x = me.x - r; x <= me.x + r; x++) {
            for (int z = me.z - r; z <= me.z + r; z++) {
                var chunk = mc.world.getChunkManager().getWorldChunk(x, z);
                if (chunk == null) continue;
                int score = 0;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ChestBlockEntity || be instanceof HopperBlockEntity) score++;
                }
                if (score >= THRESHOLD) found.add(chunk.getPos());
            }
        }
    }

    static void clear() { found.clear(); timer = 0; }

    static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            boolean players = AnarchyClient.Module.PLAYERFINDER.on;
            if (found.isEmpty() && !players) return;
            Vec3d cam = ctx.camera().getPos();
            int bottom = ctx.world().getBottomY();
            float delta = ctx.tickCounter().getTickDelta(false);
            for (ChunkPos p : found) {
                beam(ctx, p.getStartX() + 7.5, p.getStartZ() + 7.5, cam, bottom, delta, 0xFFFF0000);
            }
            if (!players) return;
            var self = MinecraftClient.getInstance().player;
            for (var pl : ctx.world().getPlayers()) {
                if (pl == self || pl.getY() >= 0) continue;
                var pos = pl.getLerpedPos(delta);
                beam(ctx, pos.x - 0.5, pos.z - 0.5, cam, bottom, delta, 0xFFFF0000);
            }
        });
    }

    private static void beam(WorldRenderContext ctx, double x, double z, Vec3d cam,
                             int bottom, float delta, int color) {
        var matrices = ctx.matrixStack();
        matrices.push();
        matrices.translate(x - cam.x, -cam.y, z - cam.z);
        BeaconBlockEntityRenderer.renderBeam(matrices, ctx.consumers(),
                BeaconBlockEntityRenderer.BEAM_TEXTURE, delta, 1f, ctx.world().getTime(),
                bottom, 512, color, 0.4f, 0.5f);
        matrices.pop();
    }
}
