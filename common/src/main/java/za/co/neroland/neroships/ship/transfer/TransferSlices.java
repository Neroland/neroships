package za.co.neroland.neroships.ship.transfer;

/**
 * How a transfer is cut into server ticks. Pure: it says what to do next, never touches the world.
 *
 * <p>A transfer writes its destinations ({@link JournalMachine.Phase#PREPARED} to {@code COPIED}) and then removes its
 * sources ({@code COPIED} to {@code CLEARED}), each in slices of at most {@code budget} blocks a tick. The journal only
 * advances, and is only saved, at a phase boundary, once every block of the phase is done; in the middle of a phase
 * the saved entry still names the phase before, so recovery after a crash rolls back or completes from the snapshot
 * exactly as it would at the boundary (see {@link JournalMachine}).
 */
public final class TransferSlices {

    /** What to do next. */
    public enum Action {
        /** Write destinations {@code [from, to)}. */
        WRITE,
        /** Every destination is written: advance the journal to {@code COPIED} and save it. */
        COPIED,
        /** Remove sources {@code [from, to)} (in removal order). */
        REMOVE,
        /** Every source is removed: advance the journal to {@code CLEARED} and save it. */
        CLEARED,
        /** Check and settle the transfer, and delete the entry. */
        FINISH
    }

    /** One step: an action and, for {@link Action#WRITE} and {@link Action#REMOVE}, its range of blocks. */
    public record Step(Action action, int from, int to) {

        /** How many block operations the step costs. */
        public int cost() {
            return to - from;
        }
    }

    private TransferSlices() {
    }

    /**
     * The next step for a transfer of {@code total} blocks whose journal is at {@code phase}, with {@code cursor}
     * blocks of that phase done, given {@code budget} block operations left this tick (at least one).
     */
    public static Step next(JournalMachine.Phase phase, int cursor, int total, int budget) {
        int slice = Math.max(1, budget);
        return switch (phase) {
            case PREPARED -> cursor < total ? new Step(Action.WRITE, cursor, Math.min(total, cursor + slice))
                    : new Step(Action.COPIED, total, total);
            case COPIED -> cursor < total ? new Step(Action.REMOVE, cursor, Math.min(total, cursor + slice))
                    : new Step(Action.CLEARED, total, total);
            case CLEARED -> new Step(Action.FINISH, total, total);
        };
    }

    /**
     * How many ticks a transfer of {@code total} blocks takes at {@code budget} blocks a tick: both phases in whole
     * slices (a phase boundary costs nothing), and the check in the tick the last slice ends, unless that slice used
     * the whole budget, in which case the check runs the tick after. At least one.
     */
    public static int ticks(int total, int budget) {
        int slice = Math.max(1, budget);
        int ops = 2 * Math.max(0, total);
        if (ops == 0) {
            return 1;
        }
        return (ops + slice - 1) / slice + (ops % slice == 0 ? 1 : 0);
    }
}
