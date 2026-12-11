package za.co.neroland.neroships.command.fixture;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.command.fixture.ShipPlan.Facing;
import za.co.neroland.neroships.command.fixture.ShipPlan.Part;
import za.co.neroland.neroships.command.fixture.ShipPlan.Piece;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.transfer.BlockMoves;

/**
 * The blocks a {@link ShipPlan} is built from: vanilla blocks only (and the Ship Helm), chosen per part by a
 * {@link Style}. Swapping a style restyles a ship without touching its plan. Each block's mass class in the
 * {@code neroships:mass/*} tags matches its part's, so the plan's estimates hold.
 */
public final class FixturePalette {

    /** The structural blocks of one ship. */
    public record Style(Block hull, Block trim, Block deck, Block wall, Block roof, Block mast, Block sail) {
    }

    public static Style coaster() {
        return new Style(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS,
                Blocks.SPRUCE_SLAB, Blocks.SPRUCE_LOG, Blocks.WOOL.white());
    }

    public static Style tallShip() {
        return new Style(Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.SPRUCE_PLANKS,
                Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB, Blocks.SPRUCE_LOG, Blocks.WOOL.white());
    }

    public static Style steamer() {
        return new Style(Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_PLANKS, Blocks.BIRCH_PLANKS,
                Blocks.BIRCH_SLAB, Blocks.SPRUCE_LOG, Blocks.WOOL.white());
    }

    private FixturePalette() {
    }

    /** The block for one piece. */
    public static BlockState stateFor(Piece piece, Style style) {
        Direction facing = direction(piece.facing());
        return switch (piece.part()) {
            case HULL -> style.hull().defaultBlockState();
            case HULL_TRIM -> axis(style.trim().defaultBlockState(), Direction.Axis.X);
            case DECK -> style.deck().defaultBlockState();
            case KEEL -> axis(style.mast().defaultBlockState(), Direction.Axis.X);
            case BEAM, MAST -> style.mast().defaultBlockState();
            case WALL -> style.wall().defaultBlockState();
            case ROOF -> style.roof().defaultBlockState();
            case WINDOW -> Blocks.GLASS_PANE.defaultBlockState();
            case RAIL, YARD -> Blocks.SPRUCE_FENCE.defaultBlockState();
            case SAIL -> style.sail().defaultBlockState();
            case LADDER -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
            case LIGHT -> Blocks.GLOWSTONE.defaultBlockState();
            case LANTERN -> Blocks.LANTERN.defaultBlockState();
            case CHEST -> Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
            case BARREL -> Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
            case TABLE -> Blocks.CRAFTING_TABLE.defaultBlockState();
            case FURNACE -> Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, facing);
            case BOILER -> Blocks.IRON_BLOCK.defaultBlockState();
            case FUNNEL -> Blocks.BRICKS.defaultBlockState();
            case BALLAST -> Blocks.COBBLESTONE.defaultBlockState();
            case BILGE -> Blocks.HAY_BLOCK.defaultBlockState();
            case HELM -> ModBlocks.SHIP_HELM.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, facing);
        };
    }

    private static BlockState axis(BlockState state, Direction.Axis axis) {
        return state.hasProperty(RotatedPillarBlock.AXIS) ? state.setValue(RotatedPillarBlock.AXIS, axis) : state;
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
     * is written without side effects, chests and barrels get a little cargo, and neighbours are settled once at the end
     * (so fences, panes and rails join up). Returns every cell placed.
     */
    public static List<BlockPos> build(ServerLevel level, BlockPos origin, ShipPlan plan, Style style) {
        List<BlockPos> placed = new ArrayList<>(plan.cells().size());
        for (Map.Entry<Cell, Piece> e : plan.cells().entrySet()) {
            Cell c = e.getKey();
            BlockPos pos = origin.offset(c.x(), c.y(), c.z());
            if (level.getBlockEntity(pos) != null) {
                BlockMoves.emptyContainer(level, pos);
            }
            level.setBlock(pos, stateFor(e.getValue(), style), BlockMoves.MOVE_FLAGS);
            placed.add(pos);
        }
        int n = 0;
        for (Map.Entry<Cell, Piece> e : plan.cells().entrySet()) {
            if (e.getValue().part() == Part.CHEST || e.getValue().part() == Part.BARREL) {
                Cell c = e.getKey();
                stock(level.getBlockEntity(origin.offset(c.x(), c.y(), c.z())), n++);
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
