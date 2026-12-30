package dev.p40;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class Menu extends Screen {
    public Menu() { super(Text.literal("Pitch40")); }

    @Override
    protected void init() {
        int y = height / 2 - 84;
        for (Feature f : Feature.values()) {
            addDrawableChild(ButtonWidget.builder(f.label(), button -> {
                f.toggle();
                button.setMessage(f.label());
            }).dimensions(width / 2 - 100, y, 172, 20).build());
            if (java.util.Arrays.stream(Setting.values()).anyMatch(s -> s.feature == f)) {
                addDrawableChild(ButtonWidget.builder(Text.literal("..."),
                        button -> client.setScreen(new SettingsScreen(f)))
                        .dimensions(width / 2 + 76, y, 24, 20).build());
            }
            y += 24;
        }
    }

    @Override
    public boolean shouldPause() { return false; }
}
