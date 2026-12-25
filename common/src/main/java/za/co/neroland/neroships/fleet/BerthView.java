package za.co.neroland.neroships.fleet;

/**
 * One Berth Marker standing in a loaded chunk, as the map sees it: where it is and what it is called (possibly empty).
 * World data with no player. Pure data.
 */
public record BerthView(String dimension, int x, int y, int z, String name) {
}
