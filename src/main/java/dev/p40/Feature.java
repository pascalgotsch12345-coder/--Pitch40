package dev.p40;

import net.minecraft.text.Text;

public enum Feature {
    PITCH40("Pitch40", false), SPIRAL("Spiral search", false), MAP("Chunk map", true),
    BASE_FINDER("Base finder", true), PLAYER_ESP("Player ESP", false),
    FULLBRIGHT("Fullbright", false), AUTO_LOGOUT("Auto-logout", true);

    private final String name;
    public boolean on;

    Feature(String name, boolean on) {
        this.name = name;
        this.on = on;
    }

    public void toggle() { on = !on; }

    public Text label() { return Text.literal(name + ": " + (on ? "ON" : "OFF")); }
}
