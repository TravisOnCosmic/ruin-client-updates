package client.ashido.base.verify;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CosmicCooldownState {
    public static final class Row {
        public final String title;
        public final String detail;
        public final int color;
        private final long deadline;

        Row(String title, String detail, int color, long deadline) {
            this.title = title;
            this.detail = detail;
            this.color = color;
            this.deadline = deadline;
        }

        public long remainingMillis(long now) {
            return deadline == 0 ? -1 : Math.max(0, (deadline - now + 999999) / 1000000);
        }
    }

    private final Map<String, Row> timers = new LinkedHashMap<>();
    private final Map<String, Row> tooltips = new LinkedHashMap<>();
    private Row bar;

    public synchronized void accept(short id, JsonObject data) {
        if (id == 22) {
            long now = System.nanoTime();
            String name = text(data, "name");
            String key = text(data, "key");
            if (key.isEmpty()) key = name;
            String category = text(data, "category");
            if (key.isEmpty() || key.length() > 256 || name.length() > 256 || category.length() > 256) return;
            String identity = category + "\u0000" + key;
            long max = number(data, "max");
            boolean infinite = data.has("infinite") && data.get("infinite").getAsBoolean();
            if (max <= 0 && !infinite) {
                timers.remove(identity);
                return;
            }
            timers.values().removeIf(row -> row.remainingMillis(now) == 0);
            if (timers.size() >= 256 && !timers.containsKey(identity)) return;
            int color = (int) number(data, "color");
            long duration = Math.min(Long.MAX_VALUE / 2000000, Math.min(max, Math.max(1, number(data, "duration"))));
            timers.put(identity, new Row((name.isEmpty() ? key : name).replace('_', ' '),
                    "", color == 0 ? 0xFFFF55FF : color | 0xFF000000,
                    infinite ? 0 : now + duration * 1000000));
        } else if (id == 70) {
            String title = text(data, "title");
            String detail = text(data, "text");
            if (!title.isEmpty() && title.length() <= 256 && detail.length() <= 8192
                    && (tooltips.size() < 128 || tooltips.containsKey(title))) {
                tooltips.put(title, new Row(title, detail, 0xFFFFFFFF, 0));
            }
        } else if (id == 71) {
            tooltips.remove(text(data, "title"));
        } else if (id == 74) {
            String state = text(data, "barState");
            String title = text(data, "title");
            if ("OFF".equals(state)) {
                bar = null;
            } else if ("ON".equals(state) && title.length() <= 256) {
                long value = number(data, "value");
                long max = number(data, "max");
                String detail = max > number(data, "min") ? value + " / " + max : Long.toString(value);
                bar = new Row(title, detail, 0xFFFFFFFF, 0);
            }
        }
    }

    public synchronized List<Row> rows(long now) {
        timers.values().removeIf(row -> row.remainingMillis(now) == 0);
        List<Row> result = new ArrayList<>(timers.values());
        result.addAll(tooltips.values());
        if (bar != null) result.add(bar);
        return result;
    }

    public synchronized void clear() {
        timers.clear();
        tooltips.clear();
        bar = null;
    }

    private static String text(JsonObject data, String key) {
        return data.has(key) && data.get(key).isJsonPrimitive() ? data.get(key).getAsString() : "";
    }

    private static long number(JsonObject data, String key) {
        return data.has(key) && data.get(key).isJsonPrimitive() ? data.get(key).getAsLong() : 0;
    }
}
