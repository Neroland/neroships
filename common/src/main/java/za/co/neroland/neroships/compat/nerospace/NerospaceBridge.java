package za.co.neroland.neroships.compat.nerospace;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.star.StarWorld;
import za.co.neroland.nerospace.api.NerospacePlanets;
import za.co.neroland.nerospace.api.NerospaceStations;
import za.co.neroland.nerospace.api.NerospaceVisits;
import za.co.neroland.nerospace.api.PlanetId;
import za.co.neroland.nerospace.api.StationInfo;

/** The one class that names Nerospace. Loaded only through {@link NerospaceCompat}, when the mod is there. */
final class NerospaceBridge {

    private NerospaceBridge() {
    }

    /** Resolves the API once, so a Nerospace without it is found out at start-up. */
    static String probe() {
        return dimension(NerospacePlanets.STATION);
    }

    static List<StarWorld> worlds(ServerPlayer pilot, boolean visitedOnly) {
        MinecraftServer server = pilot.level().getServer();
        Set<PlanetId> visited = visitedOnly ? NerospaceVisits.visitedPlanets(server, pilot.getUUID()) : Set.of();
        List<StarWorld> out = new ArrayList<>();
        for (PlanetId planet : NerospacePlanets.all()) {
            if (planet.equals(NerospacePlanets.STATION) || server.getLevel(planet.dimension()) == null
                    || visitedOnly && !visited.contains(planet)) {
                continue;
            }
            out.add(new StarWorld(planet.asString(), dimension(planet), name(planet), false,
                    NerospacePlanets.traits(planet).airless(), Optional.empty()));
        }
        return out;
    }

    /** The stations {@code pilot} owns. */
    static List<StarWorld> stations(ServerPlayer pilot) {
        MinecraftServer server = pilot.level().getServer();
        List<StarWorld> out = new ArrayList<>();
        if (server.getLevel(NerospacePlanets.STATION.dimension()) == null) {
            return out;
        }
        for (StationInfo station : NerospaceStations.all(server)) {
            if (NerospaceStations.ownedBy(server, station.id(), pilot.getUUID())) {
                BlockPos at = station.position();
                out.add(new StarWorld("station:" + station.id(), dimension(NerospacePlanets.STATION), station.name(),
                        true, true, Optional.of(new Point3(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5))));
            }
        }
        return out;
    }

    /** What Nerospace calls the world {@code dimension}, a lang key; empty when it is none of its own. */
    static String nameOf(String dimension) {
        for (PlanetId planet : NerospacePlanets.all()) {
            if (dimension(planet).equals(dimension)) {
                return name(planet);
            }
        }
        return "";
    }

    private static String name(PlanetId planet) {
        return "destination." + planet.id().getNamespace() + "." + planet.id().getPath();
    }

    private static String dimension(PlanetId planet) {
        return planet.dimension().identifier().toString();
    }
}
