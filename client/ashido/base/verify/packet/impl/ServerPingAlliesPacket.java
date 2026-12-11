package client.ashido.base.verify.packet.impl;

import client.ashido.base.verify.packet.PacketIn;

/** Server-to-client SPingAlliesPacket, registered as packet ID 36. */
public final class ServerPingAlliesPacket implements PacketIn {
    private String name;
    private double x;
    private double y;
    private double z;
    private int dimension;
    private boolean allies;

    /** Used by Gson when decoding the encrypted Cosmic protocol payload. */
    public ServerPingAlliesPacket() { }

    public ServerPingAlliesPacket(String name, double x, double y, double z, int dimension, boolean allies) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
        this.dimension = dimension;
        this.allies = allies;
    }

    public String getName() { return name; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public int getDimension() { return dimension; }
    public boolean isAllies() { return allies; }

    @Override public short getID() { return 36; }
}
