package client.ashido.base.verify.packet.impl;

import client.ashido.base.verify.emote.CosmicEmoteCatalog;
import client.ashido.base.verify.packet.PacketOut;

/** Client -> server ID 16 (original ji / CStartEmotePacket). */
public final class StartEmotePacket implements PacketOut {
    private final String emote;

    public StartEmotePacket(String name) {
        this.emote = CosmicEmoteCatalog.toProtocol(name);
        if (this.emote == null) throw new IllegalArgumentException("Unknown network emote: " + name);
    }

    public String getEmote() { return emote; }
    @Override public short getID() { return 16; }
}
