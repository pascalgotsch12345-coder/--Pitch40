package me.anarchy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Hud {
    static void render(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        var font = mc.textRenderer;

        ctx.drawTextWithShadow(font, "ANARCHY CLIENT", 4, 4, 0xFFCC66FF);

        // active modules on the right, longest name first
        List<String> names = new ArrayList<>();
        for (var m : AnarchyClient.Module.values()) if (m.on) names.add(m.label.toUpperCase());
        if (Swing.percent != 100) names.add("SWING SPEED " + Swing.percent + "%");
        names.sort(Comparator.comparingInt((String s) -> font.getWidth(s)).reversed());

        int right = ctx.getScaledWindowWidth() - 2;
        int y = 2;
        for (String s : names) {
            int x = right - font.getWidth(s) - 6;
            ctx.fill(x - 3, y, right, y + 11, 0x90100018);
            ctx.fill(right - 2, y, right, y + 11, 0xFFAA00FF);
            ctx.drawTextWithShadow(font, s, x, y + 2, 0xFFBB77FF);
            y += 11;
        }

        // players below Y 0, on the left
        if (!AnarchyClient.Module.PLAYERFINDER.on) return;
        int py = 18;
        for (var p : mc.world.getPlayers()) {
            if (p == mc.player || p.getY() >= 0) continue;
            ctx.drawTextWithShadow(font, String.format("%s  %d %d %d  (%dm)",
                    p.getName().getString(), p.getBlockX(), p.getBlockY(), p.getBlockZ(),
                    (int) mc.player.distanceTo(p)), 4, py, 0xFFFF5555);
            py += 11;
        }
    }
}
