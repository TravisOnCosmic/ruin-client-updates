package client.ashido.base.verify.packet.impl;

import com.google.gson.annotations.SerializedName;

import client.ashido.base.verify.packet.PacketContainer;
import client.ashido.base.verify.packet.PacketOut;

/** Packet 7: the complete auth response is carried in {@code handshake} as a JSON string. */
public class HandshakePacket implements PacketOut {

    @SerializedName("handshake")
    private String handshake;
    @SerializedName("version")
    private String version;

    private HandshakePacket(String handshake, String version) {
        this.handshake = handshake;
        this.version = version;
    }

    /** Wrap the exact ten-field response returned by the Cosmic auth service. */
    public static HandshakePacket raw(String authenticationResponseJson, String version) {
        if (authenticationResponseJson == null || version == null) {
            throw new IllegalArgumentException("handshake and version are required");
        }
        return new HandshakePacket(authenticationResponseJson, version);
    }

    public HandshakePacket(String name, String uuid, String mojangTokenHash, String version,
                            long clientTime, long clientRandom, Long serverTime, Long serverRandom,
                            Long lifespan, String hmac) {
        Handshake inner = new Handshake(name, uuid, mojangTokenHash, version,
                clientTime, clientRandom, serverTime, serverRandom, lifespan, hmac);
        this.handshake = PacketContainer.GSON.toJson(inner);
        this.version = version;
    }

    @Override
    public short getID() {
        return 7;
    }

    public static class Handshake {
        @SerializedName("name") public String name;
        @SerializedName("uuid") public String uuid;
        @SerializedName("mojang_token_hash") public String mojang_token_hash;
        @SerializedName("version") public String version;
        @SerializedName("client_time") public Long client_time;
        @SerializedName("client_random") public Long client_random;
        @SerializedName("server_time") public Long server_time;
        @SerializedName("server_random") public Long server_random;
        @SerializedName("lifespan") public Long lifespan;
        @SerializedName("hmac") public String hmac;

        public Handshake(String name, String uuid, String mojang_token_hash, String version,
                          Long client_time, Long client_random, Long server_time, Long server_random,
                          Long lifespan, String hmac) {
            this.name = name;
            this.uuid = uuid;
            this.mojang_token_hash = mojang_token_hash;
            this.version = version;
            this.client_time = client_time;
            this.client_random = client_random;
            this.server_time = server_time;
            this.server_random = server_random;
            this.lifespan = lifespan;
            this.hmac = hmac;
        }
    }
}
