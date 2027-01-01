package za.co.neroland.neroships.ship.crew;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.voyage.CargoOrder;
import za.co.neroland.neroships.ship.voyage.Ferry;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

class CrewExportTest {

    private static final UUID OWNER = new UUID(0, 11);
    private static final UUID HAND = new UUID(0, 12);

    private static final Voyage VOYAGE = Voyage.EMPTY
            .withHome(Optional.of(new Stop("minecraft:overworld", new Cell(5, 63, -7), "Home Pier")))
            .with(new Stop("minecraft:overworld", new Cell(900, 63, 40), "Northport").withCargo(CargoOrder.UNLOAD));
    private static final Ferry FERRY = new Ferry(true, 25).withCompany(Optional.of(new UUID(3, 4)));

    private static ShipRecord ship(ShipCrew crew) {
        return new ShipRecord(4, "minecraft:overworld", 0, new Cell(0, 0, 0), new Cell(11, 5, 5), new Cell(2, 1, 2),
                ShipPose.atCellCentre(10, 64, 20, 0), Heading.EAST, ShipLifecycle.AFLOAT, crew, "Sea Wren", true);
    }

    @Test
    void theOwnerSeesTheirShipButNoOtherPlayersIds() {
        ShipCrew crew = ShipCrew.ownedBy(OWNER).with(HAND, Role.CREW).crew();
        JsonObject out = CrewExport.build(OWNER, List.of(ship(crew)), id -> VOYAGE, id -> FERRY);
        String text = out.toString();
        assertFalse(text.contains(HAND.toString()), "another player's id");
        JsonObject s = out.getAsJsonArray("ships").get(0).getAsJsonObject();
        assertEquals("owner", s.get("role").getAsString());
        assertEquals("Sea Wren", s.get("name").getAsString());
        assertEquals(1, s.get("crew").getAsInt());
        assertTrue(s.get("anchored").getAsBoolean());
        assertEquals("Home Pier", s.getAsJsonObject("home_berth").get("berth").getAsString());
        assertTrue(s.get("ferry").getAsBoolean());
        assertEquals(25, s.get("ferry_fare").getAsInt());
        assertEquals(new UUID(3, 4).toString(), s.get("ferry_company_account").getAsString());
        assertEquals(900, s.getAsJsonArray("route").get(0).getAsJsonObject().get("x").getAsInt());
        assertEquals("unload", s.getAsJsonArray("route").get(0).getAsJsonObject().get("cargo").getAsString());
        assertEquals("none", s.getAsJsonObject("home_berth").get("cargo").getAsString());
    }

    @Test
    void crewSeeTheirRoleButNotTheOwnersText() {
        ShipCrew crew = ShipCrew.ownedBy(OWNER).with(HAND, Role.CREW).crew();
        JsonObject s = CrewExport.build(HAND, List.of(ship(crew)), id -> VOYAGE, id -> FERRY)
                .getAsJsonArray("ships").get(0).getAsJsonObject();
        assertEquals("crew", s.get("role").getAsString());
        assertFalse(s.has("name"));
        assertFalse(s.has("home_berth") || s.has("route"), "the route is the owner's");
        assertFalse(s.has("ferry") || s.has("ferry_fare") || s.has("ferry_company_account"), "the ferry service is the owner's");
        assertFalse(s.toString().contains(OWNER.toString()));
    }

    @Test
    void someoneOnNoShipHasNothingToExport() {
        assertNull(CrewExport.build(new UUID(9, 9), List.of(ship(ShipCrew.ownedBy(OWNER))),
                id -> VOYAGE, id -> FERRY));
    }
}
