package client.ashido.base.render;

import java.io.File;
import java.io.IOException;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import org.apache.logging.log4j.LogManager;

public enum GlintSettings {
    HELD_ITEMS("Held Item Glint", "heldItems"),
    PLAYER_ARMOR("Player Armor Glint", "playerArmor"),
    POTIONS("Potion Glint", "potions"),
    INVENTORY("Inventory Glint", "inventory");

    private static File file;
    private final String label;
    private final String key;
    private boolean enabled = true;

    GlintSettings(String label, String key) {
        this.label = label;
        this.key = key;
    }

    public String getLabel() {
        return label;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        enabled = !enabled;
        save();
    }

    public static boolean renderArmorGlint(EntityLivingBase wearer) {
        return PLAYER_ARMOR.isEnabled() || !(wearer instanceof EntityPlayer);
    }

    public static void load(File directory) {
        file = new File(directory, "Glint.properties");
        Properties properties = new Properties();
        if (file.isFile()) {
            try (FileInputStream input = new FileInputStream(file)) {
                properties.load(input);
            } catch (IOException | IllegalArgumentException exception) {
                LogManager.getLogger().warn("Could not load Ruin glint settings", exception);
                properties.clear();
            }
        }
        for (GlintSettings setting : values()) {
            setting.enabled = !"false".equalsIgnoreCase(properties.getProperty(setting.key));
        }
    }

    private static void save() {
        if (file == null) return;
        Properties properties = new Properties();
        for (GlintSettings setting : values()) {
            properties.setProperty(setting.key, Boolean.toString(setting.enabled));
        }
        try (FileOutputStream output = new FileOutputStream(file)) {
            properties.store(output, "Ruin glint settings");
        } catch (IOException exception) {
            LogManager.getLogger().warn("Could not save Ruin glint settings", exception);
        }
    }
}
