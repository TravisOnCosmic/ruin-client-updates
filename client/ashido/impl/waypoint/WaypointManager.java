package client.ashido.impl.waypoint;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.minecraft.client.Minecraft;

public class WaypointManager {

    private static final List<WayPoint> WAYPOINTS = new ArrayList<>();
    private static boolean loaded;

    private static File file() {
        return new File(new File(Minecraft.getMinecraft().mcDataDir, "Ruin"), "Waypoints.properties");
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        File file = file();
        if (!file.isFile()) return;
        Properties saved = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            saved.load(in);
            for (String name : saved.stringPropertyNames()) {
                String[] coords = saved.getProperty(name, "").split(",");
                if (coords.length != 3) continue;
                try {
                    WAYPOINTS.add(new WayPoint(name, Integer.parseInt(coords[0]),
                            Integer.parseInt(coords[1]), Integer.parseInt(coords[2])));
                } catch (NumberFormatException ignored) { }
            }
        } catch (IOException error) {
            System.err.println("[Ruin] Could not load waypoints: " + error.getMessage());
        }
    }

    private static void save() {
        File file = file();
        if (!file.getParentFile().isDirectory() && !file.getParentFile().mkdirs()) return;
        Properties saved = new Properties();
        for (WayPoint point : WAYPOINTS)
            saved.setProperty(point.getName(), point.getX() + "," + point.getY() + "," + point.getZ());
        try (FileOutputStream out = new FileOutputStream(file)) {
            saved.store(out, "Ruin waypoints");
        } catch (IOException error) {
            System.err.println("[Ruin] Could not save waypoints: " + error.getMessage());
        }
    }

    public static void add(String name, int x, int y, int z) {
        load();
        WAYPOINTS.removeIf(wp -> wp.getName().equalsIgnoreCase(name));
        WAYPOINTS.add(new WayPoint(name, x, y, z));
        save();
    }

    public static void remove(String name) {
        load();
        WAYPOINTS.removeIf(
                wp -> wp.getName().equalsIgnoreCase(name)
        );
        save();
    }

    public static List<WayPoint> getWaypoints() {
        load();
        return WAYPOINTS;
    }

    public static void clear() {
        load();
        WAYPOINTS.clear();
        save();
    }
}
