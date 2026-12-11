package client.ashido.impl.waypoint;

import java.util.Collections;
import java.util.List;

import client.ashido.base.verify.packet.impl.ServerPingAlliesPacket;
import client.ashido.impl.waypoint.CosmicPingStore.Ping;
import net.minecraft.client.Minecraft;

/** Exercises the real incoming-ping store locally. NEVER transmits a network packet. */
public final class CosmicPingLocalStressTest {
    public static final int EVENT_COUNT = 1500;
    private static final CosmicPingStore LOCAL_STORE = new CosmicPingStore();
    private static Object testWorld;

    private CosmicPingLocalStressTest() { }

    /** Simulate 1500 incoming packet events, rendering the store's bounded last 64. */
    public static synchronized void run() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        LOCAL_STORE.clear();
        testWorld = mc.theWorld;
        final long now = System.currentTimeMillis();
        final long start = System.nanoTime();
        int accepted = 0;
        for (int i = 0; i < EVENT_COUNT; i++) {
            // Deterministic coordinates surrounding the player, not a server destination.
            double angle = (i * 2.399963229728653d);
            double distance = 8d + (i % 12) * 1.2d;
            double x = mc.thePlayer.posX + Math.cos(angle) * distance;
            double y = mc.thePlayer.posY + 1.5d + (i % 3);
            double z = mc.thePlayer.posZ + Math.sin(angle) * distance;
            ServerPingAlliesPacket synthetic = new ServerPingAlliesPacket(
                    "RuinTest" + i, x, y, z, mc.thePlayer.dimension, true);
            if (LOCAL_STORE.accept(synthetic, now)) accepted++;
        }
        long elapsedMicros = (System.nanoTime() - start) / 1000L;
        CosmicPingActions.feedback("Local test: " + accepted + "/" + EVENT_COUNT
                + " simulated incoming ping events in " + elapsedMicros
                + " us; " + LOCAL_STORE.size() + " markers visible for 30s. No network packets sent.");
    }

    /** World-scoped local markers, separate from real server pings. */
    public static synchronized List<Ping> visible(Object currentWorld, int dimension, long now) {
        if (currentWorld == null || testWorld != currentWorld) {
            LOCAL_STORE.clear();
            testWorld = null;
            return Collections.emptyList();
        }
        return LOCAL_STORE.visible(dimension, now);
    }
}
