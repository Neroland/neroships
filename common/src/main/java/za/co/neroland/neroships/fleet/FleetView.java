package za.co.neroland.neroships.fleet;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroships.ship.crew.ShipCrew;

/**
 * One afloat ship as the integrations see it (map layers, the link module, milestones): built fresh from the ship
 * store and the session state, never stored. Pure data.
 *
 * <p>The crew and the pilot are here so the integrations can scope by them; neither ever leaves the server through a
 * map item, a link payload or a log line.
 *
 * @param id        the store's opaque ship id (server side only; the outside sees {@link ShipHandles#of})
 * @param dimension the dimension id the ship sails in
 * @param x         the pivot's block x
 * @param y         the pivot's block y
 * @param z         the pivot's block z
 * @param bearing   the bow's bearing, clockwise degrees from north
 * @param state     what it is doing
 * @param speed     blocks per tick (0 at rest)
 * @param sizeX     the stored hull's extent along x
 * @param sizeY     the stored hull's extent along y
 * @param sizeZ     the stored hull's extent along z
 * @param blocks    blocks in the hull, or -1 before the first count
 * @param tonnes    mass in tonnes, or {@code NaN} before the first count
 * @param draft     draft in blocks, or {@code NaN} before the first count
 * @param overloaded whether it sits deeper than its hull allows
 * @param name      the name its owner gave it, empty for none
 * @param crew      owner, captains and crew
 * @param pilot     who has the wheel, or {@code null}
 */
public record FleetView(int id, String dimension, int x, int y, int z, double bearing, FleetState state, double speed,
        int sizeX, int sizeY, int sizeZ, int blocks, double tonnes, double draft, boolean overloaded, String name,
        ShipCrew crew, @Nullable UUID pilot) {

    public FleetView {
        name = name == null ? "" : name;
        crew = crew == null ? ShipCrew.NONE : crew;
    }

    /** Whether its mass and draft have been counted. */
    public boolean counted() {
        return blocks >= 0 && !Double.isNaN(tonnes);
    }

    /** People on its lists besides the owner: captains plus crew. */
    public int crewCount() {
        return crew.captains().size() + crew.crew().size();
    }
}
