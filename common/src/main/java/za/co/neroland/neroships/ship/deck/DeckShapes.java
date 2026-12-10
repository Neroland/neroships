package za.co.neroland.neroships.ship.deck;

import java.util.List;

import za.co.neroland.neroships.ship.pose.Box3;

/**
 * What the deck rules may ask a ship, block by block: the collision boxes of the ship block in ship cell
 * {@code (x, y, z)}. The live implementation reads the ship's plot (a real chunk on the server and on every client that
 * tracks the ship); tests use a fake.
 */
public interface DeckShapes {

    /**
     * The collision boxes of the ship block at ship cell {@code (x, y, z)}, relative to that cell's corner (a full block
     * is {@code 0..1} on each axis). Empty where the ship has no solid block. Only asked for cells inside the ship.
     */
    List<Box3> collision(int x, int y, int z);
}
