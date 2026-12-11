package client.ashido.base.verify;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import com.google.gson.JsonObject;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/** Server-confirmed Combat Text from Cosmic packet 49. */
public final class CosmicHitsplatState {
    public static final class Hit {
        public final int entityId;
        public final Entity entity;
        public final String text;
        public final boolean health;
        public final double x, y, z, offsetX, offsetY, offsetZ;
        public final long received;

        private Hit(int entityId, Entity entity, String text, boolean health,
                double x, double y, double z, double height, long received, Random random) {
            this.entityId = entityId;
            this.entity = entity;
            this.text = text;
            this.health = health;
            this.received = received;
            this.offsetX = jitter(random);
            this.offsetY = jitter(random);
            this.offsetZ = jitter(random);
            this.x = x + offsetX;
            this.y = y + height / 2.0D + offsetY;
            this.z = z + offsetZ;
        }
    }

    private final Deque<Hit> entries = new ArrayDeque<Hit>();
    private final Random random = new Random();

    public synchronized void clear() { entries.clear(); }

    public synchronized boolean accept(JsonObject packet, long now, World world) {
        if (world == null) return false;
        try {
            JsonObject data = packet.getAsJsonObject("hitsplat");
            if (data == null) return false;
            String text = data.get("text").getAsString();
            String type = data.get("type").getAsString();
            if (text.isEmpty() || text.length() > 256 || text.indexOf('\n') >= 0
                    || text.indexOf('\r') >= 0 || type.isEmpty() || type.length() > 64) return false;
            int entityId = data.get("entityId").getAsInt();
            Entity entity = entityId == 0 ? null : world.getEntityByID(entityId);
            if (entityId != 0 && entity == null) return false;
            double x = entity == null ? data.get("x").getAsDouble() : entity.posX;
            double y = entity == null ? data.get("y").getAsDouble() : entity.posY;
            double z = entity == null ? data.get("z").getAsDouble() : entity.posZ;
            double height = entity == null ? 0.0D : entity.height;
            if (!coordinate(x) || !coordinate(y) || !coordinate(z)
                    || !Double.isFinite(height) || height < 0.0D || height > 100.0D) return false;
            active(now, 3000L);
            if (entries.size() >= 256) entries.removeFirst();
            entries.addLast(new Hit(entityId, entity, text,
                    "HEALTH".equals(type) || "PRISONS_HEALTH".equals(type),
                    x, y, z, height, now, random));
            return true;
        } catch (RuntimeException malformed) {
            return false;
        }
    }

    public synchronized List<Hit> active(long now, long lifetimeMillis) {
        long lifetime = Math.max(100L, Math.min(3000L, lifetimeMillis)) * 1000000L;
        Iterator<Hit> iterator = entries.iterator();
        while (iterator.hasNext()) if (now - iterator.next().received > lifetime) iterator.remove();
        return new ArrayList<Hit>(entries);
    }

    private static double jitter(Random random) {
        return (random.nextBoolean() ? 1.0D : -1.0D) * random.nextDouble() * 0.5D;
    }

    private static boolean coordinate(double value) {
        return Double.isFinite(value) && Math.abs(value) <= 32000000.0D;
    }
}
