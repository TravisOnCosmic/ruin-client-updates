package client.ashido.base.verify.packet.impl;

import client.ashido.base.verify.packet.PacketOut;

/** CosmicClient's client-to-server CPingAlliesPacket, registered as packet ID 12. */
public final class PingAlliesPacket implements PacketOut {
    private final double x;
    private final double y;
    private final double z;
    private final int dimension;
    private final boolean allies;

    public PingAlliesPacket(double x, double y, double z, int dimension, boolean allies) {
        if (!valid(x, y, z)) {
            throw new IllegalArgumentException("Invalid ping coordinates");
        }
        this.x = x;
        this.y = y;
        this.z = z;
        this.dimension = dimension;
        this.allies = allies;
    }

    public static boolean valid(double x, double y, double z) {
        return !Double.isNaN(x);
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public int getDimension() { return dimension; }
    public boolean isAllies() { return allies; }

    @Override public short getID() { return 12; }
}
