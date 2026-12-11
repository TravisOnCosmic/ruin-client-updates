package client.ashido.base.verify.packet.impl;

import client.ashido.base.verify.packet.PacketOut;

/** Packet 17. It intentionally serializes to the empty object {@code {}}. */
public final class PeriodicHeartbeatPacket implements PacketOut {
    @Override
    public short getID() {
        return 17;
    }
}
