package client.ashido.base.verify.packet.impl;

import com.google.gson.annotations.SerializedName;

import client.ashido.base.verify.packet.PacketOut;

/** Packet 9, emitted after each incoming vanilla keepalive once the key is live. */
public final class ClientStatusPacket implements PacketOut {
    @SerializedName("fps")
    private final double fps;

    @SerializedName("status")
    private final int status;

    public ClientStatusPacket(double fps, int status) {
        this.fps = fps;
        this.status = status & 31;
    }

    @Override
    public short getID() {
        return 9;
    }
}
