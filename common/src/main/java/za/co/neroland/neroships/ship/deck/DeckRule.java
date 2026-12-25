package za.co.neroland.neroships.ship.deck;

import java.util.List;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * Who rides a ship. Pure, over {@link DeckShapes}, using the same world-space ship boxes as collision
 * ({@link DeckGeometry}), so whatever an entity can stand on is also what carries it.
 *
 * <ul>
 *   <li>An entity on the ground is <em>supported</em> by the ship when a thin slab under its feet
 *       ({@value #SUPPORT_REACH} of a block deep) overlaps a ship block's collision box. It rides the ship.</li>
 *   <li>An entity in the air rides the ship when a ship block is within {@value #AIR_REACH} blocks under its feet: a
 *       jump, a short fall onto the deck or a step off a stair on deck keeps it with the ship.</li>
 *   <li>An entity on the ground that is not supported by the ship (standing on a quay or a bridge the ship passes
 *       under) does not ride it.</li>
 * </ul>
 */
public final class DeckRule {

    /** How deep the slab under an entity's feet reaches when it stands on something, in blocks. */
    public static final double SUPPORT_REACH = 0.1;
    /** How far below an airborne entity's feet a ship block still carries it, in blocks. */
    public static final double AIR_REACH = 3.0;
    /** How far an entity whose feet sank into a deck is lifted back onto it, at most, in blocks. */
    public static final double BOARD_LIFT = 1.25;
    /** Feet closer than this to a box's bottom or top are not in it. */
    private static final double SUNK_EPSILON = 1.0e-4;

    private DeckRule() {
    }

    /** The slab {@code reach} deep directly under {@code entity}'s feet. */
    public static Box3 feet(Box3 entity, double reach) {
        return new Box3(entity.minX(), entity.minY() - reach, entity.minZ(), entity.maxX(), entity.minY(),
                entity.maxZ());
    }

    /** Whether the ship holds up an entity with box {@code entity} (see the class comment). */
    public static boolean supported(ShipTransform transform, Cell size, Box3 entity, DeckShapes shapes) {
        return DeckGeometry.touches(transform, size, feet(entity, SUPPORT_REACH), shapes);
    }

    /** Whether an entity with box {@code entity} rides the ship (see the class comment). */
    public static boolean aboard(boolean onGround, ShipTransform transform, Cell size, Box3 entity,
            DeckShapes shapes) {
        return DeckGeometry.touches(transform, size, feet(entity, onGround ? SUPPORT_REACH : AIR_REACH), shapes);
    }

    /**
     * Whether a player with box {@code entity} is on board, as the server sees them. The player's own client places them
     * on the deck it draws, a little behind the server's in the swell, so the deck may be {@value #BOARD_LIFT} blocks
     * under the feet of someone who stands.
     */
    public static boolean onBoard(boolean onGround, ShipTransform transform, Cell size, Box3 entity,
            DeckShapes shapes) {
        return DeckGeometry.touches(transform, size, feet(entity, onGround ? BOARD_LIFT : AIR_REACH), shapes);
    }

    /**
     * Where the feet of an entity with box {@code entity} belong when they sank into the ship boxes {@code boxes}
     * (world space, each overlapping the entity): the highest top of a box that reaches below the feet and rises above
     * them by at most {@code maxLift}, or NaN when the feet are in no such box. A box beside the entity that starts at
     * its feet (a wall or rail on the deck it stands on) never counts, so only a floor the feet sank into lifts it.
     */
    public static double sunkFeetTop(Box3 entity, List<Box3> boxes, double maxLift) {
        double feet = entity.minY();
        double top = Double.NaN;
        for (Box3 b : boxes) {
            if (b.minY() < feet - SUNK_EPSILON && b.maxY() > feet + SUNK_EPSILON && b.maxY() - feet <= maxLift
                    && (Double.isNaN(top) || b.maxY() > top)) {
                top = b.maxY();
            }
        }
        return top;
    }
}
