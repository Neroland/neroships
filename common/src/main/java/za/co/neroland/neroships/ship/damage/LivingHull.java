package za.co.neroland.neroships.ship.damage;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import za.co.neroland.neroships.ship.hull.Cell;

/**
 * Living wood in a hull heals by itself: one blow of one block at a time, holes before cracks. A hole of more than
 * {@value #SMALL_HOLE} blocks side by side is too wide to grow over and waits for a repair. Pure.
 */
public final class LivingHull {

    /** The most holed blocks side by side that living wood still closes. */
    public static final int SMALL_HOLE = 4;
    /** Ticks between two steps of a ship's healing. */
    public static final int HEAL_TICKS = 600;

    private LivingHull() {
    }

    /** {@code damage} after one step of healing, or the same object when nothing of it can heal. */
    public static HullDamage heal(HullDamage damage, Predicate<Cell> living) {
        HullDamage.Mark next = null;
        for (HullDamage.Mark mark : damage.marks().values()) {
            boolean first = next == null || mark.hole() && !next.hole();
            if (first && living.test(mark.cell()) && (!mark.hole() || small(damage, mark.cell()))) {
                next = mark;
            }
        }
        if (next == null) {
            return damage;
        }
        if (next.taken() <= 1) {
            return damage.without(next.cell());
        }
        Map<Cell, HullDamage.Mark> marks = new LinkedHashMap<>(damage.marks());
        marks.put(next.cell(), new HullDamage.Mark(next.cell(), next.taken() - 1, next.hole()));
        return new HullDamage(marks);
    }

    /** Whether the hole at {@code start} is small, counting every holed block that touches it face to face. */
    static boolean small(HullDamage damage, Cell start) {
        Set<Cell> hole = new HashSet<>();
        Deque<Cell> open = new ArrayDeque<>();
        hole.add(start);
        open.add(start);
        while (!open.isEmpty() && hole.size() <= SMALL_HOLE) {
            Cell c = open.remove();
            for (Cell side : new Cell[] {c.offset(1, 0, 0), c.offset(-1, 0, 0), c.offset(0, 1, 0), c.offset(0, -1, 0),
                    c.offset(0, 0, 1), c.offset(0, 0, -1)}) {
                if (damage.holed(side) && hole.add(side)) {
                    open.add(side);
                }
            }
        }
        return hole.size() <= SMALL_HOLE;
    }
}
