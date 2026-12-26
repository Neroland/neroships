package za.co.neroland.neroships.server;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.DriveBlockEntity;
import za.co.neroland.neroships.block.LiftDriveBlock;
import za.co.neroland.neroships.block.LiftDriveBlockEntity;
import za.co.neroland.neroships.block.ShipBlockPlaces;
import za.co.neroland.neroships.block.StarDriveBlock;
import za.co.neroland.neroships.block.StarDriveBlockEntity;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.ship.ShipRecord;

/** The Lift Drives and Star Drives on the server: fed and read by a player, burned by their ship. */
public final class LiftDrives {

    /** What one item of {@code neroships:lift_fuel} gives: as much as a coal generator makes of it. */
    public static final int FUEL_ENERGY = 64_000;

    private LiftDrives() {
    }

    public static boolean is(BlockState state) {
        return state.getBlock() instanceof LiftDriveBlock;
    }

    public static boolean isStar(BlockState state) {
        return state.getBlock() instanceof StarDriveBlock;
    }

    /** Burns one item of {@code stack} into the drive, when there is room for all it gives. */
    public static void feed(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack stack) {
        DriveBlockEntity drive = at(level, pos);
        if (drive == null) {
            return;
        }
        if (!drive.fits(FUEL_ENERGY)) {
            player.sendOverlayMessage(Component.translatable("neroships.lift.full"));
            return;
        }
        drive.add(FUEL_ENERGY);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        Vec3 seen = ShipBlockPlaces.seen(level, pos, 0, 0, 0);
        level.playSound(null, seen.x, seen.y, seen.z, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4F, 1.3F);
        player.sendOverlayMessage(Component.translatable("neroships.lift.charge", share(drive.stored(), drive.capacity())));
    }

    /** Tells the drive's charge, and aboard a ship what all her drives lift against what she weighs. */
    public static void read(ServerLevel level, BlockPos pos, ServerPlayer player) {
        DriveBlockEntity drive = at(level, pos);
        if (drive == null) {
            return;
        }
        Component charge = Component.translatable("neroships.lift.charge", share(drive.stored(), drive.capacity()));
        Optional<ShipRecord> ship = ShipAccess.shipAt(level, pos);
        ShipBuoyancy.State buoy = ship.map(s -> ShipBuoyancy.known(s.id())).orElse(null);
        if (drive instanceof StarDriveBlockEntity) {
            player.sendOverlayMessage(buoy == null ? Component.translatable("neroships.star.land", charge)
                    : Component.translatable("neroships.star.aboard", charge,
                            share(StarTravel.cost(buoy), (long) drive.capacity() * buoy.stars().size())));
            return;
        }
        player.sendOverlayMessage(buoy == null
                ? Component.translatable("neroships.lift.land", charge, NeroShipsConfig.liftPerDrive())
                : Component.translatable("neroships.lift.aboard", charge, Math.round(lift(buoy.lifts())),
                        Math.round(buoy.tonnes())));
    }

    /** Tonnes {@code drives} hold up together while they have energy. */
    static double lift(List<BlockPos> drives) {
        return (double) drives.size() * NeroShipsConfig.liftPerDrive();
    }

    /** Energy in {@code drives} together. */
    static long stored(ServerLevel level, List<BlockPos> drives) {
        long sum = 0;
        for (BlockPos pos : drives) {
            DriveBlockEntity drive = at(level, pos);
            sum += drive == null ? 0 : drive.stored();
        }
        return sum;
    }

    /** Burns {@code amount} out of {@code drives}, an even share each and the rest wherever there is some. */
    static void burn(ServerLevel level, List<BlockPos> drives, long amount) {
        long left = amount;
        for (int i = 0; i < drives.size() && left > 0; i++) {
            left -= take(level, drives.get(i), (left + drives.size() - i - 1) / (drives.size() - i));
        }
        for (int i = 0; i < drives.size() && left > 0; i++) {
            left -= take(level, drives.get(i), left);
        }
    }

    private static int take(ServerLevel level, BlockPos pos, long amount) {
        DriveBlockEntity drive = at(level, pos);
        return drive == null ? 0 : drive.burn((int) Math.min(Integer.MAX_VALUE, amount));
    }

    /** {@code stored} as whole percent of what {@code drives} Lift Drives hold; at least 1 while there is any. */
    static int percent(long stored, int drives) {
        return share(stored, (long) Math.max(1, drives) * LiftDriveBlockEntity.CAPACITY);
    }

    /** {@code amount} as whole percent of {@code room}; at least 1 while there is any. */
    static int share(long amount, long room) {
        return amount <= 0 ? 0 : (int) Math.max(1, Math.min(999, amount * 100 / Math.max(1, room)));
    }

    /** The drive at {@code pos} if its chunk is loaded, else null. */
    private static DriveBlockEntity at(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && chunk.getBlockEntity(pos) instanceof DriveBlockEntity drive ? drive : null;
    }
}
