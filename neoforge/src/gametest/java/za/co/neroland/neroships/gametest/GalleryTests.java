package za.co.neroland.neroships.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.command.GalleryCommands;
import za.co.neroland.neroships.command.GalleryContentLayout;
import za.co.neroland.neroships.command.GalleryLayout;
import za.co.neroland.neroships.block.ShipHelmBlock;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * {@code /neroships gallery} end to end, on the empty {@code gallery_yard} structure: the build lays the harbour,
 * sets the moored workboat, launches and turns the second one, labels them and puts up the content wall (every
 * block, and every item in a frame); the clear moors that ship back and leaves every cell of the footprint empty, with
 * no ship record, label, frame or dropped item left; a second clear is refused.
 */
final class GalleryTests {

    /** The gallery origin inside the yard: the whole footprint fits in the structure. */
    private static final BlockPos ORIGIN = new BlockPos(40, 6, 25);

    private GalleryTests() {
    }

    static void galleryBuildsAndClears(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        ShipStore store = ShipStore.get(server);
        if (store.gallery().isPresent()) {
            helper.fail("a gallery already existed");
            return;
        }
        BlockPos origin = helper.absolutePos(ORIGIN);

        GalleryCommands.Outcome built = GalleryCommands.build(level, origin);
        if (!built.ok()) {
            helper.fail("build refused: " + built.message().getString());
            return;
        }
        helper.assertTrue(level.getBlockState(origin.below()).is(Blocks.STONE_BRICKS), "the origin is on the quay");
        BlockPos basin = origin.offset(0, GalleryLayout.FLOOR_Y, -12);
        helper.assertTrue(level.getBlockState(basin).is(Blocks.WATER)
                && level.getBlockState(basin.below(2)).is(Blocks.WATER)
                && level.getBlockState(basin.below(3)).is(Blocks.STONE), "the basin is water three deep on stone");
        helper.assertTrue(level.getBlockState(GalleryLayout.helmOf(GalleryLayout.MOORED_BOAT).at(origin)).getBlock()
                instanceof ShipHelmBlock, "the moored workboat has its helm");

        int id = store.gallery().map(ShipStore.GallerySite::ship).orElse(0);
        ShipRecord ship = store.ship(id).orElse(null);
        if (ship == null || ship.state() != ShipLifecycle.AFLOAT) {
            helper.fail("the gallery ship should be afloat");
            return;
        }
        BlockPos helm = GalleryLayout.helmOf(GalleryLayout.AFLOAT_BOAT).at(origin);
        ShipPose pose = ship.pose();
        helper.assertTrue(pose.x() == helm.getX() + 0.5 && pose.z() == helm.getZ() + 0.5
                && pose.yaw() == GalleryLayout.AFLOAT_TURNS * 90.0, "the gallery ship is turned at its slot");
        for (GalleryLayout.Offset cell : GalleryLayout.boatCells(GalleryLayout.AFLOAT_BOAT, 0)) {
            helper.assertTrue(level.getBlockState(cell.at(origin)).isAir(), "the launch left a block at " + cell);
        }
        helper.assertTrue(labels(level, origin).size()
                == GalleryLayout.LABELS.size() + GalleryContentLayout.LABELS.size(), "every label is up");
        int frames = 0;
        for (GalleryContentLayout.Exhibit exhibit : GalleryContentLayout.EXHIBITS) {
            BlockPos at = exhibit.at().at(origin);
            if (exhibit.item()) {
                frames++;
            } else {
                helper.assertTrue(level.getBlockState(at).is(ModBlocks.block(exhibit.id())),
                        "the content wall shows " + exhibit.id());
            }
        }
        helper.assertTrue(itemFrames(level, origin).size() == frames, "every item hangs in a frame");

        GalleryCommands.Outcome cleared = GalleryCommands.clear(server);
        if (!cleared.ok()) {
            helper.fail("clear refused: " + cleared.message().getString());
            return;
        }
        helper.assertTrue(store.ship(id).isEmpty(), "the gallery ship must be moored and gone");
        helper.assertTrue(store.gallery().isEmpty(), "the gallery site must be forgotten");
        helper.assertTrue(store.journal().isEmpty(), "no journal entry may stay open");
        for (int dy = GalleryLayout.BED_Y; dy <= GalleryLayout.CLEAR_TOP_Y; dy++) {
            for (int dx = GalleryLayout.MIN_X; dx <= GalleryLayout.MAX_X; dx++) {
                for (int dz = GalleryLayout.MIN_Z; dz <= GalleryLayout.MAX_Z; dz++) {
                    if (!level.getBlockState(origin.offset(dx, dy, dz)).isAir()) {
                        helper.fail("clear left a block at offset " + dx + " " + dy + " " + dz);
                        return;
                    }
                }
            }
        }
        helper.assertTrue(labels(level, origin).isEmpty(), "every label must be removed");
        helper.assertTrue(tagged(level, origin).isEmpty(), "every gallery entity must be removed");
        ShipTransferTests.assertNoDrops(helper, level);

        helper.assertFalse(GalleryCommands.clear(server).ok(), "a second clear must be refused");
        helper.succeed();
    }

    private static List<ArmorStand> labels(ServerLevel level, BlockPos origin) {
        return level.getEntitiesOfClass(ArmorStand.class, footprint(origin),
                e -> e.entityTags().contains(GalleryLayout.ENTITY_TAG));
    }

    private static List<ItemFrame> itemFrames(ServerLevel level, BlockPos origin) {
        return level.getEntitiesOfClass(ItemFrame.class, footprint(origin),
                e -> e.entityTags().contains(GalleryLayout.ENTITY_TAG) && !e.getItem().isEmpty());
    }

    private static List<Entity> tagged(ServerLevel level, BlockPos origin) {
        return level.getEntitiesOfClass(Entity.class, footprint(origin),
                e -> e.entityTags().contains(GalleryLayout.ENTITY_TAG));
    }

    /** The gallery's footprint and the layers it uses, one block wider each way. */
    private static AABB footprint(BlockPos origin) {
        return new AABB(origin.getX() + GalleryLayout.MIN_X, origin.getY() + GalleryLayout.BED_Y,
                origin.getZ() + GalleryLayout.MIN_Z, origin.getX() + GalleryLayout.MAX_X + 1,
                origin.getY() + GalleryLayout.CLEAR_TOP_Y + 1, origin.getZ() + GalleryLayout.MAX_Z + 1).inflate(1.0);
    }
}
