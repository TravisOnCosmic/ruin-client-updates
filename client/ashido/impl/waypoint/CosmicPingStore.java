package client.ashido.impl.waypoint;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import client.ashido.base.verify.packet.impl.PingAlliesPacket;
import client.ashido.base.verify.packet.impl.ServerPingAlliesPacket;

/** Ephemeral, connection-scoped Cosmic ally/faction pings (not saved user waypoints). */
public final class CosmicPingStore {
    public static final long TTL_MILLIS = 30000L;
    public static final int MAX_ENTRIES = 64;
    private final LinkedHashMap<String, Ping> pings = new LinkedHashMap<String, Ping>();

    public synchronized boolean accept(ServerPingAlliesPacket packet, long nowMillis) {
        if (packet == null || packet.getName() == null
                || !packet.getName().matches("[A-Za-z0-9_]{1,16}")
                || !PingAlliesPacket.valid(packet.getX(), packet.getY(), packet.getZ())) {
            return false;
        }
        expire(nowMillis);
        String key = packet.getName().toLowerCase(Locale.ROOT);
        pings.remove(key);
        while (pings.size() >= MAX_ENTRIES) {
            Iterator<String> iterator = pings.keySet().iterator();
            if (!iterator.hasNext()) break;
            iterator.next();
            iterator.remove();
        }
        pings.put(key, new Ping(packet.getName(), packet.getX(), packet.getY(),
                packet.getZ(), packet.getDimension(), packet.isAllies(), nowMillis));
        return true;
    }

    public synchronized List<Ping> visible(int dimension, long nowMillis) {
        expire(nowMillis);
        List<Ping> result = new ArrayList<Ping>();
        for (Ping ping : pings.values()) {
            if (ping.dimension == dimension) result.add(ping);
        }
        return result;
    }

    public synchronized void clear() { pings.clear(); }
    public synchronized int size() { return pings.size(); }

    private void expire(long nowMillis) {
        Iterator<Map.Entry<String, Ping>> iter = pings.entrySet().iterator();
        while (iter.hasNext()) {
            Ping ping = iter.next().getValue();
            if (nowMillis - ping.receivedAt >= TTL_MILLIS || nowMillis < ping.receivedAt) {
                iter.remove();
            }
        }
    }

    public static final class Ping {
        public final String sender;
        public final double x;
        public final double y;
        public final double z;
        public final int dimension;
        public final boolean allies;
        public final long receivedAt;

        private Ping(String sender, double x, double y, double z, int dimension,
                     boolean allies, long receivedAt) {
            this.sender = sender;
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimension = dimension;
            this.allies = allies;
            this.receivedAt = receivedAt;
        }
        public int color() { return allies ? 0xFFFF0000 : 0xFFFFFFFF; }
    }
}
