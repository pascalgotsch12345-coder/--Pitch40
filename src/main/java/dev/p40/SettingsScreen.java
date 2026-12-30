package dev.p40;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class SettingsScreen extends Screen {
    private final Feature feature;

    public SettingsScreen(Feature feature) {
        super(Text.literal("Settings"));
        this.feature = feature;
    }

    @Override
    protected void init() {
        int y = height / 2 - 60;
        for (Setting s : Setting.values()) {
            if (s.feature != feature) continue;
            ButtonWidget value = ButtonWidget.builder(s.text(), b -> {})
                    .dimensions(width / 2 - 90, y, 180, 20).build();
            value.active = false;
            addDrawableChild(value);
            addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
                s.change(-1);
                value.setMessage(s.text());
            }).dimensions(width / 2 - 114, y, 20, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
                s.change(1);
                value.setMessage(s.text());
            }).dimensions(width / 2 + 94, y, 20, 20).build());
            y += 24;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> client.setScreen(new Menu()))
                .dimensions(width / 2 - 50, y + 8, 100, 20).build());
    }

    @Override
    public void removed() { Pitch40.saveConfig(); }

    @Override
    public boolean shouldPause() { return false; }
}
