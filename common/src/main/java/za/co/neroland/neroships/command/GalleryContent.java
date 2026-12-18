package za.co.neroland.neroships.command;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import za.co.neroland.neroships.block.NameplateBlockEntity;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.registry.ModItems;

/**
 * Builds the gallery's content wall ({@link GalleryContentLayout}) on the quay {@link GalleryCommands} has laid:
 * the back walls, every block once facing the walkway, the items in frames and a label per group. Everything it
 * places lies inside the gallery's footprint, and every entity carries {@link GalleryLayout#ENTITY_TAG}, so the
 * gallery's clear removes it all.
 */
final class GalleryContent {

    /** The line the gallery's nameplates carry. */
    static final String NAMEPLATE_TEXT = "NeroShips";

    private GalleryContent() {
    }

    static void build(ServerLevel level, BlockPos origin) {
        BlockState wall = Blocks.SPRUCE_PLANKS.defaultBlockState();
        for (int column = 0; column < GalleryContentLayout.COLUMNS; column++) {
            int x = GalleryContentLayout.wallX(column);
            for (int dz = GalleryLayout.MIN_Z; dz <= GalleryLayout.MAX_Z; dz++) {
                for (int dy = 0; dy < GalleryContentLayout.WALL_HEIGHT; dy++) {
                    GalleryCommands.write(level, origin.offset(x, dy, dz), wall);
                }
            }
        }
        for (GalleryContentLayout.Exhibit exhibit : GalleryContentLayout.EXHIBITS) {
            BlockPos pos = exhibit.at().at(origin);
            if (exhibit.item()) {
                ItemFrame frame = new ItemFrame(level, pos, Direction.EAST);
                frame.setItem(new ItemStack(ModItems.item(exhibit.id())), false);
                frame.addTag(GalleryLayout.ENTITY_TAG);
                level.addFreshEntity(frame);
            } else {
                place(level, pos, exhibit);
            }
        }
        for (GalleryLayout.Label label : GalleryContentLayout.LABELS) {
            GalleryCommands.label(level, label.at().at(origin), label.key());
        }
    }

    private static void place(ServerLevel level, BlockPos pos, GalleryContentLayout.Exhibit exhibit) {
        BlockState state = ModBlocks.block(exhibit.id()).defaultBlockState();
        Direction facing = exhibit.archetype().equals("two_cell") ? Direction.NORTH : Direction.EAST;
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }
        if (state.hasProperty(BlockStateProperties.ATTACH_FACE)) {
            state = state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL);
        }
        if (state.hasProperty(BlockStateProperties.LIT)) {
            state = state.setValue(BlockStateProperties.LIT, true);
        }
        if (state.hasProperty(BlockStateProperties.BED_PART)) {
            GalleryCommands.write(level, pos, state.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
            GalleryCommands.write(level, pos.relative(facing),
                    state.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        } else if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            GalleryCommands.write(level, pos,
                    state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
            GalleryCommands.write(level, pos.above(),
                    state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        } else {
            GalleryCommands.write(level, pos, state);
        }
        // A nameplate is shown lettered (world text, no player in it).
        if (level.getBlockEntity(pos) instanceof NameplateBlockEntity plate) {
            plate.setText(NAMEPLATE_TEXT);
        }
    }
}
