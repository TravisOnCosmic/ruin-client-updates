package client.ashido.base.verify.packet;

import client.ashido.base.verify.packet.impl.CooldownFeaturesPacket;
import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;

import client.ashido.base.verify.packet.impl.ClientStatusPacket;
import client.ashido.base.verify.packet.impl.HandshakePacket;
import client.ashido.base.verify.packet.impl.PeriodicHeartbeatPacket;
import client.ashido.base.verify.packet.impl.PingAlliesPacket;
import client.ashido.base.verify.packet.impl.ServerPingAlliesPacket;
import client.ashido.base.verify.packet.impl.PermissionRequestPacket;
import client.ashido.base.verify.packet.impl.SessionKeyPacket;
import client.ashido.base.verify.packet.impl.WorldNameRequestPacket;
import client.ashido.base.verify.packet.impl.AllowedEmotesPacket;
import client.ashido.base.verify.packet.impl.ShowEmotePacket;

/**
 * Packet ID table lifted straight from CCVerify's PacketCommons.bootstrap().
 * The server's "out" packets are what WE receive; the server's "in" packets
 * are what WE send. Register your POJOs for each ID as you implement them —
 * anything not registered falls back to raw JSON handling in CosmicChannel.
 */
public final class PacketRegistry {

    public static final String CHANNEL_NAME = "cosmic";

    /** Packets the client RECEIVES (server -> client). */
    public static final BiMap<Short, Class<? extends PacketIn>> IN = HashBiMap.create();

    /** Packets the client SENDS (client -> server). */
    public static final BiMap<Short, Class<? extends PacketOut>> OUT = HashBiMap.create();

    private PacketRegistry() {
    }

    public static void register(short id, Class<? extends PacketIn> clazz) {
        IN.put(id, clazz);
    }

    public static void registerOut(short id, Class<? extends PacketOut> clazz) {
        OUT.put(id, clazz);
    }

    public static Class<? extends PacketIn> inClass(short id) {
        return IN.get(id);
    }

    public static short idOf(PacketOut packet) {
        Short id = OUT.inverse().get(packet.getClass());
        if (id == null) {
            throw new IllegalArgumentException("Unregistered outgoing packet: " + packet.getClass());
        }
        return id;
    }

    /*
     * Reference table (from the server's PacketCommons) — implement POJOs
     * and call register()/registerOut() for the ones you need.
     *
     * Server OUT (== our IN):
     *   33 PacketOutSessionKey      30 PacketOutFeatureSet
     *   44 PacketOutSetWorldName    43 PacketOutTeamVoiceStatus
     *   46 PacketOutTimeResponse    36 PacketOutPingAllies
     *   25 PacketOutAllowedEmotes   47 PacketOutVoice
     *   35 PacketOutSetPermission   34 PacketOutNotification
     *   45 PacketOutStartEmote      49 PacketOutHitSplat
     *   38 PacketOutPlayerHeaders   31 PacketOutFocusedPlayer
     *   69 PacketOutPurchaseFeed    70 PacketOutTooltip
     *   71 PacketOutClearTooltip    32 SItemCooldownsListPacket
     *   20 PacketOutChunkDataList   72 PacketOutHealthBar
     *   61 SSetEntityProperties
     *
     * Server IN (== our OUT):
     *   11 PacketInRequestPermission   7 PacketInHandshake
     *   51 PacketInWorldNameRequest   17 PacketInTimeRequest
     *    9 PacketInSetClientStatus    12 PacketInPingAllies
     *   15 PacketInSetChannel         16 PacketInStartEmote
     *   18 PacketInVoice               1 PacketInChunkDataRequest
     *    2 PacketInChunkClaim
     */
    static {
        register((short) 25, AllowedEmotesPacket.class);
        register((short) 33, SessionKeyPacket.class);
        register((short) 36, ServerPingAlliesPacket.class);
        register((short) 45, ShowEmotePacket.class);
        registerOut((short) 12, PingAlliesPacket.class);
        registerOut((short) 7, HandshakePacket.class);
        registerOut((short) 9, ClientStatusPacket.class);
        registerOut((short) 10, CooldownFeaturesPacket.class);
        registerOut((short) 11, PermissionRequestPacket.class);
        registerOut((short) 17, PeriodicHeartbeatPacket.class);
        registerOut((short) 51, WorldNameRequestPacket.class);
    }
}
