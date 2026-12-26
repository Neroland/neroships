package za.co.neroland.neroships.ship.transfer;

import com.mojang.serialization.Codec;

import za.co.neroland.neroships.ship.ShipLifecycle;

/**
 * The write-ahead journal's state machine for one transfer (a launch, a mooring or a journey to another world). Pure: it decides, it never
 * touches the world.
 *
 * <p>A transfer writes its journal entry, with a full snapshot of every block and block entity it will move, before
 * the first block moves, then advances {@link Phase#PREPARED} to {@link Phase#COPIED} (every destination written) to
 * {@link Phase#CLEARED} (every source removed), checks the result, and deletes the entry. Because the entry holds the
 * whole snapshot, an entry found on server start can always be finished either way from the entry alone, whatever
 * the saved chunks hold:
 *
 * <ul>
 * <li>before {@link Phase#CLEARED} it is <b>rolled back</b>: the sources are rewritten from the snapshot and the
 * destinations restored to what they were;</li>
 * <li>at {@link Phase#CLEARED} it is <b>completed</b>: the destinations are rewritten from the snapshot and the
 * sources removed.</li>
 * </ul>
 *
 * A {@link Kind#JOURNEY} commits one step earlier: the people aboard cross over the moment every destination is
 * written, so from {@link Phase#COPIED} on it is completed, never rolled back from under them.
 *
 * <p>Either way exactly one copy remains.
 */
public final class JournalMachine {

    /** Which way blocks move. */
    public enum Kind {
        /** World to plot. */
        LAUNCH,
        /** Plot to world. */
        MOOR,
        /** Plot to a plot of another world (or another plot of the same one). */
        JOURNEY;

        public static final Codec<Kind> CODEC = Codec.STRING.xmap(Kind::valueOf, Kind::name);
    }

    public enum Phase {
        /** The entry and its snapshot are saved; no block has moved. */
        PREPARED,
        /** Every destination holds its block; the sources are still in place. */
        COPIED,
        /** Every source is removed; the transfer is past its commit point. */
        CLEARED;

        public static final Codec<Phase> CODEC = Codec.STRING.xmap(Phase::valueOf, Phase::name);
    }

    /** What recovery does with an entry it finds. */
    public enum Recovery {
        ROLL_BACK,
        COMPLETE
    }

    /** What happens to the ship's record when a transfer ends one way or the other. */
    public enum RecordOutcome {
        /** The ship is afloat: its record stays, in {@link ShipLifecycle#AFLOAT}. */
        AFLOAT,
        /** The ship is in the world: its record is removed and its plot freed. */
        REMOVED
    }

    private JournalMachine() {
    }

    /** The lifecycle state a ship's record holds while a transfer of this kind is open. */
    public static ShipLifecycle openState(Kind kind) {
        return switch (kind) {
            case LAUNCH -> ShipLifecycle.LAUNCHING;
            case MOOR -> ShipLifecycle.MOORING;
            case JOURNEY -> ShipLifecycle.TRAVELLING;
        };
    }

    /** The only legal next phase, or {@code null} after {@link Phase#CLEARED} (the entry is then deleted). */
    public static Phase next(Phase phase) {
        return switch (phase) {
            case PREPARED -> Phase.COPIED;
            case COPIED -> Phase.CLEARED;
            case CLEARED -> null;
        };
    }

    /** Whether moving from {@code from} to {@code to} is a legal step. */
    public static boolean canAdvance(Phase from, Phase to) {
        return to != null && next(from) == to;
    }

    /** What recovery does with an entry of {@code kind} left in {@code phase}. */
    public static Recovery recoveryFor(Kind kind, Phase phase) {
        boolean committed = phase == Phase.CLEARED || kind == Kind.JOURNEY && phase == Phase.COPIED;
        return committed ? Recovery.COMPLETE : Recovery.ROLL_BACK;
    }

    /** The record's fate when a transfer of {@code kind} ends by {@code how}. */
    public static RecordOutcome outcome(Kind kind, Recovery how) {
        if (kind == Kind.JOURNEY) {
            return RecordOutcome.AFLOAT;
        }
        boolean afloat = (kind == Kind.LAUNCH) == (how == Recovery.COMPLETE);
        return afloat ? RecordOutcome.AFLOAT : RecordOutcome.REMOVED;
    }

    /** Whether the ship's own plot ticket (for a journey, that of the world it is in at the end) is released when a transfer of {@code kind} ends by {@code how}. */
    public static boolean releasesPlot(Kind kind, Recovery how) {
        return outcome(kind, how) == RecordOutcome.REMOVED;
    }
}
