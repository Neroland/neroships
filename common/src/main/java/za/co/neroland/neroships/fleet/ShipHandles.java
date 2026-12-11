package za.co.neroland.neroships.fleet;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Short-lived, opaque handles for ships on the map and over the link: the first twelve hex digits of SHA-256 over a
 * per-session random salt and the ship id. A handle cannot be turned back into an id without the salt, says nothing
 * about where the ship is or who owns it, and changes every server start ({@link #rotate}), so it never becomes a
 * lasting identifier. Nothing is stored.
 */
public final class ShipHandles {

    /** Hex digits in a handle. */
    public static final int LENGTH = 12;

    private static volatile byte[] salt = fresh();

    private ShipHandles() {
    }

    private static byte[] fresh() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return b;
    }

    /** A new salt: every handle handed out before is dead. Called when a server starts. */
    public static void rotate() {
        salt = fresh();
    }

    /** Ship {@code shipId}'s handle this session. */
    public static String of(int shipId) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(salt);
            sha.update(ByteBuffer.allocate(4).putInt(shipId).array());
            sha.update("neroships.ship".getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(sha.digest()).substring(0, LENGTH);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is missing", e);
        }
    }

    /** Whether {@code handle} has the shape of a handle (twelve lower-case hex digits). */
    public static boolean wellFormed(String handle) {
        if (handle == null || handle.length() != LENGTH) {
            return false;
        }
        for (int i = 0; i < LENGTH; i++) {
            char c = handle.charAt(i);
            if (!(c >= '0' && c <= '9' || c >= 'a' && c <= 'f')) {
                return false;
            }
        }
        return true;
    }

    /** The ship among {@code candidates} whose handle is {@code handle}; empty for none or a malformed handle. */
    public static Optional<FleetView> resolve(Collection<FleetView> candidates, String handle) {
        if (!wellFormed(handle)) {
            return Optional.empty();
        }
        for (FleetView v : candidates) {
            if (of(v.id()).equals(handle)) {
                return Optional.of(v);
            }
        }
        return Optional.empty();
    }
}
