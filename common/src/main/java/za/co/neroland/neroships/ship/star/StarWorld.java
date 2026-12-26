package za.co.neroland.neroships.ship.star;

import java.util.Optional;
import za.co.neroland.neroships.ship.pose.Point3;

/**
 * A place a Star Drive reaches.
 *
 * @param key       names it between the helm screen and the server; carries nothing about a player
 * @param dimension the dimension it is in
 * @param name      its name: a lang key, or a station's own name when {@code literal}
 * @param literal   whether {@code name} is shown as it is
 * @param airless   whether people need a suit there
 * @param station   for a station, its middle
 */
public record StarWorld(String key, String dimension, String name, boolean literal, boolean airless,
        Optional<Point3> station) {
}
