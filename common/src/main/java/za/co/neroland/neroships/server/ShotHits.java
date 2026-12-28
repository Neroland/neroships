package za.co.neroland.neroships.server;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.CannonLoad;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.entity.GrasperArm;
import za.co.neroland.neroships.entity.Tidewyrm;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.CombatRules.Attacker;
import za.co.neroland.neroships.ship.combat.GrasperRules;
import za.co.neroland.neroships.ship.combat.WyrmRules;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.use.PlotSpace;

/** What something flying hits aboard the ships afloat: its path is carried into each ship's stored blocks. */
public final class ShotHits {

    /** How hard a round shot strikes; it cracks what it does not hole. */
    static final int ROUND_POWER = 2;
    /** Points an arm is looked at in, close enough together that no shot slips between. */
    private static final int ARM_PARTS = 9;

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

    /** A creature on a path: which one, and where along the path. */
    public record CreatureHit(LivingEntity creature, Vec3 at) {
    }

    /**
     * The first Tidewyrm or Grasper arm between {@code from} and {@code to} by its real shape: the serpent's body along
     * its trail, and an arm from its foot over to its tip. Their boxes hold only the head and the upright arm.
     */
    public static CreatureHit creature(ServerLevel level, Vec3 from, Vec3 to) {
        CreatureHit best = null;
        double first = Double.MAX_VALUE;
        Point3 a = new Point3(from.x, from.y, from.z);
        Point3 b = new Point3(to.x, to.y, to.z);
        AABB way = new AABB(from, to);
        double body = Tidewyrm.SEGMENTS * Tidewyrm.SPACING + 4;
        for (Tidewyrm wyrm : level.getEntitiesOfClass(Tidewyrm.class, way.inflate(body), LivingEntity::isAlive)) {
            for (int n = 0; n <= Tidewyrm.SEGMENTS; n++) {
                Vec3 p = wyrm.part(n, 1);
                double t = WyrmRules.meets(a, b, new Point3(p.x, p.y, p.z), WyrmRules.girth(n, Tidewyrm.SEGMENTS));
                if (t < first) {
                    first = t;
                    best = new CreatureHit(wyrm, from.lerp(to, t));
                }
            }
        }
        for (GrasperArm arm : level.getEntitiesOfClass(GrasperArm.class, way.inflate(GrasperArm.LENGTH + 2),
                LivingEntity::isAlive)) {
            Vec3 reach = arm.reach();
            for (int n = 0; n <= ARM_PARTS; n++) {
                Point3 p = GrasperRules.bend(new Point3(reach.x, reach.y, reach.z), (double) n / ARM_PARTS)
                        .plus(new Point3(arm.getX(), arm.getY(), arm.getZ()));
                double t = WyrmRules.meets(a, b, p, 0.9);
                if (t < first) {
                    first = t;
                    best = new CreatureHit(arm, from.lerp(to, t));
                }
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
