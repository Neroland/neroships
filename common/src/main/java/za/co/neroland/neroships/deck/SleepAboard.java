package za.co.neroland.neroships.deck;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.block.HammockBlock;
import za.co.neroland.neroships.ship.deck.SleepRules;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * Sleeping aboard a ship afloat, on both sides. Vanilla keeps the bed's block position with the sleeper and puts them
 * at it; aboard, that position is in the ship's plot, so the sleeper is put at the matching place at the ship instead,
 * again every tick as the ship moves, and wakes on its deck. The sleeper's {@code sleepingPos} stays the plot position,
 * so vanilla's own checks (is the bed still there, which way does it face) read the real block.
 */
public final class SleepAboard {

    private SleepAboard() {
    }

    /** The ship {@code entity} sleeps aboard, or null when it is awake or its bed is in no afloat ship. */
    public static ShipBodies.Body shipOf(LivingEntity entity) {
        BlockPos bed = entity.getSleepingPos().orElse(null);
        return bed == null ? null : ShipBodies.hullAt(entity.level(), bed);
    }

    /**
     * Puts {@code entity} in the bed at {@code bed} when that is a ship's, or leaves it where it is when the bed belongs
     * to a ship not known here. Returns false for a bed on land, which vanilla then handles.
     */
    public static boolean lie(LivingEntity entity, BlockPos bed) {
        ShipBodies.Body body = ShipBodies.hullAt(entity.level(), bed);
        if (body == null) {
            return stray(entity, bed);
        }
        put(entity, body, bed);
        return true;
    }

    /** Whether {@code bed} is in no known ship and too far from {@code entity} to be a bed it lies in on land. */
    public static boolean stray(LivingEntity entity, BlockPos bed) {
        return ShipBodies.hullAt(entity.level(), bed) == null
                && SleepRules.stray(entity.getX(), entity.getY(), entity.getZ(), bed.getX(), bed.getY(), bed.getZ());
    }

    /** Keeps a sleeper aboard at its bed as the ship moves. Returns whether it is asleep aboard a ship. */
    public static boolean follow(LivingEntity entity) {
        ShipBodies.Body body = shipOf(entity);
        if (body == null) {
            return false;
        }
        put(entity, body, entity.getSleepingPos().orElseThrow());
        entity.setDeltaMovement(Vec3.ZERO);
        entity.resetFallDistance();
        return true;
    }

    /**
     * Wakes a sleeper aboard onto the deck beside the bed, as vanilla does on land: the place is found among the ship's
     * blocks in the plot and carried to the ship. A sleeper whose ship has gone gets up where it is. Returns false for a
     * bed on land, which vanilla then handles.
     */
    public static boolean wake(LivingEntity entity) {
        BlockPos bed = entity.getSleepingPos().orElse(null);
        if (bed == null) {
            return false;
        }
        Level level = entity.level();
        ShipBodies.Body body = ShipBodies.hullAt(level, bed);
        if (body == null && !stray(entity, bed)) {
            return false;
        }
        Vec3 at = entity.position();
        if (body != null && level.getBlockState(bed).getBlock() instanceof AbstractBedBlock block) {
            BlockState state = level.getBlockState(bed);
            Direction facing = state.getValue(BedBlock.FACING);
            level.setBlock(bed, state.setValue(BedBlock.OCCUPIED, false), 3);
            //? if >=26.3 {
            block.onStopSleeping(level, bed); // a straw bed falls apart
            //?}
            float plotYaw = PlotSpace.yawToPlot(entity.getYRot(), body.transform().pose().yaw());
            Vec3 plot = AbstractBedBlock.findStandUpPosition(entity.getType(), level, bed, facing, plotYaw)
                    .orElseGet(() -> new Vec3(bed.getX() + 0.5, bed.getY() + 1.1, bed.getZ() + 0.5));
            Point3 stand = toWorld(body, new Point3(plot.x, plot.y, plot.z));
            Point3 from = toWorld(body, new Point3(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5));
            at = new Vec3(stand.x(), stand.y(), stand.z());
            entity.setYRot(SleepRules.lookYaw(stand, from));
            entity.setXRot(0.0F);
        }
        entity.setPose(Pose.STANDING);
        entity.setPos(at.x, at.y, at.z);
        entity.resetFallDistance();
        entity.clearSleepingPos();
        return true;
    }

    private static void put(LivingEntity entity, ShipBodies.Body body, BlockPos bed) {
        Point3 at = toWorld(body, SleepRules.lie(bed.getX(), bed.getY(), bed.getZ(), height(entity.level(), bed)));
        entity.setPos(at.x(), at.y(), at.z());
    }

    /** How high the mattress of the bed at {@code bed} is; a hammock's canvas hangs below the top of its posts. */
    private static double height(Level level, BlockPos bed) {
        BlockState state = level.getBlockState(bed);
        if (state.getBlock() instanceof HammockBlock) {
            VoxelShape shape = state.getShape(level, bed);
            return shape.isEmpty() ? 0.5 : shape.max(Direction.Axis.Y) - SleepRules.SAG;
        }
        //? if >=26.3 {
        if (state.getBlock() instanceof AbstractBedBlock block) {
            return block.getSleepHeight(state, level, bed).orElse(SleepRules.BED_TOP);
        }
        //?}
        return SleepRules.BED_TOP;
    }

    private static Point3 toWorld(ShipBodies.Body body, Point3 plot) {
        return PlotSpace.toWorld(body.transform(), body.plotOrigin(), plot);
    }
}
