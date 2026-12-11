package client.ashido.base.voice;

import java.io.File;
import java.util.concurrent.locks.LockSupport;
import javax.sound.sampled.*;

/** Streams one WAV at a time in paced 20ms frames; never retains the whole file. */
public final class RuinVoiceWavPlayer {
    private static final AudioFormat FORMAT = new AudioFormat(16000f, 16, 1, true, false);
    private volatile boolean running = true;
    private volatile AudioInputStream stream;
    private volatile String error;
    private volatile String monitorError;
    private volatile boolean monitorEnabled;
    private volatile boolean monitorFailed;
    private volatile SourceDataLine monitorLine;
    private final Thread worker;

    public RuinVoiceWavPlayer(final File file) {
        worker = new Thread(() -> play(file), "RuinVoiceWav");
        worker.setDaemon(true);
        worker.start();
    }

    private void play(File file) {
        try {
            while (running) {
                try (AudioInputStream original = AudioSystem.getAudioInputStream(file);
                     AudioInputStream pcm = AudioSystem.getAudioInputStream(FORMAT, original)) {
                    stream = pcm;
                    byte[] frame = new byte[640];
                    boolean hadAudio = false;
                    long next = System.nanoTime();
                    while (running) {
                        if (!RuinVoiceService.isAuthenticated()) {
                            if (!monitorEnabled) closeMonitor();
                            LockSupport.parkNanos(20000000L);
                            next = System.nanoTime();
                            continue;
                        }
                        int count = 0;
                        while (running && count < frame.length) {
                            int n = pcm.read(frame, count, frame.length - count);
                            if (n < 0) break;
                            if (n == 0) throw new IllegalStateException("WAV decoder returned no audio");
                            count += n;
                        }
                        if (count == 0) break;
                        hadAudio = true;
                        java.util.Arrays.fill(frame, count, frame.length, (byte)0);
                        if (!running) break;
                        boolean sent = RuinVoiceService.sendMusicFrame(this, frame);
                        if (sent && monitorEnabled) playLocal(frame);
                        else if (!monitorEnabled) closeMonitor();
                        next += 20000000L;
                        long remaining = next - System.nanoTime();
                        if (remaining > 0) LockSupport.parkNanos(remaining);
                        else next = System.nanoTime();
                    }
                    if (running && !hadAudio) throw new IllegalArgumentException("WAV contains no audio");
                } finally { stream = null; }
            }
        } catch (Exception ex) {
            if (running) error = "Cannot play voice.wav: " + ex.getMessage();
        } finally { running = false; closeMonitor(); }
    }

    public String getError() { return error; }

    public void setMonitorEnabled(boolean enabled) {
        if (monitorEnabled == enabled) return;
        monitorEnabled = enabled;
        if (!enabled) {
            monitorFailed = false;
            monitorError = null;
        }
    }

    public String takeMonitorError() {
        String result = monitorError;
        monitorError = null;
        return result;
    }

    private void playLocal(byte[] frame) {
        if (monitorFailed) return;
        try {
            SourceDataLine line = monitorLine;
            if (line == null) {
                line = (SourceDataLine)AudioSystem.getLine(new DataLine.Info(SourceDataLine.class, FORMAT));
                line.open(FORMAT, frame.length * 8);
                line.start();
                monitorLine = line;
            }
            line.write(frame, 0, frame.length);
        } catch (Exception ex) {
            monitorFailed = true;
            monitorError = "Voice Music monitor unavailable: " + ex.getMessage();
            closeMonitor();
        }
    }

    private void closeMonitor() {
        SourceDataLine line = monitorLine;
        monitorLine = null;
        if (line != null) try { line.stop(); line.close(); } catch (Exception ignored) { }
    }

    public void stop() {
        running = false;
        worker.interrupt();
        AudioInputStream current = stream;
        if (current != null) try { current.close(); } catch (Exception ignored) { }
        closeMonitor();
    }
}
