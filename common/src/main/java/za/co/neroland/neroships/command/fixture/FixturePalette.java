package za.co.neroland.neroships.command.fixture;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ObjIntConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.DriveBlockEntity;
import za.co.neroland.neroships.command.fixture.ShipPlan.Facing;
import za.co.neroland.neroships.command.fixture.ShipPlan.Part;
import za.co.neroland.neroships.command.fixture.ShipPlan.Piece;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.transfer.BlockMoves;

/**
 * Turns a {@link ShipPlan}'s parts into block states through its {@link FixtureStyle}: NeroShips blocks by content id
 * (through {@link ModBlocks}), vanilla blocks through the block registry. A part's facing sets the block's
 * {@code facing}, if it has one; keels and hull trim lie along the ship, yards and sails across it.
 */
public final class FixturePalette {

    private FixturePalette() {
    }

    /** The block for one piece of a ship built in {@code style}. */
    public static BlockState stateFor(Piece piece, FixtureStyle style) {
        BlockState state = block(style.of(piece.part()).block()).defaultBlockState();
        state = switch (piece.part()) {
            case KEEL, HULL_TRIM -> with(state, "axis", Direction.Axis.X);
            case YARD, SAIL -> with(state, "axis", Direction.Axis.Z);
            default -> state;
        };
        if (style.dye() != null && (piece.part() == Part.SAIL || piece.part() == Part.PENNANT)) {
            state = with(state, "color", DyeColor.byName(style.dye(), DyeColor.WHITE));
        }
        if (piece.facing() != Facing.NONE) {
            state = with(state, "facing", direction(piece.facing()));
        }
        return state;
    }

    /** A block by id: NeroShips' own through {@link ModBlocks}, any other through the registry. */
    static Block block(String id) {
        String own = NeroShipsCommon.MOD_ID + ":";
        if (id.startsWith(own)) {
            return ModBlocks.block(id.substring(own.length()));
        }
        return BuiltInRegistries.BLOCK.getOptional(Identifier.parse(id))
                .orElseThrow(() -> new IllegalArgumentException("no block " + id));
    }

    /** Sets the property called {@code name} to {@code value} where the block has it and allows that value. */
    private static BlockState with(BlockState state, String name, Object value) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals(name) && property.getValueClass().isInstance(value)) {
                return set(state, property, value);
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState set(BlockState state, Property<T> property, Object value) {
        T v = property.getValueClass().cast(value);
        return property.getPossibleValues().contains(v) ? state.setValue(property, v) : state;
    }

    private static Direction direction(Facing facing) {
        return switch (facing) {
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
            case EAST, NONE -> Direction.EAST;
        };
    }

    /**
     * Builds {@code plan} with its ship-space origin (stern, north side, keel) at {@code origin}, bow east. Every part
     * is written without side effects, crates and barrel racks get a little cargo, Lift and Star Drives a full charge,
     * and neighbours are settled once at the end (so fences, panes and rails join up). Returns every cell placed.
     */
    public static List<BlockPos> build(ServerLevel level, BlockPos origin, ShipPlan plan) {
        return build(level, origin, plan, FixturePalette::stock);
    }

    /** {@link #build(ServerLevel, BlockPos, ShipPlan)} with {@code cargo} for each crate and rack and its number. */
    public static List<BlockPos> build(ServerLevel level, BlockPos origin, ShipPlan plan,
            ObjIntConsumer<BlockEntity> cargo) {
        List<BlockPos> placed = new ArrayList<>(plan.cells().size());
        for (Map.Entry<Cell, Piece> e : plan.cells().entrySet()) {
            Cell c = e.getKey();
            BlockPos pos = origin.offset(c.x(), c.y(), c.z());
            if (level.getBlockEntity(pos) != null) {
                BlockMoves.emptyContainer(level, pos);
            }
            level.setBlock(pos, stateFor(e.getValue(), plan.style()), BlockMoves.MOVE_FLAGS);
            placed.add(pos);
        }
        int n = 0;
        for (Map.Entry<Cell, Piece> e : plan.cells().entrySet()) {
            if ((e.getValue().part() == Part.DRIVE || e.getValue().part() == Part.STAR_DRIVE)
                    && level.getBlockEntity(origin.offset(e.getKey().x(), e.getKey().y(), e.getKey().z()))
                    instanceof DriveBlockEntity drive) {
                drive.add(drive.capacity());
            }
            if (e.getValue().part() == Part.CHEST || e.getValue().part() == Part.BARREL) {
                Cell c = e.getKey();
                cargo.accept(level.getBlockEntity(origin.offset(c.x(), c.y(), c.z())), n++);
            }
        }
        BlockMoves.settle(level, placed);
        return placed;
    }

    /** Two stacks of plain cargo, varied by the container's number. */
    private static void stock(BlockEntity be, int n) {
        if (be instanceof Container container) {
            ItemStack[] goods = {new ItemStack(Items.WHEAT, 64), new ItemStack(Items.OAK_LOG, 32),
                    new ItemStack(Items.COAL, 48), new ItemStack(Items.IRON_INGOT, 16)};
            container.setItem(0, goods[n % goods.length].copy());
            container.setItem(1, goods[(n + 1) % goods.length].copy());
            be.setChanged();
        }
    }
}
