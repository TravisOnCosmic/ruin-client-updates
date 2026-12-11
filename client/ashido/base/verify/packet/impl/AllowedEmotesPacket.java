package client.ashido.base.verify.packet.impl;

import java.util.Set;
import client.ashido.base.verify.packet.PacketIn;

/** Server -> client ID 25 (original jP / allowedEmotes). */
public final class AllowedEmotesPacket implements PacketIn {
    private Set<String> allowedEmotes;

    public AllowedEmotesPacket() { }
    public AllowedEmotesPacket(Set<String> names) { this.allowedEmotes = names; }

    public Set<String> getAllowedEmotes() { return allowedEmotes; }
    @Override public short getID() { return 25; }
}
