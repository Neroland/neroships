package za.co.neroland.neroships.command;

import java.util.Optional;

import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.6 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
//?}
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.FittingBlock;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.BlockMoves;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.CargoOrder;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.server.ShipSailing;

/**
 * {@code /neroships gallery} and {@code gallery clear}: the creative showcase laid out by {@link GalleryLayout}. The
 * build replaces the footprint with a lit harbour, sets two {@link Workboat}s on its water, launches the second
 * through the normal journalled launch and turns it, labels both, and puts up the content wall
 * ({@link GalleryContent}) on the west side; then {@link GalleryFleet} builds the fleet basin east and north of the
 * harbour and launches its three multi-deck ships one after the other. The clear removes the fleet, moors the workboat
 * back into its slot through the normal journalled mooring, then wipes the footprint to air (containers emptied first,
 * nothing drops) and removes every entity tagged as the gallery's (labels and item frames). One gallery per world:
 * building again clears the last one first. A ship a player launched from the moored workboat is theirs and is left
 * alone.
 */
public final class GalleryCommands {

    /** How a build or clear ended, and the message for whoever ran it. */
    public record Outcome(boolean ok, Component message) {
    }

    private GalleryCommands() {
    }

    // ---- commands -----------------------------------------------------------------------------------------------

    static int build(CommandContext<CommandSourceStack> c) {
        ServerPlayer player = creativePlayer(c.getSource());
        if (player == null) {
            return 0;
        }
        return report(c.getSource(), build(c.getSource().getLevel(), player.blockPosition()));
    }

    static int clear(CommandContext<CommandSourceStack> c) {
        if (creativePlayer(c.getSource()) == null) {
            return 0;
        }
        return report(c.getSource(), clear(c.getSource().getServer()));
    }

    /** The player running the command when they are in creative mode, else null after telling them why. */
    private static ServerPlayer creativePlayer(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("neroships.gallery.players_only"));
            return null;
        }
        if (!player.isCreative()) {
            source.sendFailure(Component.translatable("neroships.gallery.creative_only"));
            return null;
        }
        return player;
    }

    private static int report(CommandSourceStack source, Outcome outcome) {
        if (outcome.ok()) {
            source.sendSuccess(outcome::message, false);
            return 1;
        }
        source.sendFailure(outcome.message());
        return 0;
    }

    // ---- build --------------------------------------------------------------------------------------------------

    /** Builds the gallery with its origin at {@code origin}, clearing an earlier gallery first. */
    public static Outcome build(ServerLevel level, BlockPos origin) {
        MinecraftServer server = level.getServer();
        ShipStore store = ShipStore.get(server);
        if (store.gallery().isPresent()) {
            Outcome cleared = clear(server);
            if (!cleared.ok()) {
                return cleared;
            }
        }
        placeShell(level, origin);
        Workboat.build(level, GalleryLayout.MOORED_BOAT.at(origin));
        Workboat.build(level, GalleryLayout.AFLOAT_BOAT.at(origin));
        Workboat.build(level, GalleryLayout.PIER_BOAT.at(origin));
        for (int z = GalleryLayout.PIER_FROM_Z; z >= GalleryLayout.PIER_TO_Z; z--) {
            write(level, origin.offset(GalleryLayout.PIER_X, 0, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        BlockPos berth = GalleryLayout.BERTH.at(origin);
        write(level, berth, ModBlocks.block("berth_marker").defaultBlockState().setValue(FittingBlock.FACING,
                Direction.WEST));
        if (level.getBlockEntity(berth) instanceof BerthMarkerBlockEntity marker) {
            marker.setPlan(GalleryLayout.BERTH_PLAN);
        }
        write(level, GalleryLayout.HOIST.at(origin), ModBlocks.block("cargo_hoist").defaultBlockState()
                .setValue(FittingBlock.FACING, Direction.WEST));
        write(level, GalleryLayout.HOIST_GOODS.at(origin), Blocks.BARREL.defaultBlockState());
        if (level.getBlockEntity(GalleryLayout.HOIST_GOODS.at(origin)) instanceof Container goods) {
            goods.setItem(0, new ItemStack(Items.SPRUCE_LOG, 64));
            goods.setItem(1, new ItemStack(Items.WHEAT, 64));
            goods.setItem(2, new ItemStack(Items.COD, 32));
        }
        write(level, GalleryLayout.HOLD.at(origin), ModBlocks.block("cargo_crate").defaultBlockState());
        for (GalleryLayout.Label l : GalleryLayout.LABELS) {
            label(level, l.at().at(origin), l.key());
        }
        GalleryContent.build(level, origin);
        String dimension = level.dimension().identifier().toString();
        Cell at = new Cell(origin.getX(), origin.getY(), origin.getZ());
        // Recorded before the launch, so a clear works even if the launch is refused.
        store.setGallery(new ShipStore.GallerySite(dimension, at, 0));
        BlockPos helm = GalleryLayout.helmOf(GalleryLayout.AFLOAT_BOAT).at(origin);
        ShipTransfer.Result launched = ShipTransfer.launch(level, helm);
        if (!launched.ok()) {
            return new Outcome(false, Component.translatable("neroships.gallery.launch_failed", launched.message()));
        }
        int id = launched.shipId();
        ShipTransfer.setPose(server, id, helm, GalleryLayout.AFLOAT_TURNS);
        store.setGallery(new ShipStore.GallerySite(dimension, at, id));
        Stop pier = new Stop(dimension, new Cell(berth.getX(), berth.getY(), berth.getZ()), "");
        store.setVoyage(id, Voyage.EMPTY.withHome(Optional.of(pier)).with(pier.withCargo(CargoOrder.LOAD)));
        GalleryFleet.build(level, origin);
        return new Outcome(true, Component.translatable("neroships.gallery.built", id).append(" ")
                .append(Component.translatable("neroships.gallery.fleet.launching")));
    }

    private static void placeShell(ServerLevel level, BlockPos origin) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = GalleryLayout.CLEAR_TOP_Y; dy >= GalleryLayout.BED_Y; dy--) {
            for (int dx = GalleryLayout.MIN_X; dx <= GalleryLayout.MAX_X; dx++) {
                for (int dz = GalleryLayout.MIN_Z; dz <= GalleryLayout.MAX_Z; dz++) {
                    BlockState state = stateFor(GalleryLayout.shell(dx, dy, dz));
                    if (state != null) {
                        write(level, cursor.setWithOffset(origin, dx, dy, dz), state);
                    }
                }
            }
        }
    }

    private static BlockState stateFor(GalleryLayout.Kind kind) {
        return switch (kind) {
            case OUTSIDE -> null;
            case AIR -> Blocks.AIR.defaultBlockState();
            case WATER -> Blocks.WATER.defaultBlockState();
            case STONE -> Blocks.STONE.defaultBlockState();
            case QUAY -> Blocks.STONE_BRICKS.defaultBlockState();
            case LANTERN -> Blocks.SEA_LANTERN.defaultBlockState();
        };
    }

    /** One cell of the footprint: an existing container is emptied first, and nothing drops or updates neighbours. */
    static void write(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) == state) {
            return;
        }
        if (level.getBlockEntity(pos) != null) {
            BlockMoves.emptyContainer(level, pos);
        }
        level.setBlock(pos, state, BlockMoves.MOVE_FLAGS);
    }

    /** A floating label: an invisible marker armour stand with a visible name, tagged as the gallery's. */
    static void label(ServerLevel level, BlockPos pos, String key) {
        label(level, pos, Component.translatable(key));
    }

    /** {@link #label(ServerLevel, BlockPos, String)} with any text. */
    static void label(ServerLevel level, BlockPos pos, Component text) {
        ArmorStand stand = new ArmorStand(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        // A marker has no bounding box, so it never takes a click meant for the exhibit. The flag is only settable
        // through load(), which also resets the position.
        CompoundTag marker = new CompoundTag();
        marker.putBoolean("Marker", true);
        //? if >=1.21.6 {
        stand.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), marker));
        //?} else {
        /*stand.load(marker);
        *///?}
        stand.refreshDimensions();
        stand.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        stand.setCustomName(text);
        stand.setCustomNameVisible(true);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        stand.addTag(GalleryLayout.ENTITY_TAG);
        level.addFreshEntity(stand);
    }

    // ---- clear --------------------------------------------------------------------------------------------------

    /** Moors the gallery's ship back into its slot, then removes the gallery. */
    public static Outcome clear(MinecraftServer server) {
        ShipStore store = ShipStore.get(server);
        Optional<ShipStore.GallerySite> site = store.gallery();
        if (site.isEmpty()) {
            return new Outcome(false, Component.translatable("neroships.gallery.none"));
        }
        Outcome fleet = GalleryFleet.clear(server, site.get());
        if (!fleet.ok()) {
            return fleet;
        }
        BlockPos origin = new BlockPos(site.get().origin().x(), site.get().origin().y(), site.get().origin().z());
        Optional<ShipRecord> ship = site.get().ship() > 0 ? store.ship(site.get().ship()) : Optional.empty();
        if (ship.isPresent()) {
            int id = ship.get().id();
            if (ship.get().state() != ShipLifecycle.AFLOAT) {
                return new Outcome(false, Component.translatable("neroships.gallery.ship_busy", id));
            }
            ShipSailing.settle(server, id);
            ShipTransfer.setPose(server, id, GalleryLayout.helmOf(GalleryLayout.AFLOAT_BOAT).at(origin), 0);
            ShipTransfer.Result moored = ShipServer.moor(server, id);
            if (!moored.ok()) {
                return new Outcome(false, Component.translatable("neroships.gallery.ship_stuck", id,
                        moored.message()));
            }
        }
        ServerLevel level = ShipTransfer.levelOf(server, site.get().dimension());
        if (level != null) {
            wipe(level, origin);
        }
        store.setGallery(null);
        return new Outcome(true, Component.translatable("neroships.gallery.cleared"));
    }

    private static void wipe(ServerLevel level, BlockPos origin) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = GalleryLayout.CLEAR_TOP_Y; dy >= GalleryLayout.BED_Y; dy--) {
            for (int dx = GalleryLayout.MIN_X; dx <= GalleryLayout.MAX_X; dx++) {
                for (int dz = GalleryLayout.MIN_Z; dz <= GalleryLayout.MAX_Z; dz++) {
                    write(level, cursor.setWithOffset(origin, dx, dy, dz), air);
                }
            }
        }
        AABB bounds = new AABB(origin.getX() + GalleryLayout.MIN_X, origin.getY() + GalleryLayout.BED_Y,
                origin.getZ() + GalleryLayout.MIN_Z, origin.getX() + GalleryLayout.MAX_X + 1,
                origin.getY() + GalleryLayout.CLEAR_TOP_Y + 1, origin.getZ() + GalleryLayout.MAX_Z + 1);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, bounds,
                e -> e.entityTags().contains(GalleryLayout.ENTITY_TAG))) {
            entity.discard();
        }
    }
}
