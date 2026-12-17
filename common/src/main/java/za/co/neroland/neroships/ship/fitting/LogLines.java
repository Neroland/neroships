package za.co.neroland.neroships.ship.fitting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import za.co.neroland.neroships.ship.crew.Role;

/**
 * The Captain's Log's lines: one per afloat ship the reader is on (owner, captain or crew), in the order given, at
 * most {@value #MAX_LINES}. Each line carries the ship's name (empty when it has none), the reader's role, what the
 * ship is doing and its weight in whole tonnes. Never a position, a dimension or another player's name. Pure.
 */
public final class LogLines {

    /** Most ships listed; the rest are counted on a last line. */
    public static final int MAX_LINES = 8;

    /** What a listed ship is doing. */
    public enum Status {
        UNDER_WAY, AT_REST, ANCHORED, TAKING_ON_WATER, IN_TRANSFER;

        /** The lang key of this status's words. */
        public String langKey() {
            return "neroships.log.status." + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * One ship as the log reads it.
     *
     * @param name     its name, empty for none
     * @param role     the reader's role on it
     * @param anchored whether it lies at anchor
     * @param moving   whether it is under way
     * @param flooding whether it is taking on water
     * @param transfer whether it is being launched or moored
     * @param tonnes   its weight in tonnes, {@code NaN} before the first count
     */
    public record Ship(String name, Role role, boolean anchored, boolean moving, boolean flooding, boolean transfer,
            double tonnes) {
    }

    /**
     * One line of the log.
     *
     * @param name    the ship's name, empty for an unnamed ship
     * @param roleKey the lang key of the reader's role
     * @param status  what it is doing
     * @param tonnes  whole tonnes, or -1 when not counted yet
     */
    public record Line(String name, String roleKey, Status status, long tonnes) {
    }

    /** The lines and how many ships were left off. */
    public record Page(List<Line> lines, int more) {
        public boolean empty() {
            return lines.isEmpty();
        }
    }

    private LogLines() {
    }

    /** What {@code ship} is doing: in transfer, taking on water, anchored, under way, else at rest. */
    public static Status status(Ship ship) {
        if (ship.transfer()) {
            return Status.IN_TRANSFER;
        }
        if (ship.flooding()) {
            return Status.TAKING_ON_WATER;
        }
        if (ship.anchored()) {
            return Status.ANCHORED;
        }
        return ship.moving() ? Status.UNDER_WAY : Status.AT_REST;
    }

    /** The page for {@code ships}; ships the reader has no role on are left out. */
    public static Page page(List<Ship> ships) {
        List<Line> lines = new ArrayList<>();
        int more = 0;
        for (Ship s : ships) {
            if (s.role() == null || s.role() == Role.NONE) {
                continue;
            }
            if (lines.size() >= MAX_LINES) {
                more++;
                continue;
            }
            long tonnes = Double.isNaN(s.tonnes()) || s.tonnes() < 0 ? -1 : Math.round(s.tonnes());
            lines.add(new Line(s.name() == null ? "" : s.name(), s.role().langKey(), status(s), tonnes));
        }
        return new Page(List.copyOf(lines), more);
    }
}
