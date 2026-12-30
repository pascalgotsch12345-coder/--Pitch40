package me.anarchy;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class PlayerEsp {
    static void register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx -> {
            if (!AnarchyClient.Module.PLAYERFINDER.on) return;
            var self = MinecraftClient.getInstance().player;
            var targets = ctx.world().getPlayers().stream()
                    .filter(p -> p != self && p.getY() < 0).toList();
            if (targets.isEmpty()) return;

            Vec3d cam = ctx.camera().getPos();
            float delta = ctx.tickCounter().getTickDelta(false);
            Matrix4f m = ctx.matrixStack().peek().getPositionMatrix();
            // tracer starts just in front of the crosshair
            Vec3d start = Vec3d.fromPolar(ctx.camera().getPitch(), ctx.camera().getYaw());

            RenderSystem.disableDepthTest(); // draw through walls
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            var buf = Tessellator.getInstance().begin(
                    VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
            for (var p : targets) {
                Vec3d c = p.getLerpedPos(delta).subtract(cam);
                line(buf, m, start, c.add(0, 0.9, 0));
                Vec3d[] v = new Vec3d[8];
                for (int i = 0; i < 8; i++) {
                    v[i] = c.add((i & 1) == 0 ? -0.35 : 0.35,
                                 (i & 2) == 0 ? 0 : 1.85,
                                 (i & 4) == 0 ? -0.35 : 0.35);
                }
                for (int i = 0; i < 8; i++) {
                    for (int bit : new int[]{1, 2, 4}) {
                        if ((i & bit) == 0) line(buf, m, v[i], v[i | bit]);
                    }
                }
            }
            BufferRenderer.drawWithGlobalProgram(buf.end());
            RenderSystem.enableDepthTest();
        });
    }

    private static void line(BufferBuilder buf, Matrix4f m, Vec3d a, Vec3d b) {
        buf.vertex(m, (float) a.x, (float) a.y, (float) a.z).color(0xFFFF2222);
        buf.vertex(m, (float) b.x, (float) b.y, (float) b.z).color(0xFFFF2222);
    }
}
