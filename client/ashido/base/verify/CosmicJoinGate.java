package client.ashido.base.verify;

/**
 * Joins the two independent prerequisites for an active Cosmic channel.
 * Packet 33 is server-driven and commonly arrives before the HTTP request that
 * returns packet 7's HMAC, so neither event is allowed to stand in for the
 * other.
 */
final class CosmicJoinGate {
    private boolean sessionKeyReady;
    private boolean handshakeSent;

    boolean markSessionKeyReady() {
        sessionKeyReady = true;
        return isActive();
    }

    boolean markHandshakeSent() {
        handshakeSent = true;
        return isActive();
    }

    boolean isActive() {
        return sessionKeyReady && handshakeSent;
    }

    void reset() {
        sessionKeyReady = false;
        handshakeSent = false;
    }
}
