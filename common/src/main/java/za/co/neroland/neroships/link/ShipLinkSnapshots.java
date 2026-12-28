package za.co.neroland.neroships.link;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import za.co.neroland.nerolandcore.link.LinkSnapshotProvider;
import za.co.neroland.neroships.fleet.FleetRules;
import za.co.neroland.neroships.fleet.FleetState;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.ShipHandles;
import za.co.neroland.neroships.ship.crew.CrewRules;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.motion.Compass;

/**
 * The link module's sections. Every row is one of the requester's own ships (owner, captain or crew) and carries an
 * opaque per-session handle, never the ship id, a position, a dimension, an owner, a crew member, a pilot or any
 * UUID. A stranger gets empty lists and zero counts; an unknown section gets an empty object.
 */
public final class ShipLinkSnapshots implements LinkSnapshotProvider {

    private final ShipLinkSource source;

    public ShipLinkSnapshots(ShipLinkSource source) {
        this.source = source;
    }

    @Override
    public String moduleId() {
        return ShipLinkModule.MODULE_ID;
    }

    @Override
    public int schemaVersion() {
        return ShipLinkModule.SCHEMA_VERSION;
    }

    @Override
    public List<String> sections() {
        return ShipLinkModule.SECTIONS;
    }

    @Override
    public JsonObject snapshot(UUID playerId, String section, Map<String, String> params) {
        if (playerId == null || section == null) {
            return new JsonObject();
        }
        List<FleetView> mine = FleetRules.visibleTo(source.ships(), playerId);
        return switch (section) {
            case ShipLinkModule.SECTION_SHIPS -> ships(playerId, mine, params == null ? Map.of() : params);
            case ShipLinkModule.SECTION_SUMMARY -> summary(playerId, mine);
            default -> new JsonObject();
        };
    }

    private static JsonObject ships(UUID player, List<FleetView> mine, Map<String, String> params) {
        String only = params.get(ShipLinkModule.PARAM_SHIP);
        JsonArray rows = new JsonArray();
        for (FleetView v : mine) {
            String handle = ShipHandles.of(v.id());
            if (only != null && !only.equals(handle)) {
                continue;
            }
            rows.add(row(player, v, handle));
        }
        JsonObject out = new JsonObject();
        out.add("ships", rows);
        out.addProperty("count", rows.size());
        return out;
    }

    static JsonObject row(UUID player, FleetView v, String handle) {
        Role role = FleetRules.roleOf(v, player);
        JsonObject o = new JsonObject();
        o.addProperty("ship", handle);
        o.addProperty("name", v.name());
        o.addProperty("state", v.state().wire());
        o.addProperty("heading", Compass.point(v.bearing()));
        JsonObject size = new JsonObject();
        size.addProperty("x", v.sizeX());
        size.addProperty("y", v.sizeY());
        size.addProperty("z", v.sizeZ());
        o.add("size", size);
        if (v.counted()) {
            o.addProperty("blocks", v.blocks());
            o.addProperty("mass_tonnes", round(v.tonnes(), 1));
            o.addProperty("draft", round(v.draft(), 2));
            o.addProperty("overloaded", v.overloaded());
        }
        FleetView.Trouble trouble = v.trouble();
        o.addProperty("holes", trouble.holes());
        o.addProperty("flooding", trouble.flooding());
        o.addProperty("sinking", trouble.sinking());
        o.addProperty("fighting", trouble.fighting());
        o.addProperty("peaceful", trouble.peaceful());
        JsonObject crew = new JsonObject();
        crew.addProperty("captains", v.crew().captains().size());
        crew.addProperty("crew", v.crew().crew().size());
        o.add("crew", crew);
        o.addProperty("piloted", v.pilot() != null);
        o.addProperty("role", role.name().toLowerCase(java.util.Locale.ROOT));
        o.addProperty("may_anchor", CrewRules.mayAnchor(v.crew(), player, false)
                && v.state() != FleetState.ANCHORED && v.state() != FleetState.IN_TRANSFER);
        return o;
    }

    private static JsonObject summary(UUID player, List<FleetView> mine) {
        int owned = 0;
        int captain = 0;
        int crew = 0;
        int sailing = 0;
        int anchored = 0;
        for (FleetView v : mine) {
            switch (FleetRules.roleOf(v, player)) {
                case OWNER -> owned++;
                case CAPTAIN -> captain++;
                case CREW -> crew++;
                default -> {
                }
            }
            if (v.state() == FleetState.SAILING) {
                sailing++;
            } else if (v.state() == FleetState.ANCHORED) {
                anchored++;
            }
        }
        JsonObject out = new JsonObject();
        out.addProperty("ships", mine.size());
        out.addProperty("owned", owned);
        out.addProperty("captain", captain);
        out.addProperty("crew", crew);
        out.addProperty("sailing", sailing);
        out.addProperty("anchored", anchored);
        return out;
    }

    private static double round(double v, int places) {
        double f = Math.pow(10, places);
        return Math.round(v * f) / f;
    }
}
