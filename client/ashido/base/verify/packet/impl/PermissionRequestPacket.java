package client.ashido.base.verify.packet.impl;

import client.ashido.base.verify.packet.PacketOut;

/** Packet 11: request the server-side permission for one Cosmic feature. */
public final class PermissionRequestPacket implements PacketOut {
    private final String permission;

    public PermissionRequestPacket(String permission) {
        if (permission == null || permission.length() == 0) {
            throw new IllegalArgumentException("Cosmic permission cannot be empty");
        }
        this.permission = permission;
    }

    @Override
    public short getID() {
        return 11;
    }
}
