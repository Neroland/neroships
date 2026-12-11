package za.co.neroland.neroships.deck;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.ship.buoyancy.Flooding;
import za.co.neroland.neroships.ship.deck.DeckGeometry;
import za.co.neroland.neroships.ship.deck.DeckRule;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * The ships each level's entities collide with: for every level, the afloat ships in it at the pose that level's side
 * holds (the server's live pose on the server, the client's ticked pose on the client). The server side is refreshed
 * every server tick and after every launch, mooring and pose change; the client side every client tick. Session memory
 * only, never saved.
 *
 * <p>The collision mixins ask this class, and every answer starts with two cheap checks: no ship in any level, and no
 * ship whose world bounds meet the asked box. Each side touches only its own levels from its own thread.
 */
public final class ShipBodies {

    /** One ship as collision sees it. */
    public record Body(int shipId, Cell plotOrigin, Cell size, ShipTransform transform, AABB bounds, byte[] water) {

        /** A body for a ship of {@code size} stored at {@code plotOrigin}, at {@code transform}. */
        public static Body of(int shipId, Cell plotOrigin, Cell size, ShipTransform transform) {
            return of(shipId, plotOrigin, size, transform, null);
        }

        /**
         * {@link #of(int, Cell, Cell, ShipTransform)} with its cells' water classes ({@link Flooding#classes}, by
         * flooding grid index over {@code size}), or null when not known: then nothing aboard is kept dry.
         */
        public static Body of(int shipId, Cell plotOrigin, Cell size, ShipTransform transform, byte[] water) {
            Box3 b = DeckGeometry.worldBounds(transform, size);
            // Margin: enclosing boxes of turned blocks and the deepest airborne reach both stay inside it.
            AABB bounds = new AABB(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()).inflate(1.0)
                    .expandTowards(0, DeckRule.AIR_REACH, 0);
            byte[] classes = water != null && water.length == size.x() * size.y() * size.z() ? water : null;
            return new Body(shipId, plotOrigin, size, transform, bounds, classes);
        }

        /** The plot-space Y of world height {@code worldY} (for collision contexts that compare heights). */
        double plotY(double worldY) {
            Point3 ship = transform.toShip(new Point3(transform.pose().x(), worldY, transform.pose().z()));
            return plotOrigin.y() + ship.y();
        }
    }

    private static final Body[] NONE = new Body[0];
    private static final Map<Level, Body[]> BY_LEVEL = new ConcurrentHashMap<>();
    private static volatile boolean any;
    /** Fluid ticks running on the server thread (see {@link #fluidTick}). */
    private static int fluidTicks;
    private static volatile BiConsumer<Level, Body> clientChanges = (level, body) -> { };

    private ShipBodies() {
    }

    /** Sets the ships of {@code level} (an empty list removes them). */
    public static void set(Level level, List<Body> bodies) {
        if (bodies.isEmpty()) {
            BY_LEVEL.remove(level);
        } else {
            BY_LEVEL.put(level, bodies.toArray(NONE));
        }
        any = !BY_LEVEL.isEmpty();
    }

    /** Forgets every level on one side: the client's ({@code clientSide}) or the server's. */
    public static void clearSide(boolean clientSide) {
        BY_LEVEL.keySet().removeIf(level -> level.isClientSide() == clientSide);
        any = !BY_LEVEL.isEmpty();
    }

    /** The ships of {@code level}; empty when it has none. */
    public static Body[] bodies(Level level) {
        if (!any) {
            return NONE;
        }
        Body[] found = BY_LEVEL.get(level);
        return found == null ? NONE : found;
    }

    /**
     * The ship of {@code level} whose plot box holds block {@code (x, y, z)} within {@code margin} blocks (0: one of the
     * ship's own cells), or null. This is how using a block aboard tells a ship block from any other: a block position
     * in an afloat ship's plot.
     */
    public static Body plotBodyAt(Level level, int x, int y, int z, int margin) {
        if (!any || level == null) {
            return null;
        }
        Body[] bodies = BY_LEVEL.get(level);
        if (bodies == null) {
            return null;
        }
        for (Body body : bodies) {
            if (PlotSpace.nearHull(body.plotOrigin(), body.size(), x, y, z, margin)) {
                return body;
            }
        }
        return null;
    }

    /**
     * A block of {@code level} changed (the level mixin's call, after every successful {@code setBlock}). Returns at
     * once unless the block is one of a ship's cells; then the server counts the ship's weight again
     * ({@code ShipBuoyancy}) and the client rebuilds that ship's draw and collision cache (the listener
     * {@link #onClientChange} installs).
     */
    public static void blockChanged(Level level, BlockPos pos) {
        if (!any) {
            return;
        }
        Body body = hullAt(level, pos);
        if (body == null) {
            return;
        }
        if (level.isClientSide()) {
            clientChanges.accept(level, body);
        } else {
            ShipBuoyancy.blockChanged(level, pos);
        }
    }

    /** Installs the client's listener for block changes aboard (client init only). */
    public static void onClientChange(BiConsumer<Level, Body> listener) {
        clientChanges = listener;
    }

    /**
     * Whether world block {@code pos} lies in a dry cell of an afloat ship in {@code level}: inside its hull, where no
     * breach has let water in (the level mixin then answers no fluid there, so nothing swims, drowns or sees water
     * fog in a dry hold). A block whose centre falls in the hull's own wall counts by the cell beside the nearest face
     * of that wall. Cheap: one map read when no ship sails, then a bounds test per ship; never loads a chunk.
     */
    public static boolean dryAt(Level level, BlockPos pos) {
        if (!any || level == null || (fluidTicks > 0 && !level.isClientSide())) {
            return false;
        }
        Body[] bodies = BY_LEVEL.get(level);
        if (bodies == null) {
            return false;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        for (Body body : bodies) {
            if (body.water() == null || !body.bounds().contains(x, y, z)) {
                continue;
            }
            if (dryCell(body, body.transform().toShip(new Point3(x, y, z)))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The server level's fluid tick starts ({@code true}) or ends: while one runs, {@link #dryAt} answers no, so the
     * world's water spreads and settles under a ship exactly as without it (server thread only).
     */
    public static void fluidTick(boolean starts) {
        fluidTicks = Math.max(0, fluidTicks + (starts ? 1 : -1));
    }

    private static boolean dryCell(Body body, Point3 at) {
        int sx = body.size().x();
        int sy = body.size().y();
        int sz = body.size().z();
        int cx = (int) Math.floor(at.x());
        int cy = (int) Math.floor(at.y());
        int cz = (int) Math.floor(at.z());
        byte c = waterClass(body, cx, cy, cz, sx, sy, sz);
        if (c == Flooding.DRY) {
            return true;
        }
        if (c != Flooding.SOLID) {
            return false;
        }
        double fx = at.x() - cx;
        double fy = at.y() - cy;
        double fz = at.z() - cz;
        double best = Math.min(fx, 1 - fx);
        int dx = fx < 0.5 ? -1 : 1;
        int dy = 0;
        int dz = 0;
        if (Math.min(fz, 1 - fz) < best) {
            best = Math.min(fz, 1 - fz);
            dx = 0;
            dz = fz < 0.5 ? -1 : 1;
        }
        if (Math.min(fy, 1 - fy) < best) {
            dx = 0;
            dz = 0;
            dy = fy < 0.5 ? -1 : 1;
        }
        return waterClass(body, cx + dx, cy + dy, cz + dz, sx, sy, sz) == Flooding.DRY;
    }

    private static byte waterClass(Body body, int x, int y, int z, int sx, int sy, int sz) {
        if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) {
            return Flooding.OUTSIDE;
        }
        return body.water()[(y * sx + x) * sz + z];
    }

    /** {@link #plotBodyAt} for one of a ship's own cells. */
    public static Body hullAt(Level level, BlockPos pos) {
        return plotBodyAt(level, pos.getX(), pos.getY(), pos.getZ(), 0);
    }

    //? if <1.21 {
    /*// Before 1.21: set while EntityMixin re-runs collideBoundingBox with the ships' shapes added (no second pass).
    public static final ThreadLocal<boolean[]> LEGACY_COLLIDING = ThreadLocal.withInitial(() -> new boolean[1]);
    *///?}

    /**
     * {@code colliders} plus the ship collision boxes (in world space, see {@link DeckGeometry}) that meet {@code box},
     * for an entity's movement. The list is returned unchanged when no ship is near.
     *
     * <p>A player on the server is left out: a player's movement is simulated by their own client, which collides with
     * the ship at the pose it shows, and the server's replay of that movement would meet the ship at the server's own
     * pose, a tick or more ahead; the difference would read as a wrong move and pull an honest player back. The
     * server's checks that a player stands on something ask {@link #anyShipBlock} instead.
     */
    public static List<VoxelShape> withShips(Entity source, Level level, List<VoxelShape> colliders,
            AABB box) {
        if (!any || (source instanceof Player && !level.isClientSide())) {
            return colliders;
        }
        Body[] bodies = BY_LEVEL.get(level);
        if (bodies == null) {
            return colliders;
        }
        List<VoxelShape> out = null;
        for (Body body : bodies) {
            if (!body.bounds().intersects(box)) {
                continue;
            }
            List<Box3> found = new ArrayList<>();
            DeckGeometry.forEachWorldBox(body.transform(), body.size(), box3(box),
                    new LevelDeckShapes(level, body.plotOrigin(), context(source, body)), found::add);
            if (found.isEmpty()) {
                continue;
            }
            if (out == null) {
                out = new ArrayList<>(colliders.size() + found.size());
                out.addAll(colliders);
            }
            for (Box3 b : found) {
                out.add(Shapes.create(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()));
            }
        }
        return out == null ? colliders : out;
    }

    /** Whether any ship block's collision box (world space) overlaps {@code box} by more than a touch. */
    public static boolean anyShipBlock(Entity source, Level level, AABB box) {
        if (!any) {
            return false;
        }
        Body[] bodies = BY_LEVEL.get(level);
        if (bodies == null) {
            return false;
        }
        for (Body body : bodies) {
            if (body.bounds().intersects(box) && DeckGeometry.touches(body.transform(), body.size(), box3(box),
                    new LevelDeckShapes(level, body.plotOrigin(), context(source, body)))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The plot position of the ship cell that holds world point {@code (x, y, z)} in {@code level}, or null when the
     * point is in no afloat ship's box: how a question vanilla asks about "the block an entity is in" (a ladder to
     * climb) is put to a ship's block instead.
     */
    public static BlockPos plotCellAt(Level level, double x, double y, double z) {
        if (!any) {
            return null;
        }
        Body[] bodies = BY_LEVEL.get(level);
        if (bodies == null) {
            return null;
        }
        for (Body body : bodies) {
            if (!body.bounds().contains(x, y, z)) {
                continue;
            }
            Point3 ship = body.transform().toShip(new Point3(x, y, z));
            int cx = (int) Math.floor(ship.x());
            int cy = (int) Math.floor(ship.y());
            int cz = (int) Math.floor(ship.z());
            if (cx >= 0 && cy >= 0 && cz >= 0 && cx < body.size().x() && cy < body.size().y()
                    && cz < body.size().z()) {
                return new BlockPos(body.plotOrigin().x() + cx, body.plotOrigin().y() + cy,
                        body.plotOrigin().z() + cz);
            }
        }
        return null;
    }

    /** Whether {@code entity} stands on a ship's block (see {@link DeckRule#supported}). */
    public static boolean supported(Entity entity) {
        Box3 feet = DeckRule.feet(box3(entity.getBoundingBox()), DeckRule.SUPPORT_REACH);
        return anyShipBlock(entity, entity.level(),
                new AABB(feet.minX(), feet.minY(), feet.minZ(), feet.maxX(), feet.maxY(), feet.maxZ()));
    }

    /** The collision context for {@code source} asked about a ship's plot: its feet at the matching plot height. */
    private static CollisionContext context(Entity source, Body body) {
        return source == null ? CollisionContext.empty()
                : new PlotCollisionContext(source, body.plotY(source.getY()));
    }

    public static Box3 box3(AABB b) {
        return new Box3(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
    }
}
