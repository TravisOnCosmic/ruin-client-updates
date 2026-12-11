package client.ashido.base.verify.packet.impl;

import com.google.gson.annotations.SerializedName;

import client.ashido.base.verify.packet.PacketIn;

public class SessionKeyPacket implements PacketIn {

    @SerializedName("sessionKey")
    private String sessionKey;

    public String getSessionKey() {
        return sessionKey;
    }

    @Override
    public short getID() {
        return 33;
    }
}
