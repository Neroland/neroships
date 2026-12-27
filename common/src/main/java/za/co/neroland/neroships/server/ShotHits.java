package za.co.neroland.neroships.server;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.CannonLoad;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.CombatRules.Attacker;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.use.PlotSpace;

/** What something flying hits aboard the ships afloat: its path is carried into each ship's stored blocks. */
public final class ShotHits {

    /** How hard a round shot strikes; it cracks what it does not hole. */
    static final int ROUND_POWER = 2;

    private ShotHits() {
    }

    /** A block of an afloat ship on a path: which ship, the plot position, and where in the world. */
    public record ShipHit(ShipBodies.Body body, BlockPos pos, Vec3 at) {
    }

    /** The first ship block between {@code from} and {@code to}, leaving out ship {@code not}; null for none. */
    public static ShipHit nearest(ServerLevel level, Entity flying, Vec3 from, Vec3 to, int not) {
        ShipHit best = null;
        double closest = Double.MAX_VALUE;
        for (ShipBodies.Body body : ShipBodies.bodies(level)) {
            if (body.shipId() == not || !near(body.bounds(), from, to)) {
                continue;
            }
            Vec3 a = plot(body, from);
            Vec3 b = plot(body, to);
            BlockHitResult hit = level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    flying));
            if (hit.getType() == HitResult.Type.MISS || !PlotSpace.inHull(body.plotOrigin(), body.size(),
                    hit.getBlockPos().getX(), hit.getBlockPos().getY(), hit.getBlockPos().getZ())) {
                continue;
            }
            double d = hit.getLocation().distanceToSqr(a);
            if (d < closest) {
                closest = d;
                Point3 w = PlotSpace.toWorld(body.transform(), body.plotOrigin(),
                        new Point3(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z));
                best = new ShipHit(body, hit.getBlockPos(), new Vec3(w.x(), w.y(), w.z()));
            }
        }
        return best;
    }

    /** Somewhere to stand at a hit ship: the first free space above the block that was hit, in the world. */
    public static Vec3 footing(ServerLevel level, ShipHit hit) {
        for (int up = 1; up <= 7; up++) {
            BlockPos feet = hit.pos().above(up);
            if (open(level, feet) && open(level, feet.above())) {
                Point3 w = PlotSpace.toWorld(hit.body().transform(), hit.body().plotOrigin(),
                        new Point3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5));
                return new Vec3(w.x(), w.y(), w.z());
            }
        }
        return hit.at();
    }

    private static boolean open(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static Vec3 plot(ShipBodies.Body body, Vec3 world) {
        Point3 p = PlotSpace.toPlot(body.transform(), body.plotOrigin(), new Point3(world.x, world.y, world.z));
        return new Vec3(p.x(), p.y(), p.z());
    }

    private static boolean near(AABB b, Vec3 from, Vec3 to) {
        return Math.min(from.x, to.x) <= b.maxX + 1 && Math.max(from.x, to.x) >= b.minX - 1
                && Math.min(from.y, to.y) <= b.maxY + 1 && Math.max(from.y, to.y) >= b.minY - 1
                && Math.min(from.z, to.z) <= b.maxZ + 1 && Math.max(from.z, to.z) >= b.minZ - 1;
    }

    /** A cannon shot lands on a ship: it holes or slows her or hooks on, or only thuds where the rules protect her. */
    public static void land(ServerLevel level, ShipHit hit, CannonLoad load, Attacker attacker, int fromShip) {
        ShipRecord ship = ShipStore.get(level.getServer()).ship(hit.body().shipId()).orElse(null);
        if (ship == null) {
            return;
        }
        boolean harms = ShipCombat.mayDamage(level, ship, attacker, fromShip);
        level.playSound(null, hit.at().x, hit.at().y, hit.at().z,
                harms ? SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR : SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 1.6F, 0.8F);
        if (!harms) {
            return;
        }
        switch (load) {
            case ROUND -> blast(level, ship, hit.pos());
            case CHAIN -> ShipCombat.slow(level, ship.id());
            case GRAPPLE -> Grapples.attach(level, fromShip, ship.id());
            default -> { }
        }
    }

    /** The block it lands on takes the full blow, those beside it half. */
    private static void blast(ServerLevel level, ShipRecord ship, BlockPos pos) {
        ShipCombat.strike(level, ship, pos, ROUND_POWER);
        Set<BlockPos> beside = new HashSet<>();
        for (Direction d : Direction.values()) {
            beside.add(pos.relative(d));
        }
        for (BlockPos p : beside) {
            if (level.getRandom().nextInt(3) == 0 && PlotSpace.inHull(ship.plotOrigin(), ship.size(), p.getX(), p.getY(),
                    p.getZ())) {
                ShipCombat.strike(level, ship, p, 1);
            }
        }
    }
}
