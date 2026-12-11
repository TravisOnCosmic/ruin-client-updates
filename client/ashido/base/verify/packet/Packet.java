package client.ashido.base.verify.packet;

public interface Packet {
    short getID();

    default String toJSON() {
        return PacketContainer.GSON.toJson(this);
    }
}
