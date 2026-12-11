package client.ashido.base.verify.crypto;

import javax.crypto.Cipher;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Client-side counterpart to the server's PacketSecurity.
 *
 * The server signs the session key with its RSA PRIVATE key. This class
 * holds the matching PUBLIC key and "decrypts" (really: verifies/recovers)
 * whatever the server signed. This is the same embedded public key found
 * in CCVerify's PacketSecurity.java on the server.
 */
public final class PacketSecurity {

    // Same Base64 X.509 public key the server embeds. This is public by
    // design (it's the counterpart to the server's private key), so it's
    // safe to ship inside the client.
    private static final String PUBLIC_KEY_B64 =
            "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA6cIRRHt6FT6ujZCMVdJiT72I08J4o+VjQqsW13LW14cgsJCc3mOh0D4WoXDgD4smcAOwYHmE8s7BdcTxwRZB+t/sB65MP186AKuZZuuzZ6rxBkrQpnKGliTXYuvyE0pz2fhI4b2lrefLxN8R9RoASM+utjV4o8H0qOeuhRUlNPKqslLc1xTy4rjbUQLkh+ZdXX1e5NYkFn72s7QlcSkBwXdRN7p3rDKTau/7YCz+mvnv1/dfINVhz2GKrgOsgyhVxdLTcDIpVZ/b6Lc+2G0OIgQaNCSwRtsPxKLronpoDFcvlVpI6ibHx6QzEBIw4MhiU0XhXRzuV+Df+lDl62MnTQIDAQAB";

    private static final PublicKey PUBLIC_KEY = loadPublicKey(PUBLIC_KEY_B64);

    private PacketSecurity() {
    }

    /** Recovers the raw session-key bytes from the signed blob the server sent. */
    public static byte[] unwrapSessionKey(byte[] signed) {
        try {
            if (signed == null || signed.length != 256) {
                throw new IllegalArgumentException("RSA session block must be 256 bytes");
            }
            Cipher cipher = Cipher.getInstance("RSA");
            cipher.init(Cipher.DECRYPT_MODE, PUBLIC_KEY);
            byte[] recovered = cipher.doFinal(signed);
            if (recovered.length != 16 && recovered.length != 24) {
                throw new IllegalArgumentException("Recovered session key must be 16 or 24 bytes");
            }
            return recovered;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to unwrap session key", e);
        }
    }

    /** Convenience overload taking the base64 form straight off the wire. */
    public static byte[] unwrapSessionKey(String base64Signed) {
        return unwrapSessionKey(Base64.getDecoder().decode(base64Signed));
    }

    private static PublicKey loadPublicKey(String base64) {
        try {
            byte[] encoded = Base64.getDecoder().decode(base64);
            X509EncodedKeySpec spec = new X509EncodedKeySpec(encoded);
            KeyFactory factory = KeyFactory.getInstance("RSA");
            return factory.generatePublic(spec);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
