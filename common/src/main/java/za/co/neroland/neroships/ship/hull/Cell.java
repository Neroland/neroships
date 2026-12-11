package za.co.neroland.neroships.ship.hull;

import java.util.List;

import com.mojang.serialization.Codec;

/**
 * An integer block cell. Pure value (no Minecraft types) so hull rules, plot layout and rotation can be unit-tested on
 * a plain JVM; adapters convert to and from {@code BlockPos} at the world boundary.
 */
public record Cell(int x, int y, int z) {

    public static final Cell ZERO = new Cell(0, 0, 0);

    /** Stored as a three-int list. */
    //? if >=1.20.5 {
    public static final Codec<Cell> CODEC = Codec.INT.listOf(3, 3).xmap(
            l -> new Cell(l.get(0), l.get(1), l.get(2)),
            c -> List.of(c.x, c.y, c.z));
    //?} else {
    /*// Before 1.20.5 (DataFixerUpper 6) a list codec has no size bounds: checked here.
    public static final Codec<Cell> CODEC = Codec.INT.listOf().comapFlatMap(
            l -> l.size() == 3 ? com.mojang.serialization.DataResult.success(new Cell(l.get(0), l.get(1), l.get(2)))
                    : com.mojang.serialization.DataResult.error(() -> "a cell is three integers, not " + l.size()),
            c -> List.of(c.x, c.y, c.z));
    *///?}

    public Cell offset(int dx, int dy, int dz) {
        return new Cell(x + dx, y + dy, z + dz);
    }

    public Cell plus(Cell o) {
        return new Cell(x + o.x, y + o.y, z + o.z);
    }

    public Cell minus(Cell o) {
        return new Cell(x - o.x, y - o.y, z - o.z);
    }
}
