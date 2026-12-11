package client.ashido.base.utilities.Micro;


import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
/**
 * Usage Examples
 * 
 * 1. GET Request with JSON response: Java
 * 
 * // Define a simple class for response class User { String name; int id; }
 * 
 * // Use the Type User u = Http.get("https://api.example.com/users/1")
 * .useDefaultAgent() .sendJson(User.class);
 * 
 * 2. POST Request with Body: Java
 * 
 * Map<String, String> payload = Map.of("username", "steve", "password", "123");
 * 
 * String response = Http.post("https://api.example.com/login")
 * .bodyJson(payload) .sendString();
 * 
 * 3. Async Request (Non-blocking): Java
 * 
 * Http.get("https://google.com") .sendAsync() .thenAccept(body ->
 * System.out.println("Downloaded Google!"));
 */

/**
 * A robust, fluent HTTP utility wrapper around java.net.http.HttpClient.
 * <p>
 * Supports:
 * <ul>
 * <li>HTTP/1.1 and HTTP/2</li>
 * <li>HTTPS (TLS 1.2/1.3)</li>
 * <li>Synchronous and Asynchronous requests</li>
 * <li>JSON serialization/deserialization via Gson</li>
 * <li>Fluent Builder API</li>
 * </ul>
 * * Note: HTTP/3 is not supported by the standard Java HttpClient as of Java 21.
 */
public class Http {

    // Global client: Follows redirects, 15s connect timeout, defaults to HTTP/2
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .version(Version.HTTP_2) 
            .followRedirects(Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DEFAULT_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/107.0.0.0 Safari/537.36";

    // --- Static Entry Points ---

    /**
     * Starts a GET request.
     * @param url The target URL.
     * @return A fluent Request builder.
     */
    public static Request get(String url) {
        return new Request("GET", url);
    }

    /**
     * Starts a POST request.
     * @param url The target URL.
     * @return A fluent Request builder.
     */
    public static Request post(String url) {
        return new Request("POST", url);
    }

    /**
     * Starts a PUT request.
     * @param url The target URL.
     * @return A fluent Request builder.
     */
    public static Request put(String url) {
        return new Request("PUT", url);
    }

    /**
     * Starts a DELETE request.
     * @param url The target URL.
     * @return A fluent Request builder.
     */
    public static Request delete(String url) {
        return new Request("DELETE", url);
    }

    /**
     * Starts a PATCH request.
     * @param url The target URL.
     * @return A fluent Request builder.
     */
    public static Request patch(String url) {
        return new Request("PATCH", url);
    }

    // --- Request Builder ---

    public static class Request {
        private final HttpRequest.Builder builder;
        private final String method;
        
        // Default to global client, but allow per-request overrides (like SSLContext)
        private HttpClient client = CLIENT; 

        public Request(String method, String url) {
            this.method = method;
            this.builder = HttpRequest.newBuilder().uri(URI.create(url));
            
            // Default behavior for methods that typically have bodies
            if (!method.equals("GET") && !method.equals("DELETE")) {
                this.builder.method(method, BodyPublishers.noBody());
            }
        }

        // --- Configuration Methods ---

        /**
         * Forces the request to use HTTP/1.1.
         * Useful for legacy servers that choke on HTTP/2 upgrades.
         */
        public Request http1() {
            builder.version(Version.HTTP_1_1);
            return this;
        }

        /**
         * Requests the use of HTTP/2.
         * Note: The client attempts upgrade by default, but this makes the intent explicit.
         */
        public Request http2() {
            builder.version(Version.HTTP_2);
            return this;
        }

        /**
         * Sets a custom timeout for this specific request.
         * @param duration The timeout duration.
         */
        public Request timeout(Duration duration) {
            builder.timeout(duration);
            return this;
        }

        /**
         * Sets the User-Agent header.
         * @param agent The user agent string.
         */
        public Request userAgent(String agent) {
            return header("User-Agent", agent);
        }

        /**
         * Sets a generic modern browser User-Agent to avoid bot detection.
         */
        public Request useDefaultAgent() {
            return header("User-Agent", DEFAULT_AGENT);
        }

        /**
         * Adds a Bearer token for Authorization.
         * @param token The raw token string.
         */
        public Request bearer(String token) {
            return header("Authorization", "Bearer " + token);
        }

        /**
         * Adds a single header.
         */
        public Request header(String key, String value) {
            builder.header(key, value);
            return this;
        }

        
        /**
         * Adds multiple headers from a map.
         */
        public Request headers(Map<String, String> headers) {
            headers.forEach(builder::header);
            return this;
        }

        /**
         * Advanced: Use a custom SSLContext (e.g., for ignoring self-signed certs).
         * Note: This builds a NEW HttpClient for this request, so it is more expensive.
         */
        public Request unsafeSSL() {
            try {
                // Create a trust manager that does not validate certificate chains
                TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        public X509Certificate[] getAcceptedIssuers() { return null; }
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                    }
                };

                SSLContext sc = SSLContext.getInstance("SSL");
                sc.init(null, trustAllCerts, new SecureRandom());

                // Create a generic client that uses this context
                this.client = HttpClient.newBuilder()
                    .sslContext(sc)
                    .version(Version.HTTP_1_1) // Often safer to drop to 1.1 for unsafe/debug connections
                    .build();
                
            } catch (NoSuchAlgorithmException | KeyManagementException e) {
                throw new RuntimeException("Failed to initialize Unsafe SSL", e);
            }
            return this;
        }

        // --- Body Handlers ---

        /**
         * Sets the body as a simple String (UTF-8).
         * Sets Content-Type to text/plain.
         */
        public Request bodyString(String content) {
            builder.header("Content-Type", "text/plain; charset=utf-8");
            builder.method(method, BodyPublishers.ofString(content, StandardCharsets.UTF_8));
            return this;
        }

        /**
         * Sets the body as URL-Encoded Form Data.
         * Sets Content-Type to application/x-www-form-urlencoded.
         */
        public Request bodyForm(String formData) {
            builder.header("Content-Type", "application/x-www-form-urlencoded");
            builder.method(method, BodyPublishers.ofString(formData));
            return this;
        }

        /**
         * Serializes an Object to JSON and sets it as the body.
         * Sets Content-Type to application/json.
         */
        public Request bodyJson(Object object) {
            builder.header("Content-Type", "application/json");
            builder.method(method, BodyPublishers.ofString(GSON.toJson(object)));
            return this;
        }

        /**
         * Sets a raw JSON string as the body.
         * Sets Content-Type to application/json.
         */
        public Request bodyJson(String jsonString) {
            builder.header("Content-Type", "application/json");
            builder.method(method, BodyPublishers.ofString(jsonString));
            return this;
        }

        // --- Sending (Synchronous) ---

        /**
         * Sends the request and returns the response body as a String.
         * @return The response body.
         * @throws RuntimeException if the connection fails (wraps IOException).
         */
        public String sendString() {
            HttpResponse<String> res = sendRaw(HttpResponse.BodyHandlers.ofString());
            // Optional debug log
            // System.out.println("Status: " + res.statusCode());
            return res.body();
        }

        /**
         * Sends the request and parses the JSON response into the specified Class.
         * @return The parsed object, or null if the status code was not 2xx.
         */
        public <T> T sendJson(Class<T> classOfT) {
            return parseJson(classOfT);
        }
        
        /**
         * Sends the request and parses the JSON response into the specified Type.
         * Useful for generics like List&lt;String&gt;.
         * @return The parsed object, or null if the status code was not 2xx.
         */
        public <T> T sendJson(Type typeOfT) {
             return parseJson(typeOfT);
        }

        private <T> T parseJson(Type type) {
            HttpResponse<InputStream> res = sendRaw(HttpResponse.BodyHandlers.ofInputStream());

            if (res.statusCode() < 200 || res.statusCode() >= 300) {
                // You might want to log the error body here for debugging
                return null;
            }

            try (InputStreamReader reader = new InputStreamReader(res.body(), StandardCharsets.UTF_8)) {
                return GSON.fromJson(reader, type);
            } catch (IOException e) {
                throw new RuntimeException("Failed to read response stream", e);
            }
        }

        /**
         * Internal method to perform the synchronous send.
         */
        private <T> HttpResponse<T> sendRaw(HttpResponse.BodyHandler<T> handler) {
            try {
                return client.send(builder.build(), handler);
            } catch (IOException | InterruptedException e) {
                throw new RuntimeException("HTTP Request failed", e);
            }
        }

        // --- Sending (Asynchronous) ---

        /**
         * Sends the request asynchronously.
         * @return A CompletableFuture containing the response body as a String.
         */
        public CompletableFuture<String> sendAsync() {
            return client.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofString())
                    .thenApply(HttpResponse::body);
        }
        
        /**
         * Sends the request asynchronously and deserializes the JSON response.
         * @return A CompletableFuture containing the parsed object.
         */
        public <T> CompletableFuture<T> sendJsonAsync(Class<T> classOfT) {
            return client.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> {
                    if (res.statusCode() < 200 || res.statusCode() >= 300) return null;
                    return GSON.fromJson(res.body(), classOfT);
                });
        }
    }
}