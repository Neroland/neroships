package za.co.neroland.neroships.ship.crew;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.IntFunction;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.voyage.Ferry;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * A player's NeroShips data, for {@code /neroships privacy export} and Core's player-data export: every afloat ship
 * whose crew names them, with their own role on it. Never another player's UUID or name: the lists are given as counts.
 * The ship's name, home berth, route and ferry settings are given only to its owner. Pure.
 */
public final class CrewExport {

    private CrewExport() {
    }

    /** {@code player}'s ships as JSON, with {@code voyages} and {@code ferries} by ship id; {@code null} when no ship names them. */
    public static JsonObject build(UUID player, List<ShipRecord> ships, IntFunction<Voyage> voyages,
            IntFunction<Ferry> ferries) {
        JsonArray list = new JsonArray();
        for (ShipRecord r : ships) {
            Role role = r.crew().roleOf(player);
            if (role == Role.NONE) {
                continue;
            }
            JsonObject o = new JsonObject();
            o.addProperty("ship", r.id());
            o.addProperty("role", role.name().toLowerCase(Locale.ROOT));
            if (role == Role.OWNER) {
                o.addProperty("name", r.name());
                o.addProperty("public_boarding", r.crew().publicBoarding());
                o.addProperty("captains", r.crew().captains().size());
                o.addProperty("crew", r.crew().crew().size());
                Voyage voyage = voyages.apply(r.id());
                voyage.home().ifPresent(h -> o.add("home_berth", stop(h)));
                JsonArray route = new JsonArray();
                voyage.stops().forEach(s -> route.add(stop(s)));
                o.add("route", route);
                Ferry ferry = ferries.apply(r.id());
                o.addProperty("ferry", ferry.open());
                o.addProperty("ferry_fare", ferry.fare());
                ferry.company().ifPresent(c -> o.addProperty("ferry_company_account", c.toString()));
            }
            o.addProperty("dimension", r.dimension());
            o.addProperty("state", r.state().name().toLowerCase(Locale.ROOT));
            o.addProperty("anchored", r.anchored());
            o.addProperty("x", (int) Math.floor(r.pose().x()));
            o.addProperty("y", (int) Math.floor(r.pose().y()));
            o.addProperty("z", (int) Math.floor(r.pose().z()));
            list.add(o);
        }
        if (list.isEmpty()) {
            return null;
        }
        JsonObject root = new JsonObject();
        root.addProperty("stored", "Your role on each afloat ship that lists you, and the home berth, route and "
                + "ferry settings of ships you own. Kept while the ship is afloat; "
                + "gone when it moors. Erasure takes you off every ship and leaves ships you owned unowned.");
        root.add("ships", list);
        return root;
    }

    private static JsonObject stop(Stop s) {
        JsonObject o = new JsonObject();
        o.addProperty("berth", s.name());
        o.addProperty("cargo", s.cargo().id());
        o.addProperty("dimension", s.dimension());
        o.addProperty("x", s.marker().x());
        o.addProperty("y", s.marker().y());
        o.addProperty("z", s.marker().z());
        return o;
    }
}
