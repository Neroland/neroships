package za.co.neroland.neroships.fleet;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import za.co.neroland.neroships.ship.crew.ShipCrew;

/** Test fixtures: seeded ships and players for the map, link and fleet tests. */
public final class Fleets {

    public static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    public static final UUID CREW = UUID.fromString("00000000-0000-4000-8000-0000000000b2");
    public static final UUID STRANGER = UUID.fromString("00000000-0000-4000-8000-0000000000c3");
    public static final UUID THIRD = UUID.fromString("00000000-0000-4000-8000-0000000000d4");
    public static final String THIRD_NAME = "Charlie";
    public static final String OVERWORLD = "minecraft:overworld";

    private Fleets() {
    }

    /** A ship owned by {@code owner} with {@code crew} as crew, at (x, 62, z). */
    public static FleetView ship(int id, UUID owner, List<UUID> crew, String name, int x, int z, FleetState state,
            UUID pilot) {
        ShipCrew c = new ShipCrew(Optional.ofNullable(owner), List.of(), crew, true);
        return new FleetView(id, OVERWORLD, x, 62, z, 90.0, state, state == FleetState.SAILING ? 0.3 : 0, 11, 5, 5,
                120, 42.5, 1.25, false, name, c, pilot, FleetView.Trouble.NONE);
    }

    /** The owner's ship (crewed by CREW, piloted by OWNER), the third player's ship and an unowned ship. */
    public static List<FleetView> seeded() {
        return List.of(
                ship(1, OWNER, List.of(CREW), "Seabird", 10, 10, FleetState.SAILING, OWNER),
                ship(2, THIRD, List.of(), THIRD_NAME + "'s ketch", 14, -6, FleetState.ANCHORED, THIRD),
                ship(3, null, List.of(), "", -12, 6, FleetState.AT_REST, null));
    }

    public static FleetView with(FleetView v, FleetState state, UUID pilot, int x, int z) {
        return new FleetView(v.id(), v.dimension(), x, v.y(), z, v.bearing(), state, v.speed(), v.sizeX(), v.sizeY(),
                v.sizeZ(), v.blocks(), v.tonnes(), v.draft(), v.overloaded(), v.name(), v.crew(), pilot, v.trouble());
    }

    public static FleetView with(FleetView v, FleetView.Trouble trouble) {
        return new FleetView(v.id(), v.dimension(), v.x(), v.y(), v.z(), v.bearing(), v.state(), v.speed(), v.sizeX(),
                v.sizeY(), v.sizeZ(), v.blocks(), v.tonnes(), v.draft(), v.overloaded(), v.name(), v.crew(), v.pilot(),
                trouble);
    }
}
