package client.ashido.impl.waypoint;

import java.util.Collections;
import java.util.List;

import client.ashido.base.verify.packet.impl.ServerPingAlliesPacket;
import client.ashido.impl.waypoint.CosmicPingStore.Ping;
import net.minecraft.client.Minecraft;

/**
 * Client-side load simulation of incoming Cosmic Ping Allies processing.
 * There is deliberately NO network send code in this class. It generates
 * synthetic packet objects and feeds the same bounded receive-side store.
 * Rate is capped to 5000 simulated events/s and 250 events per game tick.
 */
public final class CosmicPingSimulatedLoadTest {
    public static final int MAX_EVENTS_PER_SECOND = 5000;
    public static final int MAX_DURATION_SECONDS = 10;
    public static final int MAX_EVENTS_PER_TICK = 250;
    private static final long MAX_TICK_NANOS = 50000000L;

    private static final CosmicPingStore STORE = new CosmicPingStore();
    private static Object world;
    private static int dimension;
    private static boolean running;
    private static int configuredRate;
    private static int durationSeconds;
    private static int processed;
    private static int accepted;
    private static int sequence;
    private static long startNanos;
    private static long lastTickNanos;
    private static double fractionalBudget;
    private static double originX, originY, originZ;

    private CosmicPingSimulatedLoadTest() { }

    /** Press the assigned key once to start, again to stop. */
    public static synchronized void toggle(int eventsPerSecond, int seconds) {
        if (running) {
            cancel("stopped by keypress");
        } else {
            start(eventsPerSecond, seconds);
        }
    }

    public static synchronized boolean start(int eventsPerSecond, int seconds) {
        return startAt(eventsPerSecond, seconds, System.nanoTime());
    }

    /** Package-level clock injection makes rate and lifecycle tests deterministic. */
    static synchronized boolean startAt(int eventsPerSecond, int seconds, long nowNanos) {
        Minecraft mc = Minecraft.getMinecraft();
        if (running) return false;
        if (mc.theWorld == null || mc.thePlayer == null || mc.currentScreen != null) return false;
        if (eventsPerSecond < 0 || eventsPerSecond > MAX_EVENTS_PER_SECOND
                || seconds < 1 || seconds > MAX_DURATION_SECONDS) {
            CosmicPingActions.feedback("Invalid simulation settings: 0-5000 events/sec, 1-10 seconds.");
            return false;
        }
        STORE.clear();
        world = mc.theWorld;
        dimension = mc.thePlayer.dimension;
        originX = mc.thePlayer.posX;
        originY = mc.thePlayer.posY;
        originZ = mc.thePlayer.posZ;
        configuredRate = eventsPerSecond;
        durationSeconds = seconds;
        startNanos = nowNanos;
        lastTickNanos = nowNanos;
        fractionalBudget = 0d;
        processed = accepted = sequence = 0;
        running = true;
        CosmicPingActions.feedback("Local PingAllies simulation started at " + configuredRate
                + " events/sec for " + durationSeconds + "s. NO packets sent to server."
                + " Press your bind again to stop.");
        return true;
    }

    public static synchronized void tick() {
        tickAt(System.nanoTime());
    }

    static synchronized void tickAt(long nowNanos) {
        if (!running) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld != world || mc.thePlayer == null
                || mc.thePlayer.dimension != dimension) {
            cancel("world or dimension changed");
            STORE.clear();
            world = null;
            return;
        }
        long elapsed = Math.max(0L, nowNanos - lastTickNanos);
        // Do not catch up with a large simulated event burst after a frozen tick.
        long simulatedElapsed = Math.min(elapsed, MAX_TICK_NANOS);
        lastTickNanos = nowNanos;
        fractionalBudget += configuredRate * (simulatedElapsed / 1000000000d);
        int thisTick = Math.min(MAX_EVENTS_PER_TICK, (int)fractionalBudget);
        fractionalBudget -= thisTick;
        long timestampMillis = System.currentTimeMillis();
        for (int i = 0; i < thisTick; i++) {
            int n = sequence++;
            // Valid sender identifiers and coordinates; only the last 64 are visible.
            double angle = n * 2.399963229728653d;
            double distance = 8d + (n % 12) * 1.2d;
            ServerPingAlliesPacket synthetic = new ServerPingAlliesPacket(
                    "Test" + (n % 1000000),
                    originX + Math.cos(angle) * distance,
                    originY + 1.5d + n % 3,
                    originZ + Math.sin(angle) * distance,
                    dimension, true);
            if (STORE.accept(synthetic, timestampMillis)) accepted++;
            processed++;
        }
        if (nowNanos - startNanos >= durationSeconds * 1000000000L) {
            running = false;
            CosmicPingActions.feedback("Local simulation complete: " + processed + " processed, "
                    + accepted + " accepted, " + STORE.size()
                    + " visible markers. ZERO network packets sent.");
        }
    }

    public static synchronized void cancelIfRunning(String reason) {
        if (running) cancel(reason);
    }

    public static synchronized void cancel(String reason) {
        if (running) {
            running = false;
            CosmicPingActions.feedback("Local simulation stopped: " + processed
                    + " processed (" + reason + "). No network packets sent.");
        }
    }

    public static synchronized boolean isRunning() { return running; }
    public static synchronized int processed() { return processed; }
    public static synchronized int accepted() { return accepted; }

    public static synchronized String status() {
        return "local simulation " + (running ? "running " : "idle ")
                + processed + " events, " + configuredRate + "/sec, "
                + durationSeconds + "s (offline)";
    }

    /** World-scoped visualization; never added to real incoming packet storage. */
    public static synchronized List<Ping> visible(Object currentWorld, int currentDimension, long nowMillis) {
        if (currentWorld == null || currentWorld != world) {
            STORE.clear();
            world = null;
            running = false;
            return Collections.emptyList();
        }
        return STORE.visible(currentDimension, nowMillis);
    }
}
