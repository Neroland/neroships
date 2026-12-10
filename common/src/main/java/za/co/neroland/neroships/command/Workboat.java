package za.co.neroland.neroships.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.ship.transfer.BlockMoves;

/**
 * The workboat test fixture: an 11 by 5 plank deck carrying a Ship Helm (bow east), a chest with known items, a
 * furnace with fuel and ore (it lights on its first tick), and a lever powering a redstone lamp through one redstone
 * dust. Built by {@code /neroships gallery} and by the GameTests. The deck is at the origin's Y; the fittings stand on
 * it, so every block is connected to the helm by faces.
 */
public final class Workboat {

    public static final int LENGTH = 11;
    public static final int WIDTH = 5;
    /** Deck plus one layer of fittings. */
    public static final int HEIGHT = 2;

    public static final BlockPos HELM = new BlockPos(2, 1, 2);
    public static final BlockPos CHEST = new BlockPos(5, 1, 1);
    public static final BlockPos FURNACE = new BlockPos(5, 1, 3);
    public static final BlockPos LEVER = new BlockPos(8, 1, 1);
    public static final BlockPos DUST = new BlockPos(8, 1, 2);
    public static final BlockPos LAMP = new BlockPos(8, 1, 3);

    private Workboat() {
    }

    /** The chest's known contents, slot by slot. */
    public static List<Slot> chestItems() {
        return List.of(new Slot(0, new ItemStack(Items.OAK_PLANKS, 32)), new Slot(4, new ItemStack(Items.IRON_INGOT, 5)),
                new Slot(13, new ItemStack(Items.DIAMOND, 1)), new Slot(26, new ItemStack(Items.COAL, 16)));
    }

    /** The furnace's contents: ore in the input slot, coal in the fuel slot. */
    public static List<Slot> furnaceItems() {
        return List.of(new Slot(0, new ItemStack(Items.RAW_IRON, 8)), new Slot(1, new ItemStack(Items.COAL, 8)));
    }

    /** One container slot and what goes in it. */
    public record Slot(int index, ItemStack stack) {
    }

    /**
     * The first cell in or around the fixture's footprint that is not air: the footprint plus a one-block margin on
     * every side and below, so the hull touches nothing else. Empty when the place is clear.
     */
    public static Optional<BlockPos> firstObstacle(ServerLevel level, BlockPos origin) {
        for (int x = -1; x <= LENGTH; x++) {
            for (int y = -1; y <= HEIGHT; y++) {
                for (int z = -1; z <= WIDTH; z++) {
                    BlockPos p = origin.offset(x, y, z);
                    if (!level.getBlockState(p).isAir()) {
                        return Optional.of(p);
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** Builds the fixture with its deck's north-west corner at {@code origin}. Returns every cell it placed. */
    public static List<BlockPos> build(ServerLevel level, BlockPos origin) {
        List<BlockPos> placed = new ArrayList<>();
        BlockState deck = Blocks.OAK_PLANKS.defaultBlockState();
        for (int x = 0; x < LENGTH; x++) {
            for (int z = 0; z < WIDTH; z++) {
                placed.add(set(level, origin.offset(x, 0, z), deck));
            }
        }
        placed.add(set(level, origin.offset(HELM), ModBlocks.SHIP_HELM.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.EAST)));
        placed.add(set(level, origin.offset(CHEST), Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH)));
        placed.add(set(level, origin.offset(FURNACE), Blocks.FURNACE.defaultBlockState()
                .setValue(AbstractFurnaceBlock.FACING, Direction.SOUTH)));
        placed.add(set(level, origin.offset(LAMP), Blocks.REDSTONE_LAMP.defaultBlockState()
                .setValue(RedstoneLampBlock.LIT, true)));
        placed.add(set(level, origin.offset(DUST), Blocks.REDSTONE_WIRE.defaultBlockState()));
        placed.add(set(level, origin.offset(LEVER), Blocks.LEVER.defaultBlockState()
                .setValue(LeverBlock.FACE, AttachFace.FLOOR)
                .setValue(LeverBlock.FACING, Direction.SOUTH)
                .setValue(LeverBlock.POWERED, true)));
        fill(level.getBlockEntity(origin.offset(CHEST)), chestItems());
        fill(level.getBlockEntity(origin.offset(FURNACE)), furnaceItems());
        // Settle once more so the dust's connections and the lamp's light are the steady state a transfer keeps.
        BlockMoves.settle(level, placed);
        return placed;
    }

    /**
     * Removes what is left of the fixture at {@code origin}: only cells that still hold the block the fixture put there
     * (so a build that has since taken the place is left alone). Containers are emptied first, nothing drops, and the
     * neighbours are updated once at the end.
     */
    public static void clear(ServerLevel level, BlockPos origin) {
        List<BlockPos> cleared = new ArrayList<>();
        for (int y = HEIGHT - 1; y >= 0; y--) {
            for (int x = 0; x < LENGTH; x++) {
                for (int z = 0; z < WIDTH; z++) {
                    BlockPos p = origin.offset(x, y, z);
                    Block expected = expectedBlock(new BlockPos(x, y, z));
                    if (expected != null && level.getBlockState(p).is(expected)) {
                        BlockMoves.remove(level, p, Blocks.AIR.defaultBlockState());
                        cleared.add(p);
                    }
                }
            }
        }
        BlockMoves.settle(level, cleared);
    }

    /** The block the fixture places at a relative cell, or {@code null} where it places nothing. */
    static Block expectedBlock(BlockPos rel) {
        if (rel.getY() == 0) {
            return Blocks.OAK_PLANKS;
        }
        if (rel.equals(HELM)) {
            return ModBlocks.SHIP_HELM.get();
        }
        if (rel.equals(CHEST)) {
            return Blocks.CHEST;
        }
        if (rel.equals(FURNACE)) {
            return Blocks.FURNACE;
        }
        if (rel.equals(LEVER)) {
            return Blocks.LEVER;
        }
        if (rel.equals(DUST)) {
            return Blocks.REDSTONE_WIRE;
        }
        if (rel.equals(LAMP)) {
            return Blocks.REDSTONE_LAMP;
        }
        return null;
    }

    private static BlockPos set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
        return pos;
    }

    private static void fill(BlockEntity be, List<Slot> slots) {
        if (be instanceof Container container) {
            for (Slot s : slots) {
                container.setItem(s.index(), s.stack().copy());
            }
            be.setChanged();
        }
    }
}
