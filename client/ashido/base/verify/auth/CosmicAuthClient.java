package client.ashido.base.verify.auth;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;

import net.minecraft.util.Session;

/**
 * Implements the HTTP authentication performed before Cosmic packet 7.
 *
 * <p>The SHA-512 value produced locally is only the Mojang-token hash. The
 * client does not possess Cosmic's HMAC secret and never calls
 * {@code javax.crypto.Mac}. Cosmic's HTTP service adds the opaque 128-hex
 * {@code hmac} field; this class validates its shape and packet 7 forwards the
 * complete response unchanged for the Minecraft server to verify.</p>
 */
public final class CosmicAuthClient {
    public static final String VERSION = "be2cb870c03e7e73c82701735a24c85b";

    private static final String URL_PREFIX = "https://cosmicreborn.com/authentication.php?r=";
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/66.0.3359.139 Safari/537.36";
    private static final int TIMEOUT_MILLIS = 60000;

    private static final Pattern NAME = Pattern.compile("^[0-9a-zA-Z_]{1,16}$");
    private static final Pattern HEX_32 = Pattern.compile("^[0-9a-f]{32}$");
    private static final Pattern HEX_128 = Pattern.compile("^[0-9a-f]{128}$");

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final ConcurrentMap<String, CachedResponse> CACHE = new ConcurrentHashMap<String, CachedResponse>();

    /** Authenticate the current Minecraft session, reusing the current client's UUID cache semantics. */
    public AuthResponse authenticate(Session session) throws IOException {
        if (session == null) {
            throw new IOException("Minecraft session is unavailable");
        }

        String uuid = normalizeUuid(session.getUUID());
        String token = session.getToken();
        if (token == null || token.length() == 0 || "0".equals(token)) {
            throw new IOException("An authenticated Mojang session is required");
        }
        String mojangTokenHash = hashMojangToken(uuid, token);

        CachedResponse cached = CACHE.get(uuid);
        if (cached != null
                && cached.matches(session.getUsername(), uuid, mojangTokenHash)
                && cached.hasAtLeastFiveNanosecondsRemaining()) {
            return cached.response;
        }
        if (cached != null) {
            CACHE.remove(uuid, cached);
        }

        AuthRequest request = new AuthRequest(
                session.getUsername(),
                uuid,
                mojangTokenHash,
                VERSION,
                System.currentTimeMillis(),
                RANDOM.nextLong());

        byte[] body = GSON.toJson(request).getBytes(StandardCharsets.UTF_8);
        long requestStartNanos = System.nanoTime();
        HttpURLConnection connection = null;

        try {
            connection = (HttpURLConnection)new URL(URL_PREFIX + Double.toString(Math.random())).openConnection();
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
            connection.setInstanceFollowRedirects(false);
            connection.setAllowUserInteraction(false);
            connection.setUseCaches(false);
            connection.setDoInput(true);
            connection.setDoOutput(true);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Host", "auth.cosmicclient.com");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Cache-Control", "max-age=0");
            connection.setRequestProperty("Connection", "close");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Accept-Language", "en-US,en;q=0.8");
            connection.setRequestProperty("Content-Length", Integer.toString(body.length));
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setFixedLengthStreamingMode(body.length);

            OutputStream output = connection.getOutputStream();
            try {
                output.write(body);
            } finally {
                output.close();
            }

            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("Cosmic authentication returned a non-200 status");
            }

            String contentType = connection.getContentType();
            if (contentType == null
                    || !"application/json".equalsIgnoreCase(contentType.split(";", 2)[0].trim())) {
                throw new IOException("Cosmic authentication returned a non-JSON response");
            }

            Charset charset = responseCharset(contentType);
            String responseJson = readResponse(connection.getInputStream(), charset);
            AuthResponse response;
            try {
                response = GSON.fromJson(responseJson, AuthResponse.class);
            } catch (JsonParseException exception) {
                throw new IOException("Cosmic authentication returned invalid JSON", exception);
            }

            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - requestStartNanos);
            validate(request, response, elapsedMillis);
            CACHE.put(uuid, new CachedResponse(response, requestStartNanos));
            return response;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** Gson preserves the response DTO's declaration order used by packet 7. */
    public String serialize(AuthResponse response) {
        return GSON.toJson(response);
    }

    private static void validate(AuthRequest request, AuthResponse response, long elapsedMillis) throws IOException {
        if (response == null) {
            throw new IOException("Cosmic authentication response was empty");
        }
        if (!Objects.equals(request.name, response.name)
                || !Objects.equals(request.uuid, response.uuid)
                || !Objects.equals(request.mojangTokenHash, response.mojangTokenHash)
                || !Objects.equals(request.version, response.version)
                || !Objects.equals(request.clientTime, response.clientTime)
                || !Objects.equals(request.clientRandom, response.clientRandom)) {
            throw new IOException("Cosmic authentication response did not echo the request");
        }
        if (!matches(NAME, response.name)
                || !matches(HEX_32, response.uuid)
                || !matches(HEX_128, response.mojangTokenHash)
                || !matches(HEX_32, response.version)
                || !matches(HEX_128, response.hmac)) {
            throw new IOException("Cosmic authentication response failed validation");
        }
        if (response.clientTime == null || response.clientTime.longValue() <= 0L
                || response.clientRandom == null
                || response.serverTime == null || response.serverTime.longValue() <= 0L
                || response.serverRandom == null
                || response.lifespan == null || response.lifespan.longValue() <= 0L) {
            throw new IOException("Cosmic authentication response has invalid numeric fields");
        }
        if (response.lifespan.longValue() - elapsedMillis < 0L) {
            throw new IOException("Cosmic authentication response expired in transit");
        }
    }

    private static boolean matches(Pattern pattern, String value) {
        return value != null && pattern.matcher(value).matches();
    }

    private static String normalizeUuid(String uuid) throws IOException {
        if (uuid == null) {
            throw new IOException("Minecraft UUID is unavailable");
        }
        String normalized = uuid.replace("-", "").toLowerCase(Locale.ROOT);
        if (!HEX_32.matcher(normalized).matches()) {
            throw new IOException("Minecraft UUID is invalid");
        }
        return normalized;
    }

    private static String hashMojangToken(String uuid, String token) throws IOException {
        byte[] serialized = GSON.toJson(new MojangToken(uuid, token)).getBytes(StandardCharsets.UTF_8);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-512").digest(serialized);
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                hex.append(Character.forDigit(value >>> 4 & 15, 16));
                hex.append(Character.forDigit(value & 15, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IOException("SHA-512 is unavailable", exception);
        }
    }

    private static Charset responseCharset(String contentType) throws IOException {
        String[] parameters = contentType.split(";");
        for (int i = 1; i < parameters.length; ++i) {
            String parameter = parameters[i].trim();
            if (parameter.toLowerCase(Locale.ROOT).startsWith("charset=")) {
                String name = parameter.substring("charset=".length()).trim();
                if (name.length() >= 2 && name.startsWith("\"") && name.endsWith("\"")) {
                    name = name.substring(1, name.length() - 1);
                }
                try {
                    return Charset.forName(name);
                } catch (RuntimeException exception) {
                    throw new IOException("Cosmic authentication returned an invalid charset", exception);
                }
            }
        }
        return StandardCharsets.UTF_8;
    }

    private static String readResponse(InputStream input, Charset charset) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, charset));
        try {
            StringBuilder result = new StringBuilder();
            char[] buffer = new char[2048];
            int count;
            while ((count = reader.read(buffer)) != -1) {
                result.append(buffer, 0, count);
            }
            return result.toString();
        } finally {
            reader.close();
        }
    }

    private static final class MojangToken {
        @SerializedName("uuid")
        private final String uuid;
        @SerializedName("mojang_token")
        private final String mojangToken;

        private MojangToken(String uuid, String mojangToken) {
            this.uuid = uuid;
            this.mojangToken = mojangToken;
        }
    }

    private static final class AuthRequest {
        @SerializedName("name")
        private final String name;
        @SerializedName("uuid")
        private final String uuid;
        @SerializedName("mojang_token_hash")
        private final String mojangTokenHash;
        @SerializedName("version")
        private final String version;
        @SerializedName("client_time")
        private final Long clientTime;
        @SerializedName("client_random")
        private final Long clientRandom;

        private AuthRequest(String name, String uuid, String mojangTokenHash, String version,
                            long clientTime, long clientRandom) {
            this.name = name;
            this.uuid = uuid;
            this.mojangTokenHash = mojangTokenHash;
            this.version = version;
            this.clientTime = clientTime;
            this.clientRandom = clientRandom;
        }
    }

    public static final class AuthResponse {
        @SerializedName("name")
        private String name;
        @SerializedName("uuid")
        private String uuid;
        @SerializedName("mojang_token_hash")
        private String mojangTokenHash;
        @SerializedName("version")
        private String version;
        @SerializedName("client_time")
        private Long clientTime;
        @SerializedName("client_random")
        private Long clientRandom;
        @SerializedName("server_time")
        private Long serverTime;
        @SerializedName("server_random")
        private Long serverRandom;
        @SerializedName("lifespan")
        private Long lifespan;
        @SerializedName("hmac")
        private String hmac;
    }

    private static final class CachedResponse {
        private final AuthResponse response;
        private final long requestStartNanos;

        private CachedResponse(AuthResponse response, long requestStartNanos) {
            this.response = response;
            this.requestStartNanos = requestStartNanos;
        }

        private boolean matches(String name, String uuid, String mojangTokenHash) {
            return Objects.equals(response.name, name)
                    && Objects.equals(response.uuid, uuid)
                    && Objects.equals(response.mojangTokenHash, mojangTokenHash);
        }

        private boolean hasAtLeastFiveNanosecondsRemaining() {
            long age = System.nanoTime() - requestStartNanos;
            long lifetime = TimeUnit.MILLISECONDS.toNanos(response.lifespan.longValue());
            // This deliberately mirrors the current client's unit bug: its caller
            // supplies five seconds, but the cache compares the numeric 5 as nanos.
            return lifetime - age >= 5L;
        }
    }
}
