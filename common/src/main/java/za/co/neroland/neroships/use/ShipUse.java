package za.co.neroland.neroships.use;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.ShipHelmBlock;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.server.ShipAccess;
import za.co.neroland.neroships.server.ShipNotices;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.use.PlaceRule;
import za.co.neroland.neroships.ship.use.PlotSpace;
import za.co.neroland.neroships.ship.use.ReachRule;

/**
 * Using a ship's blocks as ordinary blocks: the world side of the {@code ship.use} rules, called from the use mixins.
 * A ship block is a block position in an afloat ship's plot ({@link ShipBodies#hullAt}); each side asks its own
 * {@link ShipBodies} (the server its live poses, the client the poses it draws), so the server decides every outcome
 * from its own pose and never from a client's claim. Nothing here stores or logs anything about a player.
 */
public final class ShipUse {

    /** A yaw swapped into plot space for the length of one item use, to be put back after it. */
    private record Swap(UseOnContext context, Player player, float yRot) {
    }

    private static final ThreadLocal<Deque<Swap>> SWAPS = ThreadLocal.withInitial(ArrayDeque::new);
    /** More open swaps than this means an earlier use threw before it could put its yaw back: forget them. */
    private static final int MAX_SWAPS = 8;

    /** Ticks between two refusal notices for one player. */
    private static final int REFUSAL_COOLDOWN = 20;
    private static final Map<ServerPlayer, Long> LAST_REFUSAL = new WeakHashMap<>();

    private ShipUse() {
    }

    /**
     * Whether {@code player} may not use the ship block at {@code pos} (server only): the reason's lang key, or null
     * when the use may go ahead (or {@code pos} is no ship's). The helm always answers for itself; a container needs
     * {@code CrewRules.mayOpenContainers}, anything else {@code mayUseBlocks}. Placing against a ship block is a use
     * too, so a stranger without public boarding cannot build onto the hull.
     */
    public static String refusesUse(ServerPlayer player, Level level, BlockPos pos) {
        if (ShipTransfer.locked(level, pos)) {
            return "neroships.refuse.moving";
        }
        if (!(level instanceof ServerLevel serverLevel) || ShipBodies.hullAt(level, pos) == null) {
            return null;
        }
        if (level.getBlockState(pos).getBlock() instanceof ShipHelmBlock) {
            return null;
        }
        ShipRecord ship = ShipAccess.shipAt(serverLevel, pos).orElse(null);
        if (ship == null) {
            return null;
        }
        if (level.getBlockEntity(pos) instanceof Container) {
            return ShipAccess.mayOpenContainers(player, ship) ? null : "neroships.refuse.containers";
        }
        return ShipAccess.mayUseBlocks(player, ship) ? null : "neroships.refuse.use";
    }

    /** Whether {@code player} may not break the ship block at {@code pos} (server only): the reason, or null. */
    public static String refusesBreak(ServerPlayer player, Level level, BlockPos pos) {
        if (ShipTransfer.locked(level, pos)) {
            return "neroships.refuse.moving";
        }
        if (!(level instanceof ServerLevel serverLevel) || ShipBodies.hullAt(level, pos) == null) {
            return null;
        }
        ShipRecord ship = ShipAccess.shipAt(serverLevel, pos).orElse(null);
        return ship == null || ShipAccess.mayEdit(player, ship) ? null : "neroships.refuse.edit";
    }

    /** Tells {@code player} why, at most once a second. */
    public static void tellRefused(ServerPlayer player, String reasonKey) {
        long now = player.level().getGameTime();
        Long last = LAST_REFUSAL.get(player);
        if (last != null && now - last < REFUSAL_COOLDOWN && now >= last) {
            return;
        }
        LAST_REFUSAL.put(player, now);
        ShipNotices.refused(player, reasonKey);
    }

    /**
     * Whether {@code player} reaches ship block {@code pos} within its block interaction range plus {@code buffer},
     * measured from its eyes carried into the ship's plot ({@link ReachRule}). False for a block that is not a ship's.
     * The reach checks of vanilla's packet handlers, of the game mode and of every container menu's "still valid"
     * test ask {@code Player.isWithinBlockInteractionRange}, which falls back to this when its own answer is no.
     */
    public static boolean reaches(Player player, BlockPos pos, double buffer) {
        ShipBodies.Body body = ShipBodies.hullAt(player.level(), pos);
        if (body == null) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        return ReachRule.withinShipBlock(body.transform(), body.plotOrigin(), new Point3(eye.x, eye.y, eye.z),
                pos.getX(), pos.getY(), pos.getZ(), player.blockInteractionRange() + buffer);
    }

    /**
     * Before an item is used on a ship block: turns the player's yaw into plot space, so a block placed against the
     * ship faces the way the player looks on board (vanilla reads the facing from the player). Undone by
     * {@link #afterUseOn}. Yaw only: the pitch needs no change.
     */
    public static void beforeUseOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return;
        }
        ShipBodies.Body body = ShipBodies.hullAt(context.getLevel(), context.getClickedPos());
        if (body == null) {
            return;
        }
        Deque<Swap> swaps = SWAPS.get();
        if (swaps.size() >= MAX_SWAPS) {
            swaps.clear();
        }
        float yRot = player.getYRot();
        swaps.push(new Swap(context, player, yRot));
        player.setYRot(PlotSpace.yawToPlot(yRot, body.transform().pose().yaw()));
    }

    /** After an item was used: puts back the yaw {@link #beforeUseOn} turned for this use. */
    public static void afterUseOn(UseOnContext context) {
        Deque<Swap> swaps = SWAPS.get();
        Swap top = swaps.peek();
        if (top != null && top.context() == context) {
            swaps.pop();
            top.player().setYRot(top.yRot());
        }
    }

    /**
     * Whether placing {@code block} with {@code context} would put part of it outside an afloat ship's box
     * ({@link PlaceRule}). The block's own cell is checked, and for a two-cell block (a door, a tall plant, a bed) its
     * second cell too. On the server a refused player is told why.
     */
    public static boolean refusesPlacement(BlockPlaceContext context, Block block) {
        BlockPos at = context.getClickedPos();
        if (ShipTransfer.locked(context.getLevel(), at)
                || ShipTransfer.locked(context.getLevel(), at.relative(context.getClickedFace().getOpposite()))) {
            if (context.getPlayer() instanceof ServerPlayer player) {
                tellRefused(player, "neroships.refuse.moving");
            }
            return true;
        }
        ShipBodies.Body body = ShipBodies.plotBodyAt(context.getLevel(), at.getX(), at.getY(), at.getZ(), 1);
        if (body == null) {
            return false;
        }
        List<Cell> cells = new ArrayList<>(2);
        cells.add(cell(at));
        if (block.defaultBlockState().hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            cells.add(cell(at.above()));
        } else if (block instanceof BedBlock) {
            Direction facing = context.getHorizontalDirection();
            cells.add(cell(at.relative(facing)));
        }
        if (context.getPlayer() instanceof ServerPlayer player
                && context.getLevel() instanceof ServerLevel serverLevel) {
            BlockPos clicked = context.getClickedPos().relative(context.getClickedFace().getOpposite());
            ShipRecord ship = ShipAccess.shipAt(serverLevel, at)
                    .or(() -> ShipAccess.shipAt(serverLevel, clicked)).orElse(null);
            if (ship != null && !ShipAccess.mayEdit(player, ship)) {
                tellRefused(player, "neroships.refuse.edit");
                return true;
            }
        }
        if (PlaceRule.check(body.plotOrigin(), body.size(), cells) != PlaceRule.Verdict.OUTSIDE_HULL) {
            return false;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            player.sendOverlayMessage(Component.translatable("neroships.use.outside_hull"));
        }
        return true;
    }

    /** Whether {@code pos} holds the Ship Helm of an afloat ship (it may not be broken while the ship is afloat). */
    public static boolean isAfloatHelm(Level level, BlockPos pos) {
        return ShipBodies.hullAt(level, pos) != null && level.getBlockState(pos).getBlock() instanceof ShipHelmBlock;
    }

    /**
     * Moves an item or experience orb that is being added in an afloat ship's plot (the drops of a block broken
     * aboard, a container's spilled contents) to the same place on the ship in the world, turned with it, so it lands
     * on the deck beside the player instead of in ship storage.
     */
    public static void relocateSpawn(Level level, Entity entity) {
        if (!(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb)) {
            return;
        }
        BlockPos at = entity.blockPosition();
        ShipBodies.Body body = ShipBodies.plotBodyAt(level, at.getX(), at.getY(), at.getZ(), 1);
        if (body == null) {
            return;
        }
        ShipTransform t = body.transform();
        Point3 world = PlotSpace.toWorld(t, body.plotOrigin(), new Point3(entity.getX(), entity.getY(), entity.getZ()));
        entity.setPos(world.x(), world.y(), world.z());
        Vec3 v = entity.getDeltaMovement();
        Point3 turned = t.vectorToWorld(new Point3(v.x, v.y, v.z));
        entity.setDeltaMovement(turned.x(), turned.y(), turned.z());
        entity.setYRot(PlotSpace.yawToWorld(entity.getYRot(), t.pose().yaw()));
    }

    /**
     * The world box in which to look for the players who have the container at ship block {@code pos} open: the box
     * {@code range} around the block, where the block is in the world. Null when {@code pos} is not a ship block.
     */
    public static AABB openersSearchBox(Level level, BlockPos pos, double range) {
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        if (body == null) {
            return null;
        }
        Cell o = body.plotOrigin();
        Box3 local = new Box3(pos.getX() - o.x() - range, pos.getY() - o.y() - range, pos.getZ() - o.z() - range,
                pos.getX() - o.x() + 1 + range, pos.getY() - o.y() + 1 + range, pos.getZ() - o.z() + 1 + range);
        Box3 world = body.transform().boxToWorld(local);
        return new AABB(world.minX(), world.minY(), world.minZ(), world.maxX(), world.maxY(), world.maxZ());
    }

    private static Cell cell(BlockPos pos) {
        return new Cell(pos.getX(), pos.getY(), pos.getZ());
    }
}
