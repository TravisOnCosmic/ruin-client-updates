package client.ashido.base.render.ui.clickgui;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

import client.ashido.base.Client;
import net.minecraft.client.Minecraft;

/**
 * Shared screen-relative positions used by every HUD renderer and the layout editor.
 * Normalized coordinates survive GUI scale and screen resolution changes.
 */
public final class HudLayout {
    public static final String BRAND = "brand";
    public static final String COORDS = "coords";
    public static final String DIRECTION = "direction";
    public static final String ARMOR = "armor";
    public static final String POTIONS = "potions";
    public static final String ARRAY = "arraylist";
    public static final String SOULS = "souls";
    public static final String TARGET = "target";
    public static final String NOTIFICATIONS = "notifications";
    public static final String WARNINGS = "warnings";
    public static final String KEYSTROKES = "keystrokes";
    public static final String INVENTORY = "inventory";
    public static final String COMBO = "combo";
    public static final String ISLAND = "island";
    public static final String BPS = "bps";
    public static final String COOLDOWNS = "cooldowns";
    public static final String SCOREBOARD = "scoreboard";

    public static final String[] IDS = { BRAND, COORDS, DIRECTION, ARMOR,
            POTIONS, ARRAY, SOULS, TARGET, NOTIFICATIONS, WARNINGS,
            KEYSTROKES, INVENTORY, COMBO, ISLAND };
    public static final String[] NAMES = { "Brand + Time", "Coordinates", "Direction",
            "Armor + Held Item", "Potion Effects", "Animated ArrayList", "Souls",
            "Target HUD", "Notifications", "Speed / Fly Warnings",
            "Keystrokes + CPS", "Inventory Preview", "Combo Counter", "Dynamic Island" };

    public static final class Box {
        public final float x, y, width, height;
        public Box(final float x, final float y, final float width, final float height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
        public boolean contains(final float mx, final float my) {
            return mx >= x && mx <= x + width && my >= y && my <= y + height;
        }
    }

    private static final Properties VALUES = new Properties();
    private static boolean loaded;
    private static File file;
    private HudLayout() { }

    private static synchronized void load() {
        if (loaded) return;
        loaded = true;
        final File directory = new File(Minecraft.getMinecraft().mcDataDir, Client.NAME);
        directory.mkdirs();
        file = new File(directory, "HudLayout.properties");
        if (!file.isFile()) return;
        try (FileInputStream input = new FileInputStream(file)) {
            VALUES.load(input);
        } catch (IOException ignored) { }
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Default coordinates apply until this element has been moved in the editor. */
    public static synchronized Box box(final String id, final float defaultX, final float defaultY,
            final float w, final float h, final int screenW, final int screenH) {
        load();
        float x = defaultX;
        float y = defaultY;
        final String savedX = VALUES.getProperty(id + ".x");
        final String savedY = VALUES.getProperty(id + ".y");
        if (savedX != null && savedY != null) {
            try {
                x = Float.parseFloat(savedX) * Math.max(1, screenW);
                y = Float.parseFloat(savedY) * Math.max(1, screenH);
            } catch (NumberFormatException ignored) { x = defaultX; y = defaultY; }
        }
        return new Box(clamp(x, 0f, Math.max(0f, screenW - w)),
                clamp(y, 0f, Math.max(0f, screenH - h)), w, h);
    }

    public static synchronized void move(final String id, final float x, final float y,
            final float w, final float h, final int screenW, final int screenH) {
        load();
        final float px = clamp(x, 0f, Math.max(0f, screenW - w));
        final float py = clamp(y, 0f, Math.max(0f, screenH - h));
        VALUES.setProperty(id + ".x", Float.toString(px / Math.max(1, screenW)));
        VALUES.setProperty(id + ".y", Float.toString(py / Math.max(1, screenH)));
    }

    public static synchronized float scale(final String id) {
        load();
        try { return clamp(Float.parseFloat(VALUES.getProperty(id + ".scale", "1")), .5f, 2f); }
        catch (NumberFormatException ignored) { return 1f; }
    }

    public static synchronized void scale(final String id, final float value) {
        load();
        VALUES.setProperty(id + ".scale", Float.toString(clamp(value, .5f, 2f)));
    }

    public static synchronized String text(final String id, final String fallback) {
        load();
        String value = VALUES.getProperty(id + ".text", "").trim();
        return value.isEmpty() ? fallback : value;
    }

    public static synchronized void setText(final String id, final String value) {
        load();
        if (value == null || value.trim().isEmpty()) VALUES.remove(id + ".text");
        else VALUES.setProperty(id + ".text", value.trim());
    }

    public static synchronized void save() {
        load();
        try (FileOutputStream output = new FileOutputStream(file)) {
            VALUES.store(output, "Ruin draggable HUD element positions");
        } catch (IOException e) { e.printStackTrace(); }
    }

    public static synchronized void reload() {
        VALUES.clear();
        loaded = false;
        load();
    }

    public static synchronized void reset() {
        load();
        VALUES.clear();
        save();
    }
}
