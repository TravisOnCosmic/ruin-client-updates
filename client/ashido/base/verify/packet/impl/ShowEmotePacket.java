package client.ashido.base.verify.packet.impl;

import client.ashido.base.verify.packet.PacketIn;

/** Server -> client ID 45 (original k0 / SShowEmotePacket). */
public final class ShowEmotePacket implements PacketIn {
    private int entityID;
    private String emote;

    public ShowEmotePacket() { }
    public ShowEmotePacket(int entityID, String emote) {
        this.entityID = entityID;
        this.emote = emote;
    }

    public int getEntityID() { return entityID; }
    public String getEmote() { return emote; }
    @Override public short getID() { return 45; }
}
