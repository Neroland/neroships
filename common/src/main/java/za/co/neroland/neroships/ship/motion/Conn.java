package za.co.neroland.neroships.ship.motion;

/**
 * One ship's bridge: the telegraph setting, the keys its pilot holds, and the anchor. The server keeps one per afloat
 * ship (session memory; only the anchor is saved, on the ship's record). Pure.
 *
 * <p>Taps, not holds, move the telegraph: a key's rising edge steps it once. Left and right are held to turn; jump
 * holds the brake and sets the telegraph to stop. While anchored the ship's pose is locked and input is ignored. Asking
 * to anchor (the helm button, or the pilot leaving) sets the telegraph to stop and brakes; the anchor drops once the
 * ship is at rest.
 */
public final class Conn {

    /** What one input did. */
    public enum Effect {
        NONE,
        THROTTLE,
        IGNORED_ANCHORED
    }

    private Throttle throttle = Throttle.STOP;
    private int held;
    private boolean anchored;
    private boolean anchoring;

    public Conn(boolean anchored) {
        this.anchored = anchored;
    }

    public Throttle throttle() {
        return throttle;
    }

    public boolean anchored() {
        return anchored;
    }

    /** Whether the anchor is waiting for the ship to stop. */
    public boolean anchoring() {
        return anchoring;
    }

    public int held() {
        return held;
    }

    /** The pilot's held keys ({@link Steering} flags) this tick. */
    public Effect input(int flags) {
        int f = flags & Steering.MASK;
        int rising = f & ~held;
        held = f;
        if (anchored) {
            return (rising & (Steering.FORWARD | Steering.BACK)) != 0 ? Effect.IGNORED_ANCHORED : Effect.NONE;
        }
        Throttle before = throttle;
        if ((f & Steering.STOP) != 0) {
            throttle = Throttle.STOP;
        } else {
            if ((rising & Steering.FORWARD) != 0) {
                throttle = throttle.ahead();
                anchoring = false;
            }
            if ((rising & Steering.BACK) != 0) {
                throttle = throttle.astern();
                anchoring = false;
            }
        }
        return throttle != before ? Effect.THROTTLE : Effect.NONE;
    }

    /** The pilot left the wheel: keys up, telegraph to stop, anchor once at rest. */
    public void release() {
        held = 0;
        if (!anchored) {
            throttle = Throttle.STOP;
            anchoring = true;
        }
    }

    /** Asks for the anchor: telegraph to stop, brake, drop it once at rest. False when already anchored. */
    public boolean anchor() {
        if (anchored) {
            return false;
        }
        throttle = Throttle.STOP;
        anchoring = true;
        return true;
    }

    /** Weighs anchor: the ship answers the telegraph again. False when it was not anchored. */
    public boolean weigh() {
        boolean was = anchored || anchoring;
        anchored = false;
        anchoring = false;
        throttle = Throttle.STOP;
        return was;
    }

    /** Sets the telegraph directly (server-side drives such as tests). Ignored while anchored. */
    public void setThrottle(Throttle next) {
        if (!anchored) {
            throttle = next;
            anchoring = false;
        }
    }

    /** The flags {@link Steering#stepToward} reads: the held turn keys, and the brake while braking or anchoring. */
    public int steeringFlags() {
        if (anchored) {
            return Steering.STOP;
        }
        int f = held & (Steering.LEFT | Steering.RIGHT | Steering.STOP);
        return anchoring ? Steering.STOP : f;
    }

    /** The speed the telegraph asks for, in blocks per tick. */
    public double targetSpeed(double topSpeed) {
        return anchored || anchoring ? 0 : throttle.fraction() * Math.max(0, topSpeed);
    }

    /** One tick of steering for this bridge. */
    public Steering.State step(Steering.State now, double topSpeed, double turnRate) {
        return step(now, topSpeed, turnRate, 1.0);
    }

    /** One tick of steering for this bridge, for a ship whose mass scales its acceleration by {@code accel}. */
    public Steering.State step(Steering.State now, double topSpeed, double turnRate, double accel) {
        if (anchored) {
            return Steering.State.REST;
        }
        return Steering.stepToward(now, targetSpeed(topSpeed), steeringFlags(), topSpeed, turnRate, accel);
    }

    /** After a tick at {@code state}: drops a waiting anchor once the ship is at rest. True when it just dropped. */
    public boolean settle(Steering.State state) {
        if (anchoring && state.atRest()) {
            anchoring = false;
            anchored = true;
            throttle = Throttle.STOP;
            return true;
        }
        return false;
    }
}
