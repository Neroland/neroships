package za.co.neroland.neroships.entity;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.block.SeatBlock;
import za.co.neroland.neroships.block.ShipBlockPlaces;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.ship.deck.SeatRules;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * {@code neroships:seat}: the invisible, model-less vehicle a player rides while sitting on a seat block (Captain's
 * Chair, Deck Bench, Deck Chair). Spawned by {@link #sit}, one per block. It is never written to chunk data, and it
 * removes itself the tick after its rider leaves, or as soon as the seat block is gone. Holds no player data.
 *
 * <p>Aboard an afloat ship the seat block lives in the ship's plot. The seat then sits at the matching point at the
 * ship and is put there again every tick, on the server from its plot position and on each client from the seat block
 * it finds in the ship's plot, so the rider moves and turns with the deck. When the ship moors the seat waits for the
 * mooring to finish, then sets its rider down beside the moored seat and goes.
 */
public class SeatEntity extends Entity {

    private static final int BLOCK_CHECK_INTERVAL = 10;

    /** The seat block's position (in the plot, aboard) and block; set on the server by {@link #sit}, never saved. */
    private BlockPos seatPos;
    private Block seatBlock;
    private double seatY = SeatRules.SEAT_Y;
    /** The seat's yaw in plot space, aboard. */
    private float plotYaw;
    /** While its ship moors: the seat holds still and skips its block check. */
    private boolean mooring;
    /** Client only: the plot point the seat is drawn at, aboard; null on land or before it is found. */
    private Point3 clientPlotPoint;
    private int clientShipId = -1;

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /**
     * Sits {@code player} on the seat block at {@code pos}, riding a seat entity at {@code pos.getY() + seatY} (x and z
     * centred). Refuses when the player is sneaking or already riding, or the seat is taken. Returns whether the use
     * was taken (on the client: optimistically).
     */
    public static boolean sit(Level level, BlockPos pos, Player player, double seatY) {
        if (player.isPassenger() || player.isShiftKeyDown()) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        Vec3 at = ShipBlockPlaces.seen(level, pos, seatY - 0.5);
        List<SeatEntity> existing = level.getEntitiesOfClass(SeatEntity.class,
                new AABB(at.x - 0.5, at.y - seatY, at.z - 0.5, at.x + 0.5, at.y - seatY + 1.5, at.z + 0.5));
        for (SeatEntity seat : existing) {
            if (seat.isVehicle()) {
                return false;
            }
            seat.discard();
        }
        SeatEntity seat = new SeatEntity(ModEntities.SEAT.get(), level);
        seat.seatPos = pos.immutable();
        seat.seatBlock = level.getBlockState(pos).getBlock();
        seat.seatY = seatY;
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        seat.plotYaw = body == null ? player.getYRot()
                : PlotSpace.yawToPlot(player.getYRot(), body.transform().pose().yaw());
        seat.setPos(at.x, at.y, at.z);
        seat.setYRot(player.getYRot());
        if (!level.addFreshEntity(seat)) {
            return false;
        }
        if (!player.startRiding(seat)) {
            seat.discard();
            return false;
        }
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            followShipOnClient();
            return;
        }
        if (!isVehicle() || seatPos == null) {
            ejectPassengers();
            discard();
            return;
        }
        if (mooring) {
            return;
        }
        if (tickCount % BLOCK_CHECK_INTERVAL == 0 && !level().getBlockState(seatPos).is(seatBlock)) {
            ejectPassengers();
            discard();
            return;
        }
        ShipBodies.Body body = ShipBodies.hullAt(level(), seatPos);
        if (body != null) {
            Point3 world = PlotSpace.toWorld(body.transform(), body.plotOrigin(),
                    SeatRules.seatPoint(seatPos.getX(), seatPos.getY(), seatPos.getZ(), seatY));
            setPos(world.x(), world.y(), world.z());
            setYRot(PlotSpace.yawToWorld(plotYaw, body.transform().pose().yaw()));
        }
    }

    /**
     * On a client: a seat aboard a ship is put at its seat block's point at the ship's pose as this client shows it, so
     * the rider stays on the deck between the server's (infrequent) position updates. The seat block is found once,
     * in the ship's plot near where the server last put the seat.
     */
    private void followShipOnClient() {
        ShipBodies.Body body = null;
        if (clientPlotPoint != null) {
            for (ShipBodies.Body b : ShipBodies.bodies(level())) {
                if (b.shipId() == clientShipId) {
                    body = b;
                    break;
                }
            }
            if (body == null) {
                clientPlotPoint = null;
            }
        }
        if (clientPlotPoint == null) {
            BlockPos guess = ShipBodies.plotCellAt(level(), getX(), getY(), getZ());
            if (guess == null) {
                return;
            }
            body = ShipBodies.hullAt(level(), guess);
            if (body == null) {
                return;
            }
            for (int[] c : SeatRules.candidates(new int[] {guess.getX(), guess.getY(), guess.getZ()})) {
                BlockPos at = new BlockPos(c[0], c[1], c[2]);
                if (level().getBlockState(at).getBlock() instanceof SeatBlock seat) {
                    clientPlotPoint = SeatRules.seatPoint(c[0], c[1], c[2], seat.seatY());
                    clientShipId = body.shipId();
                    break;
                }
            }
            if (clientPlotPoint == null) {
                return;
            }
        }
        Point3 world = PlotSpace.toWorld(body.transform(), body.plotOrigin(), clientPlotPoint);
        setPos(world.x(), world.y(), world.z());
    }

    /** The plot position of this seat's block (server side), or null. */
    public BlockPos seatPos() {
        return seatPos;
    }

    /** Its ship has begun to moor: hold still and keep the rider until {@link #setDown} or {@link #release}. */
    public void holdForMooring() {
        mooring = true;
    }

    /** The mooring did not happen: carry on as a seat aboard. */
    public void release() {
        mooring = false;
    }

    /**
     * Its ship has moored and its seat block now stands at {@code moored} in the world: sets the rider down beside it
     * (vanilla's dismount, which asks {@link #getDismountLocationForPassenger}) and goes.
     */
    public void setDown(BlockPos moored) {
        seatPos = moored.immutable();
        setPos(moored.getX() + 0.5, moored.getY() + seatY, moored.getZ() + 0.5);
        ejectPassengers();
        discard();
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockPos base = seatPos != null ? seatPos : blockPosition();
        Direction first = passenger.getDirection();
        Direction[] order = {first, first.getClockWise(), first.getCounterClockWise(), first.getOpposite()};
        for (Direction d : order) {
            Vec3 spot = standingSpot(passenger, base.relative(d));
            if (spot != null) {
                return spot;
            }
        }
        Vec3 above = new Vec3(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
        return level().noCollision(passenger, passenger.getDimensions(Pose.STANDING).makeBoundingBox(above))
                ? above
                : super.getDismountLocationForPassenger(passenger);
    }

    /** Standing on the floor under {@code at}, if there is one and the passenger fits there. */
    private Vec3 standingSpot(LivingEntity passenger, BlockPos at) {
        BlockPos floor = at.below();
        VoxelShape floorShape = level().getBlockState(floor).getCollisionShape(level(), floor);
        if (floorShape.isEmpty()) {
            return null;
        }
        Vec3 spot = new Vec3(at.getX() + 0.5, floor.getY() + floorShape.max(Direction.Axis.Y), at.getZ() + 0.5);
        return level().noCollision(passenger, passenger.getDimensions(Pose.STANDING).makeBoundingBox(spot)) ? spot : null;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
    //?} else {
    /*@Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }
    *///?}
}
