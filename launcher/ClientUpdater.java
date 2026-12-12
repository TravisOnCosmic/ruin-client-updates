import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Properties;
import java.util.zip.ZipFile;
import javax.net.ssl.HttpsURLConnection;

/** Downloads verified, versioned client JARs without replacing an in-use JAR. */
public final class ClientUpdater {
    private static final long MAX_JAR_BYTES = 100L * 1024L * 1024L;
    private static final int MAX_MANIFEST_BYTES = 16 * 1024;
    private static final String ACTIVE_FILE = "active-client.properties";

    private ClientUpdater() { }

    public static final class Result {
        public final Path client;
        public final String message;

        private Result(Path client, String message) {
            this.client = client;
            this.message = message;
        }
    }

    public static Result update(Path app) throws IOException {
        Path config = app.resolve("update-url.txt");
        if (!Files.isRegularFile(config))
            return new Result(cachedClient(app), "Updates are not configured.");
        String manifestUrl = new String(Files.readAllBytes(config), "UTF-8").trim();
        if (manifestUrl.isEmpty())
            return new Result(cachedClient(app), "Updates are not configured.");

        URL manifest = https(manifestUrl);
        Properties release = new Properties();
        try (InputStream input = open(manifest)) {
            byte[] bytes = readLimited(input, MAX_MANIFEST_BYTES);
            release.load(new java.io.ByteArrayInputStream(bytes));
        }
        String version = release.getProperty("version", "").trim();
        String wantedHash = release.getProperty("sha256", "").trim().toLowerCase(Locale.ROOT);
        if (!version.matches("[A-Za-z0-9._-]{1,64}") || !wantedHash.matches("[0-9a-f]{64}"))
            throw new IOException("The update manifest has an invalid version or SHA-256 hash.");
        Path client = app.resolve("RuinClient.jar");
        Path versioned = app.resolve("RuinClient-" + wantedHash + ".jar");
        if (matches(versioned, wantedHash)) {
            remember(app, versioned, wantedHash);
            return new Result(versioned, "Client is current (" + version + ").");
        }
        if (matches(client, wantedHash)) {
            remember(app, client, wantedHash);
            return new Result(client, "Client is current (" + version + ").");
        }

        String jarUrl = release.getProperty("jar", "RuinClient.jar").trim();
        URL download = https(new URL(manifest, jarUrl).toExternalForm());
        Path temporary = Files.createTempFile(app, "RuinClient-update-", ".jar");
        try {
            try (InputStream input = open(download);
                 java.io.OutputStream output = Files.newOutputStream(temporary)) {
                byte[] buffer = new byte[64 * 1024];
                long total = 0;
                int count;
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > MAX_JAR_BYTES) throw new IOException("The client update is too large.");
                    output.write(buffer, 0, count);
                }
            }
            if (!matches(temporary, wantedHash))
                throw new IOException("The downloaded client failed its integrity check.");
            try {
                Files.move(temporary, versioned, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, versioned, StandardCopyOption.REPLACE_EXISTING);
            }
            remember(app, versioned, wantedHash);
            return new Result(versioned, "Updated client to " + version + ".");
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Verified last download for offline launches; otherwise use the bundled JAR. */
    public static Path cachedClient(Path app) {
        Path bundled = app.resolve("RuinClient.jar");
        Path active = app.resolve(ACTIVE_FILE);
        if (!Files.isRegularFile(active)) return bundled;
        Properties saved = new Properties();
        try (InputStream input = Files.newInputStream(active)) {
            saved.load(input);
            String name = saved.getProperty("jar", "");
            String hash = saved.getProperty("sha256", "").toLowerCase(Locale.ROOT);
            if ((name.equals("RuinClient.jar") || name.matches("RuinClient-[0-9a-f]{64}\\.jar"))
                    && hash.matches("[0-9a-f]{64}")) {
                Path candidate = app.resolve(name);
                if (matches(candidate, hash)) return candidate;
            }
        } catch (IOException ignored) { }
        return bundled;
    }

    private static void remember(Path app, Path client, String hash) throws IOException {
        Properties saved = new Properties();
        saved.setProperty("jar", client.getFileName().toString());
        saved.setProperty("sha256", hash);
        Path temporary = Files.createTempFile(app, "RuinClient-active-", ".tmp");
        try {
            try (java.io.OutputStream output = Files.newOutputStream(temporary)) {
                saved.store(output, "Verified Ruin client");
            }
            try {
                Files.move(temporary, app.resolve(ACTIVE_FILE), StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, app.resolve(ACTIVE_FILE), StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static boolean matches(Path candidate, String hash) throws IOException {
        if (!Files.isRegularFile(candidate) || !hash.equals(sha256(candidate))) return false;
        try (ZipFile jar = new ZipFile(candidate.toFile())) {
            return jar.getEntry("Start.class") != null
                    && jar.getEntry("net/minecraft/client/main/Main.class") != null;
        }
    }

    private static URL https(String value) throws IOException {
        URL url = new URL(value);
        if (!"https".equalsIgnoreCase(url.getProtocol()) || url.getUserInfo() != null)
            throw new IOException("Updates require an HTTPS URL without credentials.");
        return url;
    }

    private static InputStream open(URL url) throws IOException {
        HttpsURLConnection connection = (HttpsURLConnection) url.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(20000);
        connection.setRequestProperty("User-Agent", "RuinClientLauncher/1.0");
        int status = connection.getResponseCode();
        if (status != 200) {
            connection.disconnect();
            throw new IOException("Update server returned HTTP " + status + ".");
        }
        return connection.getInputStream();
    }

    private static byte[] readLimited(InputStream input, int limit) throws IOException {
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) != -1) {
            if (output.size() + count > limit) throw new IOException("Update manifest is too large.");
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }

    private static String sha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = Files.newInputStream(file)) {
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
            }
            StringBuilder hex = new StringBuilder(64);
            for (byte b : digest.digest()) hex.append(String.format("%02x", b & 0xff));
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IOException("SHA-256 is unavailable.", impossible);
        }
    }
}
