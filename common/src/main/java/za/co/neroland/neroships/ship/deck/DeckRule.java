package za.co.neroland.neroships.ship.deck;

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
}
