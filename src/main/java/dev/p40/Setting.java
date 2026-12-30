package dev.p40;

import net.minecraft.text.Text;

public enum Setting {
    LOW(Feature.PITCH40, "low", "Low Y", 330, 10, 0, 2000),
    HIGH(Feature.PITCH40, "high", "High Y", 370, 10, 0, 2000),
    ANGLE(Feature.PITCH40, "angle", "Pitch angle", 40, 1, 20, 60),
    PITCH_SPEED(Feature.PITCH40, "pitch_speed", "Pitch speed", 4, 1, 1, 20),
    SPACING(Feature.SPIRAL, "spacing", "Leg spacing", 256, 32, 64, 4096),
    TURN(Feature.SPIRAL, "turn", "Turn speed", 3, 1, 1, 20),
    RADIUS(Feature.MAP, "radius", "Map radius (chunks)", 32, 8, 8, 64),
    ZOOM(Feature.MAP, "zoom", "Map zoom", 2, 1, 1, 5),
    WINDOW(Feature.MAP, "window_ms", "New chunk window ms", 6000, 500, 1000, 30000),
    MAX_Y(Feature.BASE_FINDER, "max_y", "Search below Y", -30, 5, -60, 320),
    SCORE(Feature.BASE_FINDER, "stash_score", "Alert score", 6, 1, 1, 100),
    ESP_RANGE(Feature.PLAYER_ESP, "esp_range", "Range (blocks)", 256, 16, 16, 1024),
    LAST_SEEN(Feature.PLAYER_ESP, "last_seen", "Last-seen alerts (1=on)", 1, 1, 0, 1),
    HEALTH(Feature.AUTO_LOGOUT, "logout_health", "Health (half hearts)", 8, 1, 1, 19),
    ELYTRA(Feature.AUTO_LOGOUT, "elytra_min", "Elytra durability", 60, 10, 10, 400);

    final Feature feature;
    final String key, name;
    final int def, step, min, max;

    Setting(Feature feature, String key, String name, int def, int step, int min, int max) {
        this.feature = feature;
        this.key = key;
        this.name = name;
        this.def = def;
        this.step = step;
        this.min = min;
        this.max = max;
    }

    void change(int direction) {
        Pitch40.CFG.put(key, Math.clamp(Pitch40.cfg(key) + direction * step, min, max));
    }

    Text text() { return Text.literal(name + ": " + Pitch40.cfg(key)); }
}
