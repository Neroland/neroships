package za.co.neroland.neroships.deck;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.ship.buoyancy.Flooding;
import za.co.neroland.neroships.ship.hull.Cell;

/**
 * Reads a ship's cells from its plot as a {@link Flooding.Grid}: air, a block water passes through, or a watertight
 * one. A full collision cube keeps water out; so does a block in {@code neroships:watertight} (stairs, slabs, doors,
 * trapdoors, panes), but a door or trapdoor only while it is shut. Both sides (the server's buoyancy and the client's
 * water mask) read it the same way, from loaded chunks only.
 */
public final class HullWater {

    public static final TagKey<Block> WATERTIGHT = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "watertight"));

    /** Where a cell's block state comes from: null when its chunk is not loaded. */
    public interface Source {
        BlockState at(BlockPos pos);
    }

    private HullWater() {
    }

    /** The flooding code of {@code state} at {@code pos} (read through {@code level} for its shape). */
    public static byte code(BlockState state, BlockGetter level, BlockPos pos) {
        if (state.isAir()) {
            return Flooding.EMPTY;
        }
        if (state.is(WATERTIGHT)) {
            boolean open = state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN);
            return open ? Flooding.OPEN : Flooding.TIGHT;
        }
        return state.isCollisionShapeFullBlock(level, pos) ? Flooding.TIGHT : Flooding.OPEN;
    }

    /** The grid of a ship whose plot starts at {@code origin} and is {@code size} large, or null while not loaded. */
    public static Flooding.Grid read(BlockGetter level, Source source, Cell origin, Cell size) {
        Flooding.Grid grid = new Flooding.Grid(size.x(), size.y(), size.z());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < grid.sx(); x++) {
            for (int z = 0; z < grid.sz(); z++) {
                for (int y = 0; y < grid.sy(); y++) {
                    p.set(origin.x() + x, origin.y() + y, origin.z() + z);
                    BlockState state = source.at(p);
                    if (state == null) {
                        return null;
                    }
                    grid.set(x, y, z, code(state, level, p));
                }
            }
        }
        return grid;
    }
}
