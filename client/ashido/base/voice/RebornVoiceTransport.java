package client.ashido.base.voice;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Reborn's authenticated UDP voice transport. No fabricated verification:
 * server-issued 32-byte token is sent in HELLO (type 2), and the client only
 * sends voice after the server confirms type 8/status 0.
 */
public final class RebornVoiceTransport {
    public static final int DEFAULT_PORT = 9876;
    private final ArrayBlockingQueue<IncomingVoice> incoming = new ArrayBlockingQueue<IncomingVoice>(128);
    private final AtomicInteger sequence = new AtomicInteger();
    private volatile DatagramSocket socket;
    private volatile InetAddress server;
    private volatile int port;
    private volatile boolean running;
    private volatile boolean verified;
    private volatile boolean rejected;
    private volatile long lastRx;
    private volatile float serverRange = 48f;
    private Thread reader;
    private Thread keepalive;
    private byte[] sessionToken;

    public synchronized boolean connect(byte[] issuedToken, String host, int port) {
        disconnect();
        if (issuedToken == null || issuedToken.length != 32 || host == null || host.trim().isEmpty()
                || port < 1 || port > 65535) return false;
        try {
            // The endpoint and token must come from the live Minecraft server,
            // never a user-editable hard-coded bypass value.
            this.server = InetAddress.getByName(host.trim());
            this.port = port;
            this.sessionToken = Arrays.copyOf(issuedToken, issuedToken.length);
            this.socket = new DatagramSocket();
            this.socket.setSoTimeout(100);
            this.running = true;
            this.verified = false;
            this.rejected = false;
            this.sequence.set(0);
            this.lastRx = System.currentTimeMillis();
            sendHello();
            final DatagramSocket capturedSocket = this.socket;
            reader = new Thread(new Runnable() { public void run() { receiveLoop(capturedSocket); } }, "RuinVoiceReceive");
            reader.setDaemon(true);
            reader.start();
            keepalive = new Thread(new Runnable() { public void run() { pingLoop(capturedSocket); } }, "RuinVoiceKeepalive");
            keepalive.setDaemon(true);
            keepalive.start();
            return true;
        } catch (Exception ex) {
            System.err.println("[Ruin Voice] Failed to open voice transport: " + ex.getMessage());
            disconnect();
            return false;
        }
    }

    private void sendHello() {
        byte[] token = sessionToken;
        if (token == null || token.length != 32) return;
        byte[] hello = new byte[33];
        hello[0] = 2;
        System.arraycopy(token, 0, hello, 1, 32);
        send(hello);
    }

    private void send(byte[] payload) {
        DatagramSocket s = socket;
        if (!running || s == null || s.isClosed() || server == null) return;
        try {
            s.send(new DatagramPacket(payload, payload.length, server, port));
        } catch (IOException ignored) { }
    }

    public void sendAudio(byte[] encoded) {
        if (!running || !verified || encoded == null || encoded.length == 0 || encoded.length > 1500) return;
        ByteBuffer b = ByteBuffer.allocate(encoded.length + 5).order(ByteOrder.BIG_ENDIAN);
        b.put((byte)1).putInt(sequence.incrementAndGet()).put(encoded);
        send(b.array());
    }

    private void receiveLoop(DatagramSocket expected) {
        byte[] buffer = new byte[2048];
        while (running && socket == expected && !expected.isClosed()) {
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
            try {
                expected.receive(packet);
                // Ignore responses from endpoints other than the server's voice relay.
                if (!packet.getAddress().equals(server) || packet.getPort() != port) continue;
                int length = packet.getLength();
                if (length < 1) continue;
                lastRx = System.currentTimeMillis();
                int type = buffer[0] & 0xff;
                if (type == 8 && length >= 2) {
                    verified = (buffer[1] == 0);
                    rejected = !verified;
                } else if (type == 1 && verified && length > 30) {
                    // Reborn server media relay: 1-byte type, then 29-byte
                    // speaker/position header, then codec-prefixed audio.
                    byte[] media = Arrays.copyOfRange(buffer, 1, length);
                    if (!incoming.offer(new IncomingVoice(media))) {
                        incoming.poll();
                        incoming.offer(new IncomingVoice(media));
                    }
                } else if (type == 9 || type == 10) {
                    // type 9: speaking status; type 10: server proximity range.
                    if (type == 10 && length >= 5) {
                        float value = ByteBuffer.wrap(buffer, 1, 4).order(ByteOrder.LITTLE_ENDIAN).getFloat();
                        if (Float.isFinite(value) && value > 0f && value < 500f) serverRange = value;
                    }
                }
            } catch (SocketTimeoutException ignored) {
            } catch (IOException ex) {
                if (!running || expected.isClosed()) break;
            }
        }
    }

    private void pingLoop(DatagramSocket expected) {
        while (running && socket == expected) {
            try { Thread.sleep(10000L); } catch (InterruptedException ex) { break; }
            if (!running || socket != expected) break;
            if (verified && System.currentTimeMillis() - lastRx > 15000L) {
                // Reborn reopens its UDP socket after a silent relay. Keeping the
                // old socket can leave us stuck behind an expired UDP mapping.
                synchronized (this) {
                    if (running && socket == expected && sessionToken != null && server != null) {
                        byte[] token = Arrays.copyOf(sessionToken, sessionToken.length);
                        try {
                            connect(token, server.getHostAddress(), port);
                        } finally {
                            Arrays.fill(token, (byte)0);
                        }
                    }
                }
                break;
            }
            // The server also expects this while verified; without it an idle
            // voice session falls back to "Connecting" after 15 seconds.
            if (!rejected) sendHello();
        }
    }

    public IncomingVoice pollAudio() { return incoming.poll(); }
    public boolean isVerified() { return running && verified; }
    public boolean isRejected() { return rejected; }
    public boolean isConnecting() { return running && !verified && !rejected; }
    public float getServerRange() { return serverRange; }

    public synchronized void disconnect() {
        if (running && socket != null && !socket.isClosed()) {
            try { send(new byte[]{3}); } catch (Exception ignored) { }
        }
        running = false;
        verified = false;
        rejected = false;
        if (socket != null) socket.close();
        socket = null;
        if (reader != null) reader.interrupt();
        if (keepalive != null) keepalive.interrupt();
        reader = null;
        keepalive = null;
        incoming.clear();
        if (sessionToken != null) Arrays.fill(sessionToken, (byte)0);
        sessionToken = null;
    }

    public static final class IncomingVoice {
        public final byte[] media;
        private IncomingVoice(byte[] media) { this.media = media; }
    }
}
