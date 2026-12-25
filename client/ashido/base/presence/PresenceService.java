package client.ashido.base.presence;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.HttpsURLConnection;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import client.ashido.base.Client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** Write-only presence transport. All Minecraft state is read on the client thread. */
public final class PresenceService {
    private static final long HEARTBEAT_MS = 30000L;
    private static final File CONFIG = new File("Ruin/presence.properties");
    private static final ThreadPoolExecutor NETWORK = new ThreadPoolExecutor(1, 1, 0L,
            TimeUnit.MILLISECONDS, new ArrayBlockingQueue<Runnable>(1), r -> {
                Thread t = new Thread(r, "Ruin-presence");
                t.setDaemon(true);
                return t;
            }, new ThreadPoolExecutor.DiscardOldestPolicy());
    private static volatile String sessionId = UUID.randomUUID().toString();
    private static volatile boolean enabled;
    private static volatile String endpoint, credential;
    private static String enrollmentKey, lastState, lastIgn;
    private static volatile String clientId;
    private static volatile long lastSent;
    private static long sessionStarted;

    private PresenceService() {}

    public static void enable() {
        if (enabled) return;
        Properties p = new Properties();
        Properties bundled = new Properties();
        try (InputStream in = PresenceService.class.getResourceAsStream("/defaults/presence.properties")) {
            if (in != null) bundled.load(in);
        } catch (IOException ignored) { }
        if (CONFIG.isFile()) {
            try (FileInputStream in = new FileInputStream(CONFIG)) { p.load(in); }
            catch (IOException ignored) { /* Bundled defaults can still activate reporting. */ }
        }
        String id = p.getProperty("clientId", "").trim();
        if (!validId(id)) {
            id = UUID.randomUUID().toString();
            p.setProperty("clientId", id);
            File parent = CONFIG.getParentFile();
            if (!parent.isDirectory() && !parent.mkdirs()) return;
            try (FileOutputStream out = new FileOutputStream(CONFIG)) {
                p.store(out, "Ruin installation identity and write-only presence credential.");
            } catch (IOException ignored) { return; }
        }
        String url = fallback(p.getProperty("endpoint"), bundled.getProperty("endpoint"));
        String token = p.getProperty("credential", "").trim();
        String key = fallback(p.getProperty("enrollmentKey"), bundled.getProperty("enrollmentKey"));
        if (!url.isEmpty() && isHttps(url)) {
            clientId = id;
            endpoint = url.replaceAll("/+$", "");
            credential = validCredential(token) ? token : null;
            enrollmentKey = validCredential(key) ? key : null;
            lastState = null;
            lastIgn = null;
            lastSent = 0;
            enabled = true;
        }
    }

    public static void disable() {
        enabled = false;
        NETWORK.getQueue().clear();
        // A previously submitted request may finish; its result cannot restart reporting.
        endpoint = credential = clientId = lastState = lastIgn = enrollmentKey = null;
        sessionStarted = lastSent = 0;
    }

    /** Called on the game thread at most once per second. */
    public static void tick(Minecraft mc) {
        if (!enabled || endpoint == null || mc.getSession() == null) return;
        long now = System.currentTimeMillis();
        if (credential == null) {
            if (now - lastSent >= HEARTBEAT_MS) {
                lastSent = now;
                final String target = endpoint, key = enrollmentKey, id = clientId;
                NETWORK.execute(() -> enroll(target, key, id));
            }
            return;
        }
        ServerData data = mc.getCurrentServerData();
        String ign = mc.theWorld != null && data != null && mc.thePlayer != null
                ? mc.thePlayer.getGameProfile().getName() : mc.getSession().getUsername();
        if (ign == null || !ign.matches("[A-Za-z0-9_]{1,16}")) return;
        String state = mc.theWorld == null ? "menu" : data == null ? "singleplayer" : "multiplayer";
        String server = "multiplayer".equals(state) ? data.serverIP : null;
        if (server != null && server.length() > 255) return;
        String key = state + ":" + (server == null ? "" : server);
        boolean changed = !key.equals(lastState) || !ign.equals(lastIgn);
        if (!changed && now - lastSent < HEARTBEAT_MS) return;
        if (!key.equals(lastState)) sessionStarted = now;
        lastState = key;
        lastIgn = ign;
        lastSent = now;
        JsonObject body = new JsonObject();
        body.addProperty("clientId", clientId);
        body.addProperty("sessionId", sessionId);
        body.addProperty("ign", ign);
        body.addProperty("state", state);
        if (server == null) body.add("server", null); else body.addProperty("server", server);
        body.addProperty("clientVersion", Client.NAME + "-" + Client.BUILD);
        body.addProperty("sessionStartedAt", new Date(sessionStarted).toInstant().toString());
        final String target = endpoint + "/api/v1/heartbeat", token = credential, payload = body.toString();
        NETWORK.execute(() -> post(target, token, payload));
    }

    /** The server has accepted a join; report its player profile without waiting for the next heartbeat. */
    public static void onServerJoin(Minecraft mc) {
        sessionId = UUID.randomUUID().toString();
        lastSent = 0;
        tick(mc);
    }

    private static boolean isHttps(String value) {
        try { return "https".equalsIgnoreCase(new URL(value).getProtocol()); }
        catch (Exception ignored) { return false; }
    }

    private static boolean validCredential(String value) {
        return value != null && value.length() >= 32 && value.length() <= 128
                && value.matches("[A-Za-z0-9_-]+");
    }

    private static boolean validId(String value) {
        try { return UUID.fromString(value).toString().equalsIgnoreCase(value); }
        catch (Exception ignored) { return false; }
    }

    private static String fallback(String local, String bundled) {
        return local != null && !local.trim().isEmpty() ? local.trim()
                : bundled == null ? "" : bundled.trim();
    }

    private static void post(String target, String token, String payload) {
        if (!enabled) return;
        HttpsURLConnection connection = null;
        try {
            connection = (HttpsURLConnection) new URL(target).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Authorization", "Bearer " + token);
            byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream out = connection.getOutputStream()) { out.write(bytes); }
            connection.getResponseCode();
        } catch (IOException ignored) {
            // Presence must never affect gameplay or leak credentials to logs.
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static void enroll(String target, String key, String id) {
        if (!enabled) return;
        JsonObject request = new JsonObject();
        request.addProperty("clientId", id);
        HttpsURLConnection connection = null;
        try {
            connection = (HttpsURLConnection) new URL(target + "/api/v1/enroll").openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            if (key != null) connection.setRequestProperty("Authorization", "Bearer " + key);
            byte[] bytes = request.toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream out = connection.getOutputStream()) { out.write(bytes); }
            int status = connection.getResponseCode();
            if (status == 409 && enabled) {
                // A copied installation file without its credential needs a new identity.
                rotateClientId();
                return;
            }
            if (status != 201 || !enabled) return;
            JsonObject reply;
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream response = new ByteArrayOutputStream();
                byte[] buffer = new byte[128];
                int count;
                while ((count = in.read(buffer)) != -1) {
                    if (response.size() + count > 512) return;
                    response.write(buffer, 0, count);
                }
                reply = new JsonParser().parse(new String(response.toByteArray(), StandardCharsets.UTF_8)).getAsJsonObject();
            }
            String token = reply.get("credential").getAsString();
            if (!validCredential(token) || !enabled) return;
            Properties p = new Properties();
            try (FileInputStream in = new FileInputStream(CONFIG)) { p.load(in); }
            p.setProperty("credential", token);
            try (FileOutputStream out = new FileOutputStream(CONFIG)) {
                p.store(out, "Ruin presence enrollment");
            }
            credential = token;
            lastSent = 0;
        } catch (Exception ignored) {
            // Enrollment retries later. Never log the enrollment key or credential.
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static void rotateClientId() {
        try {
            Properties p = new Properties();
            try (FileInputStream in = new FileInputStream(CONFIG)) { p.load(in); }
            String next = UUID.randomUUID().toString();
            p.setProperty("clientId", next);
            p.remove("credential");
            try (FileOutputStream out = new FileOutputStream(CONFIG)) {
                p.store(out, "Ruin installation identity and write-only presence credential.");
            }
            clientId = next;
            lastSent = 0;
        } catch (IOException ignored) { }
    }
}
