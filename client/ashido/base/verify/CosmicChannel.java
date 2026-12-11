package client.ashido.base.verify;


import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import client.ashido.base.verify.crypto.PacketEncryptor;
import client.ashido.base.verify.crypto.PacketSecurity;
import client.ashido.base.verify.packet.PacketContainer;
import client.ashido.base.verify.packet.PacketIn;
import client.ashido.base.verify.packet.PacketOut;
import client.ashido.base.verify.packet.PacketRegistry;
import client.ashido.base.verify.packet.impl.SessionKeyPacket;


/**
 * Wire this into your Netty pipeline wherever you currently handle
 * vanilla plugin-channel (custom payload) packets. It doesn't touch
 * your MC protocol implementation directly — you feed it raw bytes and
 * it hands you back raw bytes to send, via {@link NetworkBridge}.
 *
 * Typical flow:
 *   1. Wait for the server's REGISTER list to contain "cosmic", announce the
 *      same channel back with a raw client REGISTER payload, authenticate, and
 *      call {@link #sendHandshake(PacketOut)}.
 *   2. Forward every incoming custom-payload packet on channel "cosmic"
 *      to {@link #onCustomPayloadReceived(String, byte[])}.
 *   3. Once packet 33 arrives, the session key is unwrapped automatically
 *      and the cipher is live — sendPacket()/receive both start encrypting.
 */
public class CosmicChannel {

    private final NetworkBridge bridge;
    private final List<PacketListener> listeners = new CopyOnWriteArrayList<>();

    private volatile PacketEncryptor encryptor;

    private final ArrayDeque<byte[]> inbox = new ArrayDeque<>();
    private final ArrayDeque<byte[]> deferredBeforeKey = new ArrayDeque<>();
    private boolean pendingPlaintext;
    private Short pendingId;
    private StringBuilder pendingContent;

    public CosmicChannel(NetworkBridge bridge) {
        this.bridge = bridge;
    }

    public boolean isSecure() {
        return encryptor != null;
    }

    public void addListener(PacketListener listener) {
        listeners.add(listener);
    }

    /** Clear all per-connection cryptographic and split-packet state. */
    public synchronized void reset() {
        encryptor = null;
        inbox.clear();
        deferredBeforeKey.clear();
        pendingId = null;
        pendingContent = null;
    }

    /** Handshake (packet 7) always travels in the clear, key or no key. */
    public void sendHandshake(PacketOut handshake) {
        sendPacket(handshake);
    }

    /** Send any registered outgoing packet. Encrypts automatically unless it's ID 7. */
    public void sendPacket(PacketOut packet) {
        short id = packet.getID();
        String json = packet.toJSON();

        for (Chunk chunk : chunk(json, 3000)) {
            String content;
            if (id == 7) {
                content = chunk.text;
            } else {
                if (encryptor == null) {
                    throw new IllegalStateException(
                            "Cannot send packet " + id + " before the session key (packet 33) has been received");
                }
                byte[] cipherBytes = encryptor.encrypt(chunk.text.getBytes(StandardCharsets.UTF_8), true);
                content = Base64.getEncoder().encodeToString(cipherBytes);
            }

            PacketContainer container = new PacketContainer(id, chunk.hasMore, content);
            byte[] wire = PacketContainer.GSON.toJson(container).getBytes(StandardCharsets.UTF_8);
            bridge.sendCustomPayload(PacketRegistry.CHANNEL_NAME, wire);
        }
    }

    /** Feed every incoming custom-payload packet here (filter to your channel handling as usual). */
    public synchronized void onCustomPayloadReceived(String channel, byte[] data) {
        if (!PacketRegistry.CHANNEL_NAME.equals(channel)) {
            return;
        }
        inbox.add(data);
        try {
            pump();
        } catch (RuntimeException ex) {
            inbox.clear();
            pendingId = null;
            pendingContent = null;
            pendingPlaintext = false;
            throw ex;
        }
    }

    private void pump() {
        while (!inbox.isEmpty()) {
            byte[] raw = inbox.poll();
            PacketContainer container = PacketContainer.GSON.fromJson(
                    new String(raw, StandardCharsets.UTF_8), PacketContainer.class);

            if (container == null || container.getProtocol() != PacketContainer.PROTOCOL) {
                throw new IllegalArgumentException("Unsupported Cosmic packet protocol");
            }

            short id = container.getPacketID();
            String content = container.getContent();
            if (content == null) {
                throw new IllegalArgumentException("Cosmic packet content is missing");
            }

            // Packet 33 is RSA-authenticated by dispatch. Reborn also sends plain JSON.
            // Detect this wire format before attempting Base64 decoding.
            boolean plaintext = pendingId != null ? pendingPlaintext
                    : content.trim().startsWith("{") || content.trim().startsWith("[");
            if (id != 33 && !plaintext) {
                if (encryptor == null) {
                    // Reborn can emit feature/configuration packets immediately
                    // after REGISTER and just before packet 33. Preserve their
                    // wire order and decode them as soon as the key is installed.
                    if (deferredBeforeKey.size() >= 128) {
                        throw new IllegalArgumentException("Too many Cosmic packets before session key");
                    }
                    deferredBeforeKey.add(raw);
                    continue;
                }
                content = new String(encryptor.decrypt(Base64.getDecoder().decode(content), true), StandardCharsets.UTF_8);
            }

            if (pendingId != null) {
                if (pendingId != id) {
                    throw new IllegalStateException("Split packet ID mismatch: expected " + pendingId + " got " + id);
                }
                pendingContent.append(content);
            } else {
                pendingPlaintext = plaintext;
                pendingId = id;
                pendingContent = new StringBuilder(content);
            }

            if (pendingContent.length() > 1024 * 1024) {
                throw new IllegalArgumentException("Cosmic split packet exceeds size limit");
            }
            if (container.isSplitNext()) {
                continue; // wait for the rest of the chunks
            }

            short completeId = pendingId;
            String completeJson = pendingContent.toString();
            pendingId = null;
            pendingContent = null;

            dispatch(completeId, completeJson);
            if (completeId == 33) {
                while (!deferredBeforeKey.isEmpty()) {
                    inbox.addFirst(deferredBeforeKey.removeLast());
                }
            }
        }
    }

    private void dispatch(short id, String json) {
        if (id == 33) {
            SessionKeyPacket sessionKeyPacket = PacketContainer.GSON.fromJson(json, SessionKeyPacket.class);
            byte[] rawKey = PacketSecurity.unwrapSessionKey(sessionKeyPacket.getSessionKey());
            this.encryptor = new PacketEncryptor(rawKey, true);
            notifyListeners(sessionKeyPacket);
            return;
        }

        Class<? extends PacketIn> clazz = PacketRegistry.inClass(id);
        if (clazz == null) {
            for (PacketListener listener : listeners) listener.onUnregisteredPacket(id, json);
            return;
        }

        PacketIn packet = PacketContainer.GSON.fromJson(json, clazz);
        notifyListeners(packet);
    }

    private void notifyListeners(PacketIn packet) {
        for (PacketListener listener : listeners) {
            listener.onPacket(packet);
        }
    }

    private static List<Chunk> chunk(String text, int size) {
        List<Chunk> chunks = new java.util.ArrayList<>();
        int len = text.length();
        if (len == 0) {
            chunks.add(new Chunk("", false));
            return chunks;
        }
        for (int i = 0; i < len; i += size) {
            int end = Math.min(i + size, len);
            chunks.add(new Chunk(text.substring(i, end), end < len));
        }
        return chunks;
    }

    private static final class Chunk {
        final String text;
        final boolean hasMore;

        Chunk(String text, boolean hasMore) {
            this.text = text;
            this.hasMore = hasMore;
        }
    }

    /** Implement this over whatever raw Netty channel your client already uses. */
    public interface NetworkBridge {
        /**
         * Send a vanilla custom-payload packet.
         * @param channel  plugin channel name (e.g. "cosmic" or "REGISTER")
         * @param data     raw payload bytes
         */
        void sendCustomPayload(String channel, byte[] data);
    }

    public interface PacketListener {
        void onPacket(PacketIn packet);

        default void onUnregisteredPacket(short id, String json) { }
    }
}
