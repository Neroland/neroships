package za.co.neroland.neroships.command;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.FittingBlock;
import za.co.neroland.neroships.command.GalleryLayout.Kind;
import za.co.neroland.neroships.command.GalleryLayout.Offset;
import za.co.neroland.neroships.command.fixture.FixturePalette;
import za.co.neroland.neroships.server.ServerShipBodies;
import za.co.neroland.neroships.command.fixture.ShipPlan;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.storage.PlotChunks;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.BlockMoves;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * The gallery's fleet: the deep basin of {@link GalleryFleetLayout}, its three multi-deck ships, the holed launch and
 * the airship (docked in the air at its tower once it is launched),
 * each launched through the normal journalled (and, for a large hull, sliced) launch, one after the other, labelled
 * with its name and, once afloat, the weight and draft the server counted. The fleet ships are recorded on the gallery
 * site; {@code gallery clear} removes them (their records and their storage plots) and wipes the basin back to air.
 */
public final class GalleryFleet {

    private GalleryFleet() {
    }

    /** Builds the basin and the ships, then starts launching them in turn. */
    static void build(ServerLevel level, BlockPos origin) {
        placeShell(level, origin);
        placeTower(level, origin);
        List<GalleryFleetLayout.Slot> slots = GalleryFleetLayout.slots();
        for (GalleryFleetLayout.Slot slot : slots) {
            FixturePalette.build(level, slot.corner().at(origin), slot.plan());
            GalleryCommands.label(level, slot.label().at(origin), slot.plan().key());
        }
        GalleryCreatures.build(level, origin);
        launchFrom(level, origin, slots, 0);
    }

    /** Launches ship {@code index}; when it is afloat, labels it and launches the next. */
    private static void launchFrom(ServerLevel level, BlockPos origin, List<GalleryFleetLayout.Slot> slots,
            int index) {
        if (index >= slots.size()) {
            return;
        }
        GalleryFleetLayout.Slot slot = slots.get(index);
        BlockPos helm = slot.helm().at(origin);
        ShipTransfer.launch(level, helm, ShipTransfer.StopAt.NONE, null, result -> {
            if (!result.ok() || result.shipId() <= 0) {
                NeroShipsCommon.LOGGER.warn("[NeroShips] gallery fleet ship {} was not launched", index + 1);
                return;
            }
            MinecraftServer server = level.getServer();
            ShipStore store = ShipStore.get(server);
            Optional<ShipStore.GallerySite> site = store.gallery();
            if (site.isEmpty()) {
                return;
            }
            store.setGallery(site.get().withFleetShip(result.shipId()));
            refill(level, origin, slot);
            store.ship(result.shipId()).ifPresent(ship -> labelWeight(level, origin, slot, ship));
            if (slot.plan().has(ShipPlan.Part.DRIVE)) {
                if (level.getBlockEntity(GalleryFleetLayout.towerMarker().at(origin))
                        instanceof BerthMarkerBlockEntity marker) {
                    ShipSailing.dockAt(server, result.shipId(), marker.berth());
                }
            }
            if (slot.plan().has(ShipPlan.Part.CANNON)) {
                store.ship(result.shipId()).ifPresent(ship -> {
                    ShipBuoyancy.State s = ShipBuoyancy.of(level, ship);
                    double rest = s == null ? Double.NaN : ShipBuoyancy.restY(ship, s);
                    GalleryCreatures.crew(level, origin, slot, Double.isNaN(rest) ? 0
                            : rest - slot.helm().at(origin).getY() - 0.5);
                });
            }
            launchFrom(level, origin, slots, index + 1);
        });
    }

    /** The second label line: the weight and draft the server counted for the ship now afloat. */
    private static void labelWeight(ServerLevel level, BlockPos origin, GalleryFleetLayout.Slot slot,
            ShipRecord ship) {
        ShipBuoyancy.State s = ShipBuoyancy.of(level, ship);
        double tonnes = s == null ? slot.plan().tonnes(0, 1.0) : s.tonnes();
        double draft = s == null ? slot.plan().floating(0).draft() : s.draft();
        GalleryCommands.label(level, slot.label().plus(0, -1, 0).at(origin), Component.translatable(
                "neroships.gallery.fleet.weight", String.format(Locale.ROOT, "%.0f", tonnes),
                String.format(Locale.ROOT, "%.1f", draft)));
    }

    /** Puts the basin's water back where the launched hull stood below the surface. */
    private static void refill(ServerLevel level, BlockPos origin, GalleryFleetLayout.Slot slot) {
        BlockState water = Blocks.WATER.defaultBlockState();
        for (Offset c : slot.cells()) {
            if (c.dy() <= GalleryLayout.FLOOR_Y && GalleryFleetLayout.shell(c.dx(), c.dy(), c.dz()) == Kind.WATER) {
                BlockPos pos = c.at(origin);
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, water, BlockMoves.MOVE_FLAGS);
                }
            }
        }
    }

    private static void placeShell(ServerLevel level, BlockPos origin) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = GalleryFleetLayout.CLEAR_TOP_Y; dy >= GalleryFleetLayout.BED_Y; dy--) {
            for (int dx = GalleryFleetLayout.MIN_X; dx <= GalleryFleetLayout.MAX_X; dx++) {
                for (int dz = GalleryFleetLayout.MIN_Z; dz <= GalleryFleetLayout.MAX_Z; dz++) {
                    BlockState state = stateFor(GalleryFleetLayout.shell(dx, dy, dz));
                    if (state != null) {
                        write(level, cursor.setWithOffset(origin, dx, dy, dz), state);
                    }
                }
            }
        }
    }

    /** The airship's tower: its stone, the ladder up it and the Berth Marker on top. */
    private static void placeTower(ServerLevel level, BlockPos origin) {
        Offset marker = GalleryFleetLayout.towerMarker();
        for (int dx = marker.dx() - 2; dx <= marker.dx() + 2; dx++) {
            for (int dy = GalleryLayout.FLOOR_Y + 1; dy < marker.dy(); dy++) {
                for (int dz = marker.dz(); dz <= marker.dz() + 3; dz++) {
                    Kind kind = GalleryFleetLayout.tower(marker, dx, dy, dz);
                    if (kind != Kind.AIR) {
                        write(level, origin.offset(dx, dy, dz), stateFor(kind));
                    }
                }
            }
        }
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (Offset step : GalleryFleetLayout.towerLadder()) {
            write(level, step.at(origin), ladder);
        }
        BlockPos pos = marker.at(origin);
        write(level, pos, ModBlocks.block("berth_marker").defaultBlockState()
                .setValue(FittingBlock.FACING, Direction.NORTH));
        if (level.getBlockEntity(pos) instanceof BerthMarkerBlockEntity berth) {
            berth.setPlan(GalleryFleetLayout.TOWER_PLAN);
            berth.setName("Sky Tower");
        }
    }

    private static BlockState stateFor(Kind kind) {
        return switch (kind) {
            case OUTSIDE -> null;
            case AIR -> Blocks.AIR.defaultBlockState();
            case WATER -> Blocks.WATER.defaultBlockState();
            case STONE -> Blocks.STONE.defaultBlockState();
            case QUAY -> Blocks.STONE_BRICKS.defaultBlockState();
            case LANTERN -> Blocks.SEA_LANTERN.defaultBlockState();
        };
    }

    private static void write(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) == state) {
            return;
        }
        if (level.getBlockEntity(pos) != null) {
            BlockMoves.emptyContainer(level, pos);
        }
        level.setBlock(pos, state, BlockMoves.MOVE_FLAGS);
    }

    /**
     * Removes the fleet: refuses while a launch or mooring is running (a fleet launch may still be under way), else
     * takes every fleet ship off the water (its pilot released, its record and its storage plot removed) and wipes the
     * basin to air with its labels. The gallery site keeps no fleet ship afterwards.
     */
    static GalleryCommands.Outcome clear(MinecraftServer server, ShipStore.GallerySite site) {
        if (ShipTransfer.busy(server)) {
            return new GalleryCommands.Outcome(false, Component.translatable("neroships.gallery.fleet.busy"));
        }
        ShipStore store = ShipStore.get(server);
        for (int id : site.fleet()) {
            store.ship(id).ifPresent(ship -> discard(server, store, ship));
        }
        ServerShipBodies.refresh(server);
        ServerLevel level = ShipTransfer.levelOf(server, site.dimension());
        if (level != null) {
            wipe(level, new BlockPos(site.origin().x(), site.origin().y(), site.origin().z()));
        }
        store.setGallery(new ShipStore.GallerySite(site.dimension(), site.origin(), site.ship()));
        return new GalleryCommands.Outcome(true, Component.empty());
    }

    private static void discard(MinecraftServer server, ShipStore store, ShipRecord ship) {
        ShipPilots.pilotOf(ship.id()).ifPresent(ShipPilots::release);
        store.remove(ship.id());
        ShipBuoyancy.forget(ship.id());
        ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
        if (level != null) {
            PlotChunks.clear(level, ship.plotOrigin(), ship.size());
            PlotChunks.release(level, ship);
        }
    }

    private static void wipe(ServerLevel level, BlockPos origin) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = GalleryFleetLayout.CLEAR_TOP_Y; dy >= GalleryFleetLayout.BED_Y; dy--) {
            for (int dx = GalleryFleetLayout.MIN_X; dx <= GalleryFleetLayout.MAX_X; dx++) {
                for (int dz = GalleryFleetLayout.MIN_Z; dz <= GalleryFleetLayout.MAX_Z; dz++) {
                    write(level, cursor.setWithOffset(origin, dx, dy, dz), air);
                }
            }
        }
        AABB bounds = new AABB(origin.getX() + GalleryFleetLayout.MIN_X, origin.getY() + GalleryFleetLayout.BED_Y,
                origin.getZ() + GalleryFleetLayout.MIN_Z, origin.getX() + GalleryFleetLayout.MAX_X + 1,
                origin.getY() + GalleryFleetLayout.CLEAR_TOP_Y + 1, origin.getZ() + GalleryFleetLayout.MAX_Z + 1);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, bounds,
                e -> e.entityTags().contains(GalleryLayout.ENTITY_TAG))) {
            entity.discard();
        }
    }
}
