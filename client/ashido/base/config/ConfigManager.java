package client.ashido.base.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import client.ashido.base.module.ModuleManager;
import client.ashido.base.render.ui.clickgui.HudLayout;
import client.ashido.base.render.ui.clickgui.VisualColors;
import client.ashido.base.utilities.RuinFonts;
import net.minecraft.client.Minecraft;

/** A portable, single-file snapshot of client appearance and module settings. */
public final class ConfigManager {
    private static final String EXTENSION = ".ruinconfig";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String[] PROPERTIES = {
            "HudLayout.properties", "VisualColors.properties",
            "ClickGui-Theme.properties", "Fonts.properties"
    };

    private ConfigManager() { }

    public static File directory() {
        File folder = new File(new File(Minecraft.getMinecraft().mcDataDir, "Ruin"), "Configs");
        if (!folder.isDirectory()) folder.mkdirs();
        return folder;
    }

    public static List<String> names() {
        File[] files = directory().listFiles((folder, name) -> name.endsWith(EXTENSION));
        List<String> result = new ArrayList<String>();
        if (files != null) for (File file : files)
            result.add(file.getName().substring(0, file.getName().length() - EXTENSION.length()));
        Collections.sort(result, String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    public static File file(String name) {
        if (name == null || !name.matches("[A-Za-z0-9 _-]{1,32}"))
            throw new IllegalArgumentException("Use 1-32 letters, numbers, spaces, _ or -.");
        return new File(directory(), name + EXTENSION);
    }

    public static File save(String name) throws IOException {
        File destination = file(name);
        ModuleManager.save();
        HudLayout.save();
        VisualColors.flush();
        RuinFonts.save();

        JsonObject config = new JsonObject();
        config.addProperty("format", "ruin-config");
        config.addProperty("version", 1);
        try (Reader reader = new FileReader(ModuleManager.settings)) {
            JsonElement modules = new JsonParser().parse(reader);
            config.add("modules", modules);
        }
        JsonObject properties = new JsonObject();
        for (String filename : PROPERTIES)
            properties.add(filename, readProperties(new File(Minecraft.getMinecraft().mcDataDir,
                    "Ruin/" + filename)));
        config.add("properties", properties);
        File temp = new File(directory(), name + EXTENSION + ".tmp");
        try (FileWriter writer = new FileWriter(temp)) { GSON.toJson(config, writer); }
        Files.move(temp.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return destination;
    }

    public static void load(String name) throws IOException { apply(file(name)); }

    public static File importFile(File source) throws IOException {
        readConfig(source);
        String filename = source.getName();
        if (!filename.toLowerCase().endsWith(EXTENSION))
            throw new IOException("Select a .ruinconfig file.");
        String name = filename.substring(0, filename.length() - EXTENSION.length());
        File destination = file(name);
        if (!source.getCanonicalFile().equals(destination.getCanonicalFile()))
            Files.copy(source.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
        // A valid imported file is available to load from the Configs tab.
        return destination;
    }

    public static void delete(String name) throws IOException {
        Files.deleteIfExists(file(name).toPath());
    }

    private static void apply(File source) throws IOException {
        JsonObject config = readConfig(source);
        JsonObject modules = config.getAsJsonObject("modules");
        JsonObject props = config.getAsJsonObject("properties");
        File temp = new File(ModuleManager.settings.getParentFile(), "Modules.json.config-tmp");
        try (FileWriter writer = new FileWriter(temp)) { GSON.toJson(modules, writer); }
        Files.move(temp.toPath(), ModuleManager.settings.toPath(), StandardCopyOption.REPLACE_EXISTING);
        for (String filename : PROPERTIES) {
            JsonObject data = props.getAsJsonObject(filename);
            if (data != null) writeProperties(new File(Minecraft.getMinecraft().mcDataDir,
                    "Ruin/" + filename), data);
        }
        ModuleManager.load();
        HudLayout.reload();
        VisualColors.reload();
        RuinFonts.load();
    }

    private static JsonObject readConfig(File source) throws IOException {
        if (!source.isFile() || source.length() > 1024 * 1024)
            throw new IOException("Config file is missing or too large.");
        try (Reader reader = new FileReader(source)) {
            JsonElement parsed = new JsonParser().parse(reader);
            if (!parsed.isJsonObject()) throw new IOException("Invalid config file.");
            JsonObject config = parsed.getAsJsonObject();
            if (!"ruin-config".equals(config.get("format").getAsString())
                    || config.get("version").getAsInt() != 1
                    || !config.get("modules").isJsonObject()
                    || !config.getAsJsonObject("modules").get("Modules").isJsonObject()
                    || !config.get("properties").isJsonObject())
                throw new IOException("Unsupported config format.");
            JsonObject props = config.getAsJsonObject("properties");
            for (String filename : PROPERTIES) {
                JsonElement data = props.get(filename);
                if (data != null && !data.isJsonObject()) throw new IOException("Invalid " + filename);
                if (data != null) for (java.util.Map.Entry<String, JsonElement> entry : data.getAsJsonObject().entrySet()) {
                    if (!entry.getValue().isJsonPrimitive()
                            || entry.getKey().length() > 128 || entry.getValue().getAsString().length() > 512)
                        throw new IOException("Invalid " + filename + " property.");
                }
            }
            return config;
        } catch (RuntimeException error) {
            throw new IOException("Invalid config file: " + error.getMessage(), error);
        }
    }

    private static JsonObject readProperties(File source) throws IOException {
        Properties props = new Properties();
        if (source.isFile()) try (FileInputStream input = new FileInputStream(source)) { props.load(input); }
        JsonObject result = new JsonObject();
        for (String key : props.stringPropertyNames()) result.addProperty(key, props.getProperty(key));
        return result;
    }

    private static void writeProperties(File destination, JsonObject data) throws IOException {
        Properties props = new Properties();
        for (java.util.Map.Entry<String, JsonElement> entry : data.entrySet()) {
            if (!entry.getValue().isJsonPrimitive()
                    || entry.getKey().length() > 128 || entry.getValue().getAsString().length() > 512)
                throw new IOException("Invalid config property.");
            props.setProperty(entry.getKey(), entry.getValue().getAsString());
        }
        File parent = destination.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException("Cannot create config folder.");
        File temporary = new File(parent, destination.getName() + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temporary)) { props.store(output, "Ruin config"); }
        Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
}
