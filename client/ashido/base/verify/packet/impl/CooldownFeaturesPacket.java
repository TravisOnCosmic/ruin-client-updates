package client.ashido.base.verify.packet.impl;

import client.ashido.base.verify.packet.PacketOut;
import com.google.gson.JsonObject;

public final class CooldownFeaturesPacket implements PacketOut {
    private final JsonObject mods = new JsonObject();

    public CooldownFeaturesPacket() {
        mods.addProperty("Cooldown HUD", true);
        mods.addProperty("Tooltips", true);
    }

    @Override
    public short getID() {
        return 10;
    }
}
