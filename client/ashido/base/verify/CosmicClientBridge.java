package client.ashido.base.verify;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import client.ashido.base.verify.auth.CosmicAuthClient;
import client.ashido.base.verify.auth.CosmicAuthClient.AuthResponse;
import client.ashido.base.verify.packet.PacketIn;
import client.ashido.base.verify.packet.PacketRegistry;
import client.ashido.base.verify.packet.impl.ClientStatusPacket;
import client.ashido.base.verify.packet.impl.CooldownFeaturesPacket;
import com.google.gson.JsonParser;
import client.ashido.base.verify.packet.impl.HandshakePacket;
import client.ashido.base.verify.packet.impl.PeriodicHeartbeatPacket;
import client.ashido.base.verify.packet.impl.PermissionRequestPacket;
import client.ashido.base.verify.packet.impl.SessionKeyPacket;
import client.ashido.base.verify.emote.CosmicEmoteCatalog;
import client.ashido.base.verify.packet.impl.AllowedEmotesPacket;
import client.ashido.base.verify.packet.impl.ShowEmotePacket;
import client.ashido.base.verify.packet.impl.StartEmotePacket;
import client.ashido.impl.events.renderer.CosmicEmotePreview;
import client.ashido.base.verify.packet.impl.PingAlliesPacket;
import client.ashido.base.verify.packet.impl.ServerPingAlliesPacket;
import client.ashido.impl.waypoint.CosmicPingStore;
import client.ashido.base.verify.packet.impl.WorldNameRequestPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.util.Session;

/**
 * Connection-scoped integration between vanilla 1.8.9 custom payloads and the
 * current Cosmic authentication, session-key and heartbeat protocol.
 */
public final class CosmicClientBridge {
    private static final Logger LOGGER = LogManager.getLogger(CosmicClientBridge.class);
    private static final long PERIODIC_HEARTBEAT_NANOS = TimeUnit.SECONDS.toNanos(30L);

    private final Minecraft minecraft;
    private final NetworkManager networkManager;
    private final CosmicAuthClient authClient = new CosmicAuthClient();
    private final CosmicChannel channel;
    private final ScheduledExecutorService worker;
    private final Set<String> serverChannels = new HashSet<String>();
    private final CosmicJoinGate joinGate = new CosmicJoinGate();
    private final CosmicPingStore pingStore = new CosmicPingStore();
    private final Set<String> allowedEmotes = new HashSet<String>();
    private boolean receivedAllowedEmotes;

    private State state = State.WAIT_REGISTER;
    private int generation;
    private final CosmicCooldownState cooldowns = new CosmicCooldownState();
    private final CosmicHitsplatState hitsplats = new CosmicHitsplatState();

    public CosmicCooldownState getCooldowns() { return cooldowns; }
    public CosmicHitsplatState getHitsplats() { return hitsplats; }
    private int statusFlags;
    private boolean clientChannelAdvertised;
    private boolean identityPacketsSent;
    private long lastPeriodicHeartbeatNanos = System.nanoTime();

    public CosmicClientBridge(Minecraft minecraft, NetworkManager networkManager) {
        this.minecraft = minecraft;
        this.networkManager = networkManager;
        LOGGER.info("[Cosmic] Protocol bridge loaded for remote {}", networkManager.getRemoteAddress());
        this.worker = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "Cosmic authentication");
                thread.setDaemon(true);
                return thread;
            }
        });
        this.channel = new CosmicChannel(new CosmicChannel.NetworkBridge() {
            @Override
            public void sendCustomPayload(String channelName, byte[] data) {
                PacketBuffer buffer = new PacketBuffer(Unpooled.wrappedBuffer(data));
                CosmicClientBridge.this.networkManager.sendPacketNoEvent(
                        new C17PacketCustomPayload(channelName, buffer));
            }
        });
        this.channel.addListener(new CosmicChannel.PacketListener() {
            @Override
            public void onUnregisteredPacket(short id, String json) {
                if (id == 49) {
                    final int packetGeneration;
                    synchronized (CosmicClientBridge.this) {
                        if (state != State.ACTIVE || !channel.isSecure()) return;
                        packetGeneration = generation;
                    }
                    minecraft.addScheduledTask(new Runnable() {
                        @Override public void run() {
                            synchronized (CosmicClientBridge.this) {
                                if (state != State.ACTIVE || generation != packetGeneration
                                        || !channel.isSecure()) return;
                            }
                            try {
                                hitsplats.accept(new JsonParser().parse(json).getAsJsonObject(),
                                        System.nanoTime(), minecraft.theWorld);
                            } catch (RuntimeException malformed) {
                                LOGGER.debug("Invalid Cosmic hitsplat packet", malformed);
                            }
                        }
                    });
                    return;
                }
                if (id != 22 && id != 70 && id != 71 && id != 74) return;
                synchronized (CosmicClientBridge.this) {
                    if (state != State.ACTIVE || !channel.isSecure()) return;
                    try {
                        cooldowns.accept(id, new JsonParser().parse(json).getAsJsonObject());
                    } catch (RuntimeException malformed) {
                        LOGGER.debug("Invalid Cosmic cooldown packet {}", id, malformed);
                    }
                }
            }

            @Override
            public void onPacket(PacketIn packet) {
                if (packet instanceof AllowedEmotesPacket) {
                    Set<String> allowed = ((AllowedEmotesPacket) packet).getAllowedEmotes();
                    synchronized (CosmicClientBridge.this) {
                        if (state != State.CLOSED && channel.isSecure()) {
                            allowedEmotes.clear();
                            if (allowed != null) for (String name : allowed) {
                                String normalized = CosmicEmoteCatalog.toProtocol(name);
                                if (normalized != null) allowedEmotes.add(normalized);
                            }
                            receivedAllowedEmotes = true;
                        }
                    }
                    LOGGER.info("[Cosmic Emote] RX packet 25 (allowed emotes list)");
                    return;
                }
                if (packet instanceof ShowEmotePacket) {
                    final ShowEmotePacket emotePacket = (ShowEmotePacket) packet;
                    LOGGER.info("[Cosmic Emote] RX packet 45: entityID={} emote={}",
                            emotePacket.getEntityID(), emotePacket.getEmote());
                    final int packetGeneration;
                    synchronized (CosmicClientBridge.this) {
                        if (state != State.ACTIVE || !channel.isSecure()) {
                            LOGGER.warn("[Cosmic Emote] Packet 45 ignored: Cosmic session inactive");
                            return;
                        }
                        packetGeneration = generation;
                    }
                    // CosmicChannel dispatch may run on the Netty thread.
                    // World entity lookup and animation state must run on Minecraft's thread.
                    minecraft.addScheduledTask(new Runnable() {
                        @Override public void run() {
                            synchronized (CosmicClientBridge.this) {
                                if (state != State.ACTIVE || generation != packetGeneration
                                        || !channel.isSecure()) {
                                    LOGGER.info("[Cosmic Emote] Packet 45 discarded after connection change");
                                    return;
                                }
                            }
                            if (minecraft.theWorld == null) {
                                LOGGER.info("[Cosmic Emote] Packet 45 not rendered: world unavailable");
                                return;
                            }
                            int entityID = emotePacket.getEntityID();
                            Entity entity = entityID == -1 ? minecraft.thePlayer
                                    : minecraft.theWorld.getEntityByID(entityID);
                            if (entity instanceof AbstractClientPlayer) {
                                boolean started = CosmicEmotePreview.playFromServer(
                                        (AbstractClientPlayer) entity, emotePacket.getEmote());
                                LOGGER.info("[Cosmic Emote] Packet 45 playback started={} entityID={} emote={}",
                                        started, entityID, emotePacket.getEmote());
                            } else {
                                LOGGER.info("[Cosmic Emote] Packet 45 not rendered: entityID={} not a loaded player",
                                        entityID);
                            }
                        }
                    });
                    return;
                }
                if (packet instanceof ServerPingAlliesPacket) {
                    boolean allowed;
                    synchronized (CosmicClientBridge.this) {
                        allowed = state == State.ACTIVE && channel.isSecure();
                    }
                    if (allowed && pingStore.accept((ServerPingAlliesPacket) packet, System.currentTimeMillis())
                            && minecraft.thePlayer != null) {
                        // Vanilla feedback sound; Cosmic's own `ping` sound is not bundled in Ruin.
                        minecraft.thePlayer.playSound("random.orb", 0.5F, 1.05F);
                    }
                    return;
                }
                if (packet instanceof SessionKeyPacket) {
                    boolean activate = false;
                    synchronized (CosmicClientBridge.this) {
                        if (state != State.CLOSED) {
                            if (joinGate.markSessionKeyReady()) {
                                state = State.ACTIVE;
                                activate = true;
                                LOGGER.info("[Cosmic] Session key and HMAC handshake are ready; encrypted channel is active");
                            } else {
                                LOGGER.info("[Cosmic] Session key accepted; waiting for the HTTP/HMAC handshake");
                            }
                        }
                    }
                    if (activate) {
                        sendRequiredIdentityPackets();
                    }
                }
            }
        });
    }

    /**
     * Consume REGISTER, UNREGISTER and cosmic custom payloads. Other vanilla
     * channels are returned to NetHandlerPlayClient unchanged.
     */
    public boolean handleCustomPayload(S3FPacketCustomPayload packet) {
        String channelName = packet.getChannelName();
        if ("REGISTER".equals(channelName) || "UNREGISTER".equals(channelName)) {
            byte[] payload = copyReadableBytes(packet.getBufferData());
            updateServerChannels("REGISTER".equals(channelName), payload);
            return true;
        }
        if (!PacketRegistry.CHANNEL_NAME.equals(channelName)) {
            return false;
        }

        byte[] payload = copyReadableBytes(packet.getBufferData());
        try {
            // Cosmic Reborn's official Java agent replaces the original
            // Cosmic address guard with `return true`: its TCPShield route is
            // outside the historical Cosmic /24 ranges. RSA recovery below
            // still authenticates packet 33 with Cosmic's embedded public key.
            channel.onCustomPayloadReceived(channelName, payload);
        } catch (RuntimeException exception) {
            LOGGER.warn("Rejected an invalid Cosmic custom payload", exception);
        }
        return true;
    }

    /** Read-only display state; scoped to this connection, cleared on world changes. */
    public CosmicPingStore getPingStore() { return pingStore; }

    public synchronized boolean canSendPing() {
        return state == State.ACTIVE && channel.isSecure()
                && serverChannels.contains(PacketRegistry.CHANNEL_NAME);
    }

    /** Transmit a real packet 12 over the already negotiated, encrypted Cosmic channel. */
    public boolean sendPing(double x, double y, double z, int dimension, boolean allies) {
        if (!canSendPing()) return false;
        try {
            channel.sendPacket(new PingAlliesPacket(x, y, z, dimension, allies));
            return true;
        } catch (RuntimeException exception) {
            LOGGER.warn("Unable to send Cosmic Ping Allies packet", exception);
            return false;
        }
    }

    /** The server advertises which of the original emotes this session can use. */
    public synchronized Set<String> getAllowedEmotes() {
        return Collections.unmodifiableSet(new HashSet<String>(allowedEmotes));
    }
    public synchronized boolean hasEmotePermissions() { return receivedAllowedEmotes; }
    public synchronized boolean canSendEmote(String name) {
        String normalized = CosmicEmoteCatalog.toProtocol(name);
        return normalized != null && state == State.ACTIVE && channel.isSecure()
                && serverChannels.contains(PacketRegistry.CHANNEL_NAME)
                && receivedAllowedEmotes && allowedEmotes.contains(normalized);
    }

    /** Transmit original packet 16 on the negotiated encrypted Cosmic session. */
    public boolean sendEmote(String name) {
        if (!canSendEmote(name)) return false;
        try {
            channel.sendPacket(new StartEmotePacket(name));
            LOGGER.info("[Cosmic Emote] TX packet 16 queued: emote={}", name);
            return true;
        } catch (RuntimeException exception) {
            LOGGER.warn("Unable to send Cosmic start emote packet", exception);
            return false;
        }
    }

    /**
     * Queue one valid emote packet without consulting packet 25's client-side
     * allowed list. This does not grant entitlements or change server policy.
     * Handshake and encrypted-session requirements still apply.
     */
    public boolean sendEmoteUnchecked(String name) {
        String normalized = CosmicEmoteCatalog.toProtocol(name);
        if (normalized == null) return false;
        synchronized (this) {
            if (state != State.ACTIVE || !channel.isSecure()
                    || !serverChannels.contains(PacketRegistry.CHANNEL_NAME)) return false;
        }
        try {
            channel.sendPacket(new StartEmotePacket(normalized));
            LOGGER.info("[Cosmic Emote] TX packet 16 queued (no local permission check): emote={}", normalized);
            return true;
        } catch (RuntimeException exception) {
            LOGGER.warn("Unable to send Cosmic start emote packet", exception);
            return false;
        }
    }

    /** Clear temporary markers when a world/respawn boundary occurs. */
    public void clearPings() { pingStore.clear(); }

    /** Set one of the current client's five one-shot status bits. */
    public synchronized void setStatusBit(int index) {
        if (index < 0 || index > 4) {
            throw new IllegalArgumentException("Cosmic status bit must be 0 through 4");
        }
        statusFlags |= 1 << index;
    }

    /** Called when a vanilla S00 keepalive arrives, before packet cancellation. */
    public void markVanillaKeepAlive() {
        setStatusBit(4);
    }

    /** Called after the corresponding C00 keepalive reaches Netty's write path. */
    public void afterVanillaKeepAlive(double fps) {
        boolean periodicDue;
        int packedStatus;

        synchronized (this) {
            if (state != State.ACTIVE || !channel.isSecure()) {
                return;
            }
            long now = System.nanoTime();
            periodicDue = now - lastPeriodicHeartbeatNanos >= PERIODIC_HEARTBEAT_NANOS;
            if (periodicDue) {
                lastPeriodicHeartbeatNanos = now;
            }
            packedStatus = statusFlags & 31;
            statusFlags = 0;
        }

        try {
            if (periodicDue) {
                channel.sendPacket(new PeriodicHeartbeatPacket());
            }
            channel.sendPacket(new ClientStatusPacket(fps, packedStatus));
        } catch (RuntimeException exception) {
            LOGGER.warn("Failed to send a Cosmic heartbeat", exception);
        }
    }

    /** Permanently dispose this connection's auth worker and key material. */
    public synchronized void close() {
        if (state == State.CLOSED) {
            return;
        }
        cooldowns.clear();
        hitsplats.clear();
        ++generation;
        state = State.CLOSED;
        serverChannels.clear();
        clientChannelAdvertised = false;
        joinGate.reset();
        statusFlags = 0;
        channel.reset();
        pingStore.clear();
        allowedEmotes.clear();
        receivedAllowedEmotes = false;
        minecraft.addScheduledTask(new Runnable() {
            @Override public void run() { CosmicEmotePreview.clear(); }
        });
        identityPacketsSent = false;
        worker.shutdownNow();
    }

    private void updateServerChannels(boolean register, byte[] payload) {
        String[] names = new String(payload, StandardCharsets.UTF_8).split("\u0000", -1);
        boolean cosmicChanged = false;
        boolean advertiseCosmic = false;
        boolean backendRestart = false;
        boolean payloadContainsCosmic = false;

        for (String name : names) {
            if (PacketRegistry.CHANNEL_NAME.equals(name)) {
                payloadContainsCosmic = true;
                break;
            }
        }

        LOGGER.info("[Cosmic] Received {} channel list: {}",
                register ? "REGISTER" : "UNREGISTER",
                new String(payload, StandardCharsets.UTF_8).replace('\u0000', ','));

        synchronized (this) {
            if (state == State.CLOSED) {
                return;
            }

            // Bungee backend transfers retain this NetworkManager/TCP
            // connection. The new backend repeats REGISTER cosmic without an
            // intervening UNREGISTER, but starts a fresh RSA/XTEA session. An
            // ACTIVE lobby key must therefore never survive that duplicate.
            if (register && payloadContainsCosmic
                    && serverChannels.contains(PacketRegistry.CHANNEL_NAME)
                    && state != State.WAIT_REGISTER) {
                resetForBackendTransfer();
                backendRestart = true;
            }

            for (String name : names) {
                if (name.length() == 0) {
                    continue;
                }
                if (register) {
                    cosmicChanged |= serverChannels.add(name) && PacketRegistry.CHANNEL_NAME.equals(name);
                } else {
                    cosmicChanged |= serverChannels.remove(name) && PacketRegistry.CHANNEL_NAME.equals(name);
                }
            }
            if (register && serverChannels.contains(PacketRegistry.CHANNEL_NAME)
                    && !clientChannelAdvertised) {
                clientChannelAdvertised = true;
                advertiseCosmic = true;
            }
        }

        if (backendRestart) {
            LOGGER.info("[Cosmic] Repeated cosmic REGISTER indicates a backend transfer; reset the cryptographic session");
        }

        if (register && (backendRestart || cosmicChanged || isWaitingForRegisteredCosmic())) {
            if (cosmicChanged) {
                LOGGER.info("[Cosmic] Server registered the cosmic plugin channel");
            }
            if (advertiseCosmic) {
                sendClientChannelRegistration();
            }
            startAuthentication();
        } else if (!register && cosmicChanged) {
            LOGGER.info("[Cosmic] Server unregistered the cosmic plugin channel");
            resetForUnregister();
        }
    }

    /**
     * The 1.8 REGISTER payload is the channel name as raw UTF-8 bytes. It is
     * not a PacketBuffer string and therefore has no VarInt length prefix.
     */
    private void sendClientChannelRegistration() {
        byte[] name = PacketRegistry.CHANNEL_NAME.getBytes(StandardCharsets.UTF_8);
        PacketBuffer buffer = new PacketBuffer(Unpooled.wrappedBuffer(name));
        networkManager.sendPacketNoEvent(new C17PacketCustomPayload("REGISTER", buffer));
        LOGGER.info("[Cosmic] Sent client REGISTER for the cosmic plugin channel");
    }

    private synchronized boolean isWaitingForRegisteredCosmic() {
        return state == State.WAIT_REGISTER && serverChannels.contains(PacketRegistry.CHANNEL_NAME);
    }

    private void startAuthentication() {
        final int attemptGeneration;
        final Session session;

        synchronized (this) {
            if (state != State.WAIT_REGISTER
                    || !serverChannels.contains(PacketRegistry.CHANNEL_NAME)) {
                return;
            }
            state = State.AUTHENTICATING;
            attemptGeneration = generation;
            session = minecraft.getSession();
            LOGGER.info("[Cosmic] Starting authentication for the current Minecraft session");
        }

        try {
            worker.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        final AuthResponse response = authClient.authenticate(session);
                        minecraft.addScheduledTask(new Runnable() {
                            @Override
                            public void run() {
                                installHandshake(attemptGeneration, response);
                            }
                        });
                    } catch (final Exception exception) {
                        minecraft.addScheduledTask(new Runnable() {
                            @Override
                            public void run() {
                                authenticationFailed(attemptGeneration, exception);
                            }
                        });
                    }
                }
            });
        } catch (RejectedExecutionException ignored) {
            // The connection was closed while REGISTER was being processed.
        }
    }

    private void installHandshake(final int attemptGeneration, AuthResponse response) {
        final HandshakePacket handshake;
        synchronized (this) {
            if (state != State.AUTHENTICATING || generation != attemptGeneration
                    || !serverChannels.contains(PacketRegistry.CHANNEL_NAME)) {
                return;
            }
            handshake = HandshakePacket.raw(authClient.serialize(response), CosmicAuthClient.VERSION);
            LOGGER.info("[Cosmic] Authentication accepted with a 128-hex server HMAC; sending packet 7");
        }

        try {
            channel.sendHandshake(handshake);
        } catch (RuntimeException exception) {
            synchronized (this) {
                if (state == State.AUTHENTICATING && generation == attemptGeneration) {
                    state = State.FAILED;
                }
            }
            LOGGER.warn("Cosmic packet 7 could not be sent; no credentials were logged", exception);
            return;
        }

        synchronized (this) {
            if (state != State.AUTHENTICATING || generation != attemptGeneration
                    || !serverChannels.contains(PacketRegistry.CHANNEL_NAME)) {
                return;
            }
            state = joinGate.markHandshakeSent() ? State.ACTIVE : State.WAIT_SESSION_KEY;
            if (state == State.ACTIVE) {
                LOGGER.info("[Cosmic] HMAC handshake sent; encrypted channel is active");
            } else {
                LOGGER.info("[Cosmic] HMAC handshake sent; waiting for packet 33");
            }
        }

        if (state == State.ACTIVE) {
            sendRequiredIdentityPackets();
        }

        // The current client repeats the identical, unencrypted packet 7 three
        // times at two-second intervals after the initial send.  The retries
        // are part of the wire behaviour, not new authentication attempts.
        scheduleHandshakeRetry(attemptGeneration, handshake, 2L);
        scheduleHandshakeRetry(attemptGeneration, handshake, 4L);
        scheduleHandshakeRetry(attemptGeneration, handshake, 6L);
    }

    private void scheduleHandshakeRetry(final int attemptGeneration,
            final HandshakePacket handshake, long delaySeconds) {
        try {
            worker.schedule(new Runnable() {
                @Override
                public void run() {
                    minecraft.addScheduledTask(new Runnable() {
                        @Override
                        public void run() {
                            synchronized (CosmicClientBridge.this) {
                                if (state == State.CLOSED || state == State.FAILED
                                        || generation != attemptGeneration
                                        || !serverChannels.contains(PacketRegistry.CHANNEL_NAME)) {
                                    return;
                                }
                            }
                            try {
                                channel.sendHandshake(handshake);
                            } catch (RuntimeException exception) {
                                LOGGER.warn("Cosmic packet 7 retry could not be sent", exception);
                            }
                        }
                    });
                }
            }, delaySeconds, TimeUnit.SECONDS);
        } catch (RejectedExecutionException ignored) {
            // The connection was closed before its retry could be scheduled.
        }
    }

    private synchronized void authenticationFailed(int attemptGeneration, Exception exception) {
        if (state == State.AUTHENTICATING && generation == attemptGeneration) {
            state = State.FAILED;
            LOGGER.warn("Cosmic authentication failed; no credentials were logged", exception);
        }
    }

    private synchronized void resetForUnregister() {
        if (state == State.CLOSED) {
            return;
        }
        cooldowns.clear();
        hitsplats.clear();
        ++generation;
        state = State.WAIT_REGISTER;
        clientChannelAdvertised = false;
        joinGate.reset();
        statusFlags = 0;
        channel.reset();
        pingStore.clear();
        allowedEmotes.clear();
        receivedAllowedEmotes = false;
        minecraft.addScheduledTask(new Runnable() {
            @Override public void run() { CosmicEmotePreview.clear(); }
        });
        identityPacketsSent = false;
    }

    /** Reset only per-backend state while preserving the live TCP channel list. */
    private synchronized void resetForBackendTransfer() {
        if (state == State.CLOSED) {
            return;
        }
        cooldowns.clear();
        hitsplats.clear();
        ++generation;
        state = State.WAIT_REGISTER;
        clientChannelAdvertised = false;
        joinGate.reset();
        statusFlags = 0;
        lastPeriodicHeartbeatNanos = System.nanoTime();
        channel.reset();
        pingStore.clear();
        allowedEmotes.clear();
        receivedAllowedEmotes = false;
        minecraft.addScheduledTask(new Runnable() {
            @Override public void run() { CosmicEmotePreview.clear(); }
        });
        identityPacketsSent = false;
    }

    /**
     * Send every client packet ID required by CCVerify's client predicate.
     * Packet 7 has already been sent and packet 9 follows the next vanilla
     * keepalive; this burst supplies IDs 11, 51 and the initial ID 17.
     */
    private void sendRequiredIdentityPackets() {
        synchronized (this) {
            if (identityPacketsSent || state != State.ACTIVE || !channel.isSecure()) {
                return;
            }
            identityPacketsSent = true;
        }

        try {
            String[] permissions = {
                    "printer", "freeroam", "breadcrumbs", "op", "interstellar", "banteam"
            };
            for (String permission : permissions) {
                channel.sendPacket(new PermissionRequestPacket(permission));
            }
            channel.sendPacket(new WorldNameRequestPacket());
            channel.sendPacket(new CooldownFeaturesPacket());
            channel.sendPacket(new PeriodicHeartbeatPacket());
            synchronized (this) {
                lastPeriodicHeartbeatNanos = System.nanoTime();
            }
            LOGGER.info("[Cosmic] Sent required packet 11 permission requests, packet 51 world request, and initial packet 17");
        } catch (RuntimeException exception) {
            synchronized (this) {
                identityPacketsSent = false;
            }
            LOGGER.warn("Failed to send required Cosmic identity packets", exception);
        }
    }

    private static byte[] copyReadableBytes(PacketBuffer buffer) {
        byte[] bytes = new byte[buffer.readableBytes()];
        buffer.getBytes(buffer.readerIndex(), bytes);
        return bytes;
    }

    private enum State {
        WAIT_REGISTER,
        AUTHENTICATING,
        WAIT_SESSION_KEY,
        ACTIVE,
        FAILED,
        CLOSED
    }
}
