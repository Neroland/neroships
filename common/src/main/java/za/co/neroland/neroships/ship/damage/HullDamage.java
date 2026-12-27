package za.co.neroland.neroships.ship.damage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import za.co.neroland.neroships.ship.hull.Cell;

/**
 * What shots, rams and teeth did to a ship's hull: a few marked cells, each cracked or holed. The block itself stays
 * where it is; a holed one lets water through ({@code Flooding.HOLE}) until it is mended or replaced. Pure and
 * immutable; the ship store keeps one a ship, and it goes with the ship.
 */
public record HullDamage(Map<Cell, HullDamage.Mark> marks) {

    /** The most marks a ship keeps; a hit on another cell after that leaves none. */
    public static final int MAX_MARKS = 256;
    public static final HullDamage NONE = new HullDamage(Map.of());

    /** One damaged cell, in ship space: how much it took, and whether it is through. */
    public record Mark(Cell cell, int taken, boolean hole) {
        public static final Codec<Mark> CODEC = RecordCodecBuilder.create(i -> i.group(
                Cell.CODEC.fieldOf("cell").forGetter(Mark::cell),
                Codec.INT.optionalFieldOf("taken", 1).forGetter(Mark::taken),
                Codec.BOOL.optionalFieldOf("hole", false).forGetter(Mark::hole))
                .apply(i, Mark::new));
    }

    public static final Codec<HullDamage> CODEC = Mark.CODEC.listOf().xmap(HullDamage::of, HullDamage::list);

    /** What a hit did. */
    public enum Outcome {
        /** Nothing: the cell was a hole already, or the ship has no room for another mark. */
        NONE,
        CRACKED,
        HOLED
    }

    /** The damage after a hit, and what the hit did. */
    public record Hit(HullDamage damage, Outcome outcome) { }

    public HullDamage {
        marks = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(marks));
    }

    public static HullDamage of(Collection<Mark> marks) {
        Map<Cell, Mark> map = new LinkedHashMap<>();
        for (Mark m : marks) {
            if (map.size() < MAX_MARKS) {
                map.put(m.cell(), m);
            }
        }
        return map.isEmpty() ? NONE : new HullDamage(map);
    }

    public List<Mark> list() {
        return List.copyOf(marks.values());
    }

    public boolean any() {
        return !marks.isEmpty();
    }

    public int holes() {
        int n = 0;
        for (Mark m : marks.values()) {
            if (m.hole()) {
                n++;
            }
        }
        return n;
    }

    public boolean holed(Cell cell) {
        Mark m = marks.get(cell);
        return m != null && m.hole();
    }

    /**
     * A hit of {@code power} on {@code cell}, whose block takes {@code toughness} blows of a round shot: a round shot
     * has power 2, a bite or a slam 1. The block cracks first and gives way at twice its toughness.
     */
    public Hit hit(Cell cell, int power, int toughness) {
        Mark old = marks.get(cell);
        if (power <= 0 || old != null && old.hole() || old == null && marks.size() >= MAX_MARKS) {
            return new Hit(this, Outcome.NONE);
        }
        int taken = (old == null ? 0 : old.taken()) + power;
        boolean hole = taken >= 2 * Math.max(1, toughness);
        Map<Cell, Mark> next = new LinkedHashMap<>(marks);
        next.put(cell, new Mark(cell, taken, hole));
        return new Hit(new HullDamage(next), hole ? Outcome.HOLED : Outcome.CRACKED);
    }

    /** This damage without the mark at {@code cell} (its block was broken or replaced). */
    public HullDamage without(Cell cell) {
        if (!marks.containsKey(cell)) {
            return this;
        }
        Map<Cell, Mark> next = new LinkedHashMap<>(marks);
        next.remove(cell);
        return next.isEmpty() ? NONE : new HullDamage(next);
    }

    /** This damage with every mark within {@code radius} blocks of {@code centre} (a cube) mended. */
    public HullDamage mend(Cell centre, int radius) {
        List<Mark> left = new ArrayList<>();
        for (Mark m : marks.values()) {
            Cell d = m.cell().minus(centre);
            if (Math.max(Math.abs(d.x()), Math.max(Math.abs(d.y()), Math.abs(d.z()))) > radius) {
                left.add(m);
            }
        }
        return left.size() == marks.size() ? this : of(left);
    }
}
