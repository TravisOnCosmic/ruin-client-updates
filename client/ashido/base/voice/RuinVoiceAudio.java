package client.ashido.base.voice;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;

/** Push-to-talk capture and 3D-ish speaker playback; no stored recordings. */
public final class RuinVoiceAudio {
    private static final AudioFormat MIC_FORMAT = new AudioFormat(16000f, 16, 1, true, false);
    private static final AudioFormat OUT_FORMAT = new AudioFormat(16000f, 16, 2, true, false);
    private final RebornVoiceCodec codec;
    private final RebornVoiceTransport transport;
    private volatile Session session;
    private volatile boolean ptt;
    private volatile float volume = 0.75f;
    private volatile double listenerX, listenerY, listenerZ;
    private volatile float listenerYaw;
    private Thread micThread, outputThread;



    public RuinVoiceAudio(RebornVoiceCodec codec, RebornVoiceTransport transport) {
        this.codec = codec;
        this.transport = transport;
    }

    private static final class Session {
        volatile boolean running = true;
        volatile TargetDataLine activeMic;
        volatile SourceDataLine activeOutput;
    }

    public synchronized void start() {
        if (session != null) return;
        final Session session = new Session();
        this.session = session;
        micThread = new Thread(new Runnable() { public void run() { captureLoop(session); } }, "RuinVoiceMicrophone");
        micThread.setDaemon(true);
        micThread.start();
        outputThread = new Thread(new Runnable() { public void run() { outputLoop(session); } }, "RuinVoicePlayback");
        outputThread.setDaemon(true);
        outputThread.start();
    }

    public void update(boolean pushToTalk, float newVolume, double x, double y, double z, float yaw) {
        Session session = this.session;
        if (session == null) return;
        ptt = pushToTalk;
        volume = Math.max(0f, Math.min(2f, newVolume));
        listenerX = x;
        listenerY = y;
        listenerZ = z;
        listenerYaw = yaw;
        if (!pushToTalk) {
            TargetDataLine line = session.activeMic;
            if (line != null && line.isOpen()) {
                // Do not leave a microphone active when PTT is released.
                line.stop();
                line.close();
            }
        }
    }

    private void captureLoop(Session session) {
        byte[] block = new byte[640]; // 20ms, 16 kHz, 16-bit mono LE
        while (session.running) {
            if (!ptt || !transport.isVerified()) {
                closeMic(session);
                sleep(30);
                continue;
            }
            try {
                if (session.activeMic == null || !session.activeMic.isOpen()) {
                    DataLine.Info info = new DataLine.Info(TargetDataLine.class, MIC_FORMAT);
                    TargetDataLine line = (TargetDataLine) AudioSystem.getLine(info);
                    session.activeMic = line;
                    line.open(MIC_FORMAT, 640 * 8);
                    line.start();
                    session.activeMic = line;
                }
                int offset = 0;
                while (session.running && ptt && transport.isVerified() && offset < block.length) {
                    int count = session.activeMic.read(block, offset, block.length - offset);
                    if (count <= 0) break;
                    offset += count;
                }
                if (offset == block.length && session.running && ptt && transport.isVerified()) {
                    // Light noise gate. Silence is transmitted as zero energy;
                    // the relay can still determine PTT state from the stream.
                    if (rms(block) >= 130.0) transport.sendAudio(codec.wrap(block));
                }
            } catch (Exception ex) {
                closeMic(session);
                sleep(350);
            }
        }
        closeMic(session);
    }

    private static double rms(byte[] pcm) {
        long sum = 0;
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            short v = (short)((pcm[i] & 255) | (pcm[i + 1] << 8));
            sum += (long)v * v;
        }
        return Math.sqrt((double)sum / Math.max(1, pcm.length / 2));
    }

    private void outputLoop(Session session) {
        try {
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, OUT_FORMAT);
            SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
            session.activeOutput = line;
            line.open(OUT_FORMAT, 1280 * 12);
            line.start();
            session.activeOutput = line;
            while (session.running) {
                RebornVoiceTransport.IncomingVoice packet = transport.pollAudio();
                if (packet == null || !transport.isVerified()) { sleep(5); continue; }
                byte[] media = packet.media;
                if (media.length <= 30) continue;
                ByteBuffer header = ByteBuffer.wrap(media).order(ByteOrder.BIG_ENDIAN);
                int spatial = media[0] & 255;
                long speakerA = header.getLong(1), speakerB = header.getLong(9);
                long speakerKey = speakerA ^ speakerB;
                ByteBuffer position = ByteBuffer.wrap(media).order(ByteOrder.LITTLE_ENDIAN);
                float x = position.getFloat(17), y = position.getFloat(21), z = position.getFloat(25);
                byte[] encoded = Arrays.copyOfRange(media, 29, media.length);
                byte[] pcm = codec.unwrap(speakerKey, encoded);
                if (pcm.length == 0) continue;
                byte[] stereo = spatial == 0 ? positionalStereo(pcm, x, y, z) : uniformStereo(pcm);
                line.write(stereo, 0, stereo.length);
            }
        } catch (Exception ex) {
            System.err.println("[Ruin Voice] Audio output unavailable: " + ex.getMessage());
        } finally { closeOutput(session); }
    }

    private byte[] positionalStereo(byte[] pcm, float x, float y, float z) {
        double dx = x - listenerX, dy = y - listenerY, dz = z - listenerZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double range = transport.getServerRange();
        if (dist > range) return new byte[pcm.length * 2];
        double falloff = 1.0 - (dist / Math.max(1.0, range));
        double rad = Math.toRadians(listenerYaw);
        double right = -Math.cos(rad) * dx - Math.sin(rad) * dz;
        double pan = Math.max(-1.0, Math.min(1.0, right / Math.max(0.5, Math.sqrt(dx*dx + dz*dz))));
        double leftGain = Math.max(0.0, falloff * (pan > 0 ? 1.0 - pan : 1.0)) * volume;
        double rightGain = Math.max(0.0, falloff * (pan < 0 ? 1.0 + pan : 1.0)) * volume;
        byte[] out = new byte[pcm.length * 2];
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            short sample = (short)((pcm[i] & 255) | (pcm[i + 1] << 8));
            short left = clamp16((int)(sample * leftGain));
            short rightSample = clamp16((int)(sample * rightGain));
            int at = i * 2;
            out[at] = (byte)left;
            out[at + 1] = (byte)(left >>> 8);
            out[at + 2] = (byte)rightSample;
            out[at + 3] = (byte)(rightSample >>> 8);
        }
        return out;
    }

    private byte[] uniformStereo(byte[] pcm) {
        byte[] out = new byte[pcm.length * 2];
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            short sample = (short)((pcm[i] & 255) | (pcm[i + 1] << 8));
            short scaled = clamp16((int)(sample * volume));
            int at = i * 2;
            out[at] = out[at + 2] = (byte)scaled;
            out[at + 1] = out[at + 3] = (byte)(scaled >>> 8);
        }
        return out;
    }

    private static short clamp16(int v) { return (short)Math.max(-32768, Math.min(32767, v)); }
    private static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) { } }

    private void closeMic(Session session) {
        TargetDataLine line = session.activeMic;
        session.activeMic = null;
        if (line != null) try { line.stop(); line.close(); } catch (Exception ignored) { }
    }
    private void closeOutput(Session session) {
        SourceDataLine line = session.activeOutput;
        session.activeOutput = null;
        if (line != null) try { line.stop(); line.close(); } catch (Exception ignored) { }
    }
    public synchronized void stop() {
        Session session = this.session;
        if (session == null) return;
        this.session = null;
        session.running = false;
        ptt = false;
        closeMic(session); closeOutput(session);
        if (micThread != null) micThread.interrupt();
        if (outputThread != null) outputThread.interrupt();
        micThread = null; outputThread = null;
    }
}
