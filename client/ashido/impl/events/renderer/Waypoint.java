package client.ashido.impl.events.renderer;

import org.lwjgl.util.vector.Vector3f;

public class Waypoint {

    public final Vector3f pos;
    public final String name;

    public Waypoint(Vector3f pos, String name) {
        this.pos = pos;
        this.name = name;
    }

    public float getX() {
        return pos.x;
    }

    public float getY() {
        return pos.y;
    }

    public float getZ() {
        return pos.z;
    }
}