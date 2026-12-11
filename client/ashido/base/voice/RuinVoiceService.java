package client.ashido.base.voice;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Connection-scoped bridge for Reborn's voicechat:auth custom payload.
 * Authentication is always server-issued and confirmed by the UDP server.
 * Tokens never go into JSON settings, screenshots, or console logs.
 */
public final class RuinVoiceService {
    public static final String AUTH_CHANNEL = "voicechat:auth";
    private static final RebornVoiceTransport TRANSPORT = new RebornVoiceTransport();
    private static final RebornVoiceCodec CODEC = new RebornVoiceCodec();
    private static final RuinVoiceAudio AUDIO = new RuinVoiceAudio(CODEC, TRANSPORT);
    private static boolean enabled;
    private static RuinVoiceWavPlayer music;
    private static float musicVolume = 2f;
    private static boolean monitorMusic;
    private static byte[] issuedToken;
    private static String endpoint;
    private static int endpointPort;
    private static String error = "";

    private RuinVoiceService() { }

    private static File locateCodecJar() {
        File userDir = net.minecraft.client.Minecraft.getMinecraft().mcDataDir;
        File jar = new File(userDir, "Ruin/reborn-agent.jar");
        if (!jar.isFile()) jar = new File("Ruin/reborn-agent.jar");
        if (!jar.isFile()) jar = new File("reborn-agent.jar");
        return jar;
    }

    public static synchronized boolean isSupportedChannel(String name) {
        return AUTH_CHANNEL.equals(name);
    }

    /** Payload: 32-byte ephemeral token, u16 BE UDP port, u16 BE host length, UTF-8 hostname. */
    public static synchronized void onServerAuth(byte[] payload) {
        if (payload == null || payload.length < 37 || payload.length > 512) return;
        int port = ((payload[32] & 0xff) << 8) | (payload[33] & 0xff);
        int length = ((payload[34] & 0xff) << 8) | (payload[35] & 0xff);
        if (port < 1 || length < 1 || length > 253 || 36 + length > payload.length) return;
        String host = new String(payload, 36, length, StandardCharsets.UTF_8).trim();
        if (host.isEmpty() || host.indexOf('/') >= 0 || host.indexOf('\\') >= 0) return;
        if (issuedToken != null) Arrays.fill(issuedToken, (byte)0);
        issuedToken = Arrays.copyOf(payload, 32);
        endpoint = host;
        endpointPort = port;
        error = "";
        if (enabled || music != null) reconnect();
    }

    private static void reconnect() {
        if (issuedToken == null || endpoint == null) return;
        File jar = locateCodecJar();
        CODEC.init(jar);
        AUDIO.start();
        TRANSPORT.disconnect();
        boolean opened = TRANSPORT.connect(issuedToken, endpoint, endpointPort);
        if (!opened) error = "Unable to reach voice relay";
    }

    public static synchronized void setEnabled(boolean state) {
        if (enabled == state) return;
        enabled = state;
        updateConnection();
    }

    private static void updateConnection() {
        if (enabled || music != null) {
            CODEC.init(locateCodecJar());
            AUDIO.start();
            if (!TRANSPORT.isVerified() && !TRANSPORT.isConnecting()) reconnect();
        } else {
            AUDIO.stop();
            TRANSPORT.disconnect();
            CODEC.clearSpeakers();
        }
    }

    public static synchronized void startMusic(File file) {
        if (music != null) music.stop();
        music = new RuinVoiceWavPlayer(file);
        music.setMonitorEnabled(monitorMusic);
        AUDIO.update(false, 0.75f, 0, 0, 0, 0f);
        updateConnection();
    }

    public static synchronized void stopMusic() {
        if (music == null) return;
        music.stop();
        music = null;
        updateConnection();
    }

    /** Apply gain to signed 16-bit little-endian PCM, saturating instead of wrapping. */
    static void amplifyMusic(byte[] pcm, float gain) {
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            short sample = (short)((pcm[i] & 255) | (pcm[i + 1] << 8));
            int amplified = Math.max(-32768, Math.min(32767, Math.round(sample * gain)));
            pcm[i] = (byte)amplified;
            pcm[i + 1] = (byte)(amplified >> 8);
        }
    }

    public static synchronized String musicError() {
        return music == null ? null : music.getError();
    }

    public static synchronized void setMusicVolume(float volume) {
        musicVolume = Float.isFinite(volume) ? Math.max(0f, Math.min(1000f, volume)) : 1f;
    }

    public static synchronized void setMusicMonitor(boolean enabled) {
        monitorMusic = enabled;
        if (music != null) music.setMonitorEnabled(enabled);
    }

    public static synchronized String musicMonitorError() {
        return music == null ? null : music.takeMonitorError();
    }

    static synchronized boolean sendMusicFrame(RuinVoiceWavPlayer sender, byte[] pcm) {
        if (music == sender && TRANSPORT.isVerified()) {
            amplifyMusic(pcm, musicVolume);
            TRANSPORT.sendAudio(CODEC.wrap(pcm));
            return true;
        }
        return false;
    }
    public static synchronized void disconnect() {
        AUDIO.stop();
        TRANSPORT.disconnect();
        CODEC.clearSpeakers();
        if (issuedToken != null) Arrays.fill(issuedToken, (byte)0);
        issuedToken = null;
        endpoint = null;
        endpointPort = 0;
        error = "";
        // Keep the preference; re-connect only when the next server issues a new token.
    }

    public static synchronized void tick(boolean pushToTalk, float volume, double x, double y, double z, float yaw) {
        if (enabled || music != null) AUDIO.update(pushToTalk && music == null, volume, x, y, z, yaw);
    }

    public static synchronized String status() {
        if (!enabled && music == null) return "Off";
        if (!error.isEmpty()) return "Error";
        if (TRANSPORT.isVerified()) return CODEC.isAvailable() ? "Verified" : "Verified PCM";
        if (TRANSPORT.isRejected()) return "Rejected";
        if (TRANSPORT.isConnecting()) return "Connecting";
        return "Waiting for server";
    }

    public static synchronized boolean isAuthenticated() { return TRANSPORT.isVerified(); }
    public static synchronized boolean hasOpus() { return CODEC.isAvailable(); }
}
