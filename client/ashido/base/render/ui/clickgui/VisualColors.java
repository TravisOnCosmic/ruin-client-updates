package client.ashido.base.render.ui.clickgui;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

import client.ashido.base.Client;
import client.ashido.base.render.ui.clickgui.util.Theme;
import net.minecraft.client.Minecraft;

/** Persistent shared and per-module colors for the visual modules. */
public final class VisualColors {
    private static final Properties preferences = new Properties();
    private static final File file = new File(new File(Minecraft.getMinecraft().mcDataDir,
            Client.NAME), "VisualColors.properties");
    private static boolean loaded;
    private static int mainColor = 0xFF1FB4D9;

    private VisualColors() { }

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        if (file.isFile()) {
            try (FileInputStream in = new FileInputStream(file)) {
                preferences.load(in);
                mainColor = parse(preferences.getProperty("main"), mainColor);
            } catch (IOException ignored) { }
        }
        Theme.setAccent(mainColor);
    }

    private static int parse(String value, int fallback) {
        try { return 0xFF000000 | (Integer.parseInt(value, 16) & 0xFFFFFF); }
        catch (RuntimeException ignored) { return fallback; }
    }

    private static void save() {
        File parent = file.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) return;
        try (FileOutputStream out = new FileOutputStream(file)) {
            preferences.store(out, "Ruin visual colors");
        } catch (IOException e) { e.printStackTrace(); }
    }

    public static int main() { load(); return mainColor; }

    public static synchronized void setMain(int color) {
        previewMain(color);
        save();
    }

    public static synchronized void previewMain(int color) {
        load();
        mainColor = 0xFF000000 | (color & 0xFFFFFF);
        preferences.setProperty("main", Integer.toHexString(mainColor & 0xFFFFFF));
        Theme.setAccent(mainColor);
    }

    public static boolean usesMain(String module) {
        load();
        return Boolean.parseBoolean(preferences.getProperty("module." + module + ".main",
                "Gold Search".equals(module) ? "false" : "true"));
    }

    public static synchronized void setUsesMain(String module, boolean use) {
        load();
        preferences.setProperty("module." + module + ".main", Boolean.toString(use));
        save();
    }

    public static int custom(String module) {
        load();
        return parse(preferences.getProperty("module." + module + ".color"),
                "Gold Search".equals(module) ? 0xFFFFD34E : mainColor);
    }

    public static synchronized void setCustom(String module, int color) {
        previewCustom(module, color);
        save();
    }

    public static synchronized void previewCustom(String module, int color) {
        load();
        preferences.setProperty("module." + module + ".color",
                Integer.toHexString(color & 0xFFFFFF));
    }

    public static synchronized void flush() { load(); save(); }

    public static synchronized void reload() {
        preferences.clear();
        mainColor = 0xFF1FB4D9;
        loaded = false;
        load();
    }

    public static int color(String module) {
        return usesMain(module) ? main() : custom(module);
    }
}
