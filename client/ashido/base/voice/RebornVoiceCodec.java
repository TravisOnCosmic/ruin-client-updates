package client.ashido.base.voice;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * Optional Opus 16kHz/mono codec compatible with Reborn voice packets.
 * Loads only the Java 8-compatible third-party Opus/JNA classes from a copy of
 * the user's agent JAR; never installs or invokes its javaagent/transformers.
 * Without the library, PCM transport remains available.
 */
public final class RebornVoiceCodec {
    private static final int SAMPLES = 320;
    private static final int PCM_BYTES = SAMPLES * 2;
    private Object opus;
    private Object encoder;
    private Class<?> pointerType;
    private Method createDecoder;
    private Method encode;
    private Method decode;
    private Method destroyEncoder;
    private Method destroyDecoder;
    private final Map<Long, Object> decoders = new HashMap<Long, Object>();
    private boolean available;

    public synchronized boolean init(File jar) {
        if (available) return true;
        if (jar == null || !jar.isFile()) return false;
        try {
            URLClassLoader loader = new URLClassLoader(new URL[]{jar.toURI().toURL()}, RebornVoiceCodec.class.getClassLoader());
            Class<?> opusLibrary = Class.forName("club.minnced.opus.util.OpusLibrary", true, loader);
            Boolean loaded = (Boolean) opusLibrary.getMethod("loadFromJar").invoke(null);
            if (!loaded.booleanValue()) throw new IllegalStateException("Opus native library unavailable");
            Class<?> api = Class.forName("tomp2p.opuswrapper.Opus", true, loader);
            pointerType = Class.forName("com.sun.jna.ptr.PointerByReference", true, loader);
            opus = api.getField("INSTANCE").get(null);
            Method createEncoder = api.getMethod("opus_encoder_create", int.class, int.class, int.class, IntBuffer.class);
            createDecoder = api.getMethod("opus_decoder_create", int.class, int.class, IntBuffer.class);
            encode = api.getMethod("opus_encode", pointerType, ShortBuffer.class, int.class, ByteBuffer.class, int.class);
            decode = api.getMethod("opus_decode", pointerType, byte[].class, int.class, ShortBuffer.class, int.class, int.class);
            destroyEncoder = api.getMethod("opus_encoder_destroy", pointerType);
            destroyDecoder = api.getMethod("opus_decoder_destroy", pointerType);
            IntBuffer result = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asIntBuffer();
            encoder = createEncoder.invoke(opus, 16000, 1, 2048, result);
            if (result.get(0) != 0 || encoder == null) throw new IllegalStateException("Opus encoder rejected input");
            available = true;
            return true;
        } catch (Throwable ex) {
            available = false;
            System.err.println("[Ruin Voice] Opus unavailable; raw PCM fallback: " + ex.getClass().getSimpleName());
            return false;
        }
    }

    public synchronized boolean isAvailable() { return available; }

    /** Prefixes audio with 0=PCM or 1=Opus, matching Reborn's payload format. */
    public synchronized byte[] wrap(byte[] pcm) {
        if (available && pcm != null && pcm.length >= PCM_BYTES) {
            try {
                ByteBuffer input = ByteBuffer.allocateDirect(PCM_BYTES).order(ByteOrder.LITTLE_ENDIAN);
                input.put(pcm, 0, PCM_BYTES).flip();
                ByteBuffer output = ByteBuffer.allocateDirect(1024);
                int n = ((Number)encode.invoke(opus, encoder, input.asShortBuffer(), SAMPLES, output, 1024)).intValue();
                if (n > 0 && n <= 1024) {
                    byte[] packet = new byte[n + 1];
                    packet[0] = 1;
                    output.position(0);
                    output.get(packet, 1, n);
                    return packet;
                }
            } catch (Throwable ignored) { }
        }
        if (pcm == null) return new byte[0];
        byte[] packet = new byte[pcm.length + 1];
        packet[0] = 0;
        System.arraycopy(pcm, 0, packet, 1, pcm.length);
        return packet;
    }

    /** Returns 16-bit LE PCM, or empty audio if Opus data cannot be decoded. */
    public synchronized byte[] unwrap(long speakerKey, byte[] encoded) {
        if (encoded == null || encoded.length <= 1) return new byte[0];
        if (encoded[0] == 0) {
            byte[] pcm = new byte[encoded.length - 1];
            System.arraycopy(encoded, 1, pcm, 0, pcm.length);
            return pcm;
        }
        if (encoded[0] != 1 || !available) return new byte[0];
        try {
            Object decoder = decoders.get(speakerKey);
            if (decoder == null) {
                IntBuffer result = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asIntBuffer();
                decoder = createDecoder.invoke(opus, 16000, 1, result);
                if (result.get(0) != 0 || decoder == null) return new byte[0];
                if (decoders.size() > 128) clearDecoders();
                decoders.put(speakerKey, decoder);
            }
            byte[] payload = new byte[encoded.length - 1];
            System.arraycopy(encoded, 1, payload, 0, payload.length);
            ByteBuffer out = ByteBuffer.allocateDirect(PCM_BYTES).order(ByteOrder.LITTLE_ENDIAN);
            int samples = ((Number)decode.invoke(opus, decoder, payload, payload.length,
                    out.asShortBuffer(), SAMPLES, 0)).intValue();
            if (samples <= 0 || samples > SAMPLES) return new byte[0];
            byte[] pcm = new byte[samples * 2];
            out.position(0);
            out.get(pcm);
            return pcm;
        } catch (Throwable ignored) { return new byte[0]; }
    }

    private void clearDecoders() {
        for (Object decoder : decoders.values()) try { destroyDecoder.invoke(opus, decoder); } catch (Throwable ignored) { }
        decoders.clear();
    }

    /** Drop old speakers on disconnect without unloading the native library. */
    public synchronized void clearSpeakers() { clearDecoders(); }

    public synchronized void close() {
        clearDecoders();
        if (encoder != null && destroyEncoder != null) try { destroyEncoder.invoke(opus, encoder); } catch (Throwable ignored) { }
        encoder = null;
        available = false;
    }
}
