package client.ashido.impl.waypoint;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.util.Vec3;

/**
 * Opt-in, bounded load test for a server the user controls.
 *
 * Requires `.pingallies armtest` on the connected server before using the
 * Server 1500 Test module action. One packet is submitted per eligible game
 * tick (max 20 per second); no timers/threads or catch-up bursts are used.
 *
 * The arm is scoped to one handler, world instance, dimension and server
 * address. It is intentionally NOT persisted with the module settings.
 */
public final class CosmicPingServerTest {
    public static final int MAX_PACKETS = 1500;
    public static final int MAX_RATE = 20;

    private static NetHandlerPlayClient authorizedConnection;
    private static Object authorizedWorld;
    private static String authorizedServer;
    private static int authorizedDimension;

    private static boolean running;
    private static int target;
    private static int sent;
    private static int rate;
    private static double x, y, z;
    private static int dimension;
    private static boolean allies;
    private static long nextSendNanos;

    private CosmicPingServerTest() { }

    public static synchronized boolean arm() {
        Minecraft mc = Minecraft.getMinecraft();
        NetHandlerPlayClient connection = mc.getNetHandler();
        String host = getServerAddress(mc);
        if (mc.theWorld == null || mc.thePlayer == null || connection == null || host == null
                || !connection.isCosmicPingAvailable()) {
            CosmicPingActions.feedback("Cannot arm: join your test server with an authenticated Cosmic session.");
            return false;
        }
        if (running) {
            CosmicPingActions.feedback("Cancel the running test before rearming.");
            return false;
        }
        authorizedConnection = connection;
        authorizedWorld = mc.theWorld;
        authorizedServer = host;
        authorizedDimension = mc.thePlayer.dimension;
        CosmicPingActions.feedback("Network test armed for THIS connection only (" + host + "). "
                + "Only use it on a server you control. Select Server 1500 Test, then press your bind.");
        return true;
    }

    public static synchronized boolean start(int requestedCount, int requestedRate, boolean alliesFlag) {
        Minecraft mc = Minecraft.getMinecraft();
        if (running) {
            CosmicPingActions.feedback("Network ping test already running: " + sent + "/" + target
                    + ". Use .pingallies canceltest to stop.");
            return false;
        }
        if (!isAuthorized(mc)) {
            disarmSilently();
            CosmicPingActions.feedback("Test server not armed. On YOUR test server, run .pingallies armtest first.");
            return false;
        }
        Vec3 point = CosmicPingActions.crosshairPoint(mc);
        if (point == null) return false;
        if (requestedCount < 1 || requestedCount > MAX_PACKETS || requestedRate < 1
                || requestedRate > MAX_RATE) {
            CosmicPingActions.feedback("Invalid test settings (1-1500 packets, 1-20 packets/sec).");
            return false;
        }
        target = requestedCount;
        rate = requestedRate;
        sent = 0;
        x = point.xCoord;
        y = point.yCoord;
        z = point.zCoord;
        dimension = mc.thePlayer.dimension;
        allies = alliesFlag;
        nextSendNanos = 0L;
        running = true;
        CosmicPingActions.feedback("Started real server test: " + target + " encrypted pings, up to "
                + rate + "/sec, to " + authorizedServer + ". No catch-up bursts.");
        return true;
    }

    public static synchronized void tick() {
        tickAt(System.nanoTime());
    }

    /** Exposed to package tests to validate timing without wall-clock delays. */
    static synchronized void tickAt(long nowNanos) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!isAuthorized(mc)) {
            if (running) CosmicPingActions.feedback("Network ping test cancelled: server, world or session changed.");
            disarmSilently();
            return;
        }
        if (!running || nowNanos < nextSendNanos) return;
        // This is the same authenticated, encrypted packet 12 path as a normal
        // PingAllies keypress. A failed send immediately stops the run.
        if (!authorizedConnection.sendCosmicPing(x, y, z, dimension, allies)) {
            CosmicPingActions.feedback("Network ping test stopped: send failed after " + sent + " packets.");
            running = false;
            return;
        }
        sent++;
        nextSendNanos = nowNanos + 1000000000L / rate;
        if (sent >= target) {
            running = false;
            CosmicPingActions.feedback("Network ping test complete: submitted " + sent + "/" + target
                    + " packets. Server processing/delivery not confirmed.");
        } else if (sent % 250 == 0) {
            CosmicPingActions.feedback("Network ping test progress: " + sent + "/" + target);
        }
    }

    public static synchronized void cancelIfRunning(String reason) {
        if (running) cancel(reason);
    }

    public static synchronized void cancel(String reason) {
        if (running) {
            running = false;
            CosmicPingActions.feedback("Network ping test stopped at " + sent + "/" + target + ": " + reason);
        }
    }

    public static synchronized void disarm(String reason) {
        cancel(reason);
        disarmSilently();
    }

    private static void disarmSilently() {
        running = false;
        authorizedConnection = null;
        authorizedWorld = null;
        authorizedServer = null;
        authorizedDimension = 0;
    }

    public static synchronized String status() {
        Minecraft mc = Minecraft.getMinecraft();
        boolean armed = isAuthorized(mc);
        return "server test " + (running ? "running " + sent + "/" + target :
                armed ? "armed for " + authorizedServer : "not armed")
                + ", max 20 packets/sec";
    }

    private static boolean isAuthorized(Minecraft mc) {
        String server = getServerAddress(mc);
        return authorizedConnection != null && mc.thePlayer != null && mc.theWorld != null
                && authorizedConnection == mc.getNetHandler() && authorizedWorld == mc.theWorld
                && authorizedDimension == mc.thePlayer.dimension && server != null
                && server.equals(authorizedServer) && authorizedConnection.isCosmicPingAvailable();
    }

    private static String getServerAddress(Minecraft mc) {
        ServerData server = mc.getCurrentServerData();
        if (server == null || server.serverIP == null || server.serverIP.trim().isEmpty()) return null;
        return server.serverIP.trim().toLowerCase(Locale.ROOT);
    }
}
