package client.ashido.impl.waypoint;

import java.util.ArrayList;
import java.util.List;

public class WaypointManager {

    private static final List<WayPoint> WAYPOINTS = new ArrayList<>();

    public static void add(String name, int x, int y, int z) {
        remove(name);
        WAYPOINTS.add(new WayPoint(name, x, y, z));
        System.out.println("Added waypoint: " + name);
        System.out.println("Waypoint count: " + WaypointManager.getWaypoints().size());
    }

    public static void remove(String name) {
        WAYPOINTS.removeIf(
                wp -> wp.getName().equalsIgnoreCase(name)
        );
    }

    public static List<WayPoint> getWaypoints() {
        return WAYPOINTS;
    }

    public static void clear() {
        WAYPOINTS.clear();
    }
}