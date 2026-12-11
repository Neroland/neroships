package za.co.neroland.neroships.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.command.GalleryCommands;
import za.co.neroland.neroships.command.GalleryFleetLayout;
import za.co.neroland.neroships.command.GalleryLayout;
import za.co.neroland.neroships.block.ShipHelmBlock;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * {@code /neroships gallery} end to end, on the empty {@code gallery_yard} structure (102 x 39 x 53, the harbour and the
 * fleet basin together): the build lays the harbour, sets the moored workboat, launches and turns the second one and
 * labels them, and lays the fleet basin with its three multi-deck ships, which launch one after the other over the
 * next ticks; once all three are afloat each has its name and weight label and the heavier ships draw deeper. The clear
 * then takes the fleet off and moors the workboat back, leaving every cell of both footprints empty, with no ship
 * record, label or dropped item left; a second clear is refused. Runs in the {@code sliced_transfers} batch.
 */
final class GalleryTests {

    /** The gallery origin inside the yard: the whole footprint, harbour and fleet, fits in the structure. */
    private static final BlockPos ORIGIN = new BlockPos(16, 11, 50);
    /** The three fleet ships, in build order (coaster, tall ship, steamer). */
    private static final int FLEET = 3;

    private GalleryTests() {
    }

    static void galleryBuildsAndClears(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos origin = helper.absolutePos(ORIGIN);
        ShipStore store = ShipStore.get(server);
        int[] id = {0};

        Steps.of(helper).then(() -> {
            if (!Steps.idle(server)) {
                return false;
            }
            if (store.gallery().isPresent()) {
                helper.fail("a gallery already existed");
            }
            GalleryCommands.Outcome built = GalleryCommands.build(level, origin);
            helper.assertTrue(built.ok(), "build refused: " + built.message().getString());
            helper.assertTrue(level.getBlockState(origin.below()).is(Blocks.STONE_BRICKS), "the origin is on the quay");
            BlockPos basin = origin.offset(0, GalleryLayout.FLOOR_Y, -12);
            helper.assertTrue(level.getBlockState(basin).is(Blocks.WATER)
                    && level.getBlockState(basin.below(2)).is(Blocks.WATER)
                    && level.getBlockState(basin.below(3)).is(Blocks.STONE), "the basin is water three deep on stone");
            helper.assertTrue(level.getBlockState(GalleryLayout.helmOf(GalleryLayout.MOORED_BOAT).at(origin))
                    .getBlock() instanceof ShipHelmBlock, "the moored workboat has its helm");

            id[0] = store.gallery().map(ShipStore.GallerySite::ship).orElse(0);
            ShipRecord ship = store.ship(id[0]).orElse(null);
            helper.assertTrue(ship != null && ship.state() == ShipLifecycle.AFLOAT, "the gallery ship should be afloat");
            BlockPos helm = GalleryLayout.helmOf(GalleryLayout.AFLOAT_BOAT).at(origin);
            ShipPose pose = ship.pose();
            helper.assertTrue(pose.x() == helm.getX() + 0.5 && pose.z() == helm.getZ() + 0.5
                    && pose.yaw() == GalleryLayout.AFLOAT_TURNS * 90.0, "the gallery ship is turned at its slot");
            for (GalleryLayout.Offset cell : GalleryLayout.boatCells(GalleryLayout.AFLOAT_BOAT, 0)) {
                helper.assertTrue(level.getBlockState(cell.at(origin)).isAir(), "the launch left a block at " + cell);
            }
            return true;
        }).then(() -> {
            // The fleet launches one ship after the other; wait until all three are afloat.
            ShipStore.GallerySite site = store.gallery().orElse(null);
            helper.assertTrue(site != null, "the gallery site must stay recorded");
            return site.fleet().size() == FLEET && Steps.idle(server);
        }).then(() -> {
            List<Integer> fleet = store.gallery().orElseThrow().fleet();
            List<GalleryFleetLayout.Slot> slots = GalleryFleetLayout.slots();
            double lastTonnes = 0;
            double lastDraft = 0;
            for (int i = 0; i < FLEET; i++) {
                ShipRecord ship = store.ship(fleet.get(i)).orElse(null);
                helper.assertTrue(ship != null && ship.state() == ShipLifecycle.AFLOAT, "fleet ship " + i
                        + " must be afloat");
                ShipBuoyancy.State s = ShipBuoyancy.of(level, ship);
                helper.assertTrue(s != null && !s.overloaded(), "fleet ship " + i + " must float");
                helper.assertTrue(s.tonnes() > lastTonnes && s.draft() > lastDraft, "fleet ship " + i
                        + " must be heavier and draw deeper than the one before");
                lastTonnes = s.tonnes();
                lastDraft = s.draft();
                for (GalleryLayout.Offset cell : slots.get(i).cells()) {
                    BlockState left = level.getBlockState(cell.at(origin));
                    helper.assertTrue(left.isAir() || left.is(Blocks.WATER), "fleet ship " + i
                            + " left a block at " + cell);
                }
            }
            helper.assertTrue(labels(level, origin).size() == GalleryLayout.LABELS.size() + 2 * FLEET,
                    "every label is up");
            return true;
        }).then(() -> {
            if (!Steps.idle(server)) {
                return false;
            }
            List<Integer> fleet = store.gallery().orElseThrow().fleet();
            GalleryCommands.Outcome cleared = GalleryCommands.clear(server);
            helper.assertTrue(cleared.ok(), "clear refused: " + cleared.message().getString());
            helper.assertTrue(store.ship(id[0]).isEmpty(), "the gallery ship must be moored and gone");
            for (int fleetId : fleet) {
                helper.assertTrue(store.ship(fleetId).isEmpty(), "fleet ship " + fleetId + " must be gone");
            }
            helper.assertTrue(store.gallery().isEmpty(), "the gallery site must be forgotten");
            helper.assertTrue(store.journal().isEmpty(), "no journal entry may stay open");
            assertAir(helper, level, origin, GalleryLayout.MIN_X, GalleryLayout.MAX_X, GalleryLayout.BED_Y,
                    GalleryLayout.CLEAR_TOP_Y, GalleryLayout.MIN_Z, GalleryLayout.MAX_Z);
            assertAir(helper, level, origin, GalleryFleetLayout.MIN_X, GalleryFleetLayout.MAX_X,
                    GalleryFleetLayout.BED_Y, GalleryFleetLayout.CLEAR_TOP_Y, GalleryFleetLayout.MIN_Z,
                    GalleryFleetLayout.MAX_Z);
            helper.assertTrue(labels(level, origin).isEmpty(), "every label must be removed");
            ShipTransferTests.assertNoDrops(helper, level);
            helper.assertFalse(GalleryCommands.clear(server).ok(), "a second clear must be refused");
            return true;
        }).start();
    }

    private static void assertAir(GameTestHelper helper, ServerLevel level, BlockPos origin, int minX, int maxX,
            int minY, int maxY, int minZ, int maxZ) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = minY; dy <= maxY; dy++) {
            for (int dx = minX; dx <= maxX; dx++) {
                for (int dz = minZ; dz <= maxZ; dz++) {
                    if (!level.getBlockState(cursor.setWithOffset(origin, dx, dy, dz)).isAir()) {
                        helper.fail("clear left a block at offset " + dx + " " + dy + " " + dz);
                    }
                }
            }
        }
    }

    /** Every gallery label over the whole footprint. */
    private static List<ArmorStand> labels(ServerLevel level, BlockPos origin) {
        AABB box = new AABB(origin.getX() + GalleryLayout.MIN_X, origin.getY() + GalleryFleetLayout.BED_Y,
                origin.getZ() + GalleryLayout.WHOLE_MIN_Z, origin.getX() + GalleryLayout.WHOLE_MAX_X + 1,
                origin.getY() + GalleryFleetLayout.CLEAR_TOP_Y + 1, origin.getZ() + GalleryLayout.MAX_Z + 1);
        return level.getEntitiesOfClass(ArmorStand.class, box, e -> e.entityTags().contains(GalleryLayout.ENTITY_TAG));
    }
}
