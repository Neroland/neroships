package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.ShipBlockPlaces;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.entity.SeaMonster;
import za.co.neroland.neroships.progression.ShipDeeds;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.CombatRules.Attacker;
import za.co.neroland.neroships.ship.combat.GrasperRules;
import za.co.neroland.neroships.ship.combat.Swim;
import za.co.neroland.neroships.ship.combat.WyrmRules;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * The sea monsters' side of the world: whether they may act, where they come up, what they do to a hull and the people
 * on it, and who fought one. Everything reads loaded chunks only. Who fought is kept by the monster in session memory,
 * from damage they did themselves, and is gone when it dies, when it leaves or when the server stops.
 */
public final class SeaMonsters {

    public enum Kind {
        RAZORFIN,
        GRASPER,
        TIDEWYRM
    }

    /** The most of each in one level. */
    private static final int MOST_RAZORFINS = 12;
    private static final int MOST_GRASPERS = 3;
    private static final int MOST_WYRMS = 1;
    /** How far down water is looked at, and how much of it a pack and a Grasper need. */
    private static final int LOOK_DOWN = 24;
    private static final int PACK_DEPTH = 3;
    private static final double GRASPER_ROOM = 4.4;

    private static final Map<UUID, Set<UUID>> FOUGHT = new HashMap<>();

    private SeaMonsters() {
    }

    static void clear() {
        FOUGHT.clear();
    }

    // ---- sending them --------------------------------------------------------------------------------------------

    /**
     * Sends a monster after {@code target}. False when the rules forbid it, when there are enough of its kind already or
     * another great one has this ship, or when there is no loaded water with room for it. {@code pilot} may be null; they
     * are told with those aboard.
     */
    public static boolean send(ServerLevel level, Kind kind, ShipRecord target, ServerPlayer pilot) {
        ShipRecord ship = target == null ? null : prey(level, target.id());
        ShipBodies.Body body = ship == null ? null : body(level, ship.id());
        if (body == null) {
            return false;
        }
        boolean sent = switch (kind) {
            case RAZORFIN -> pack(level, ship, body);
            case GRASPER -> !besieged(level, ship.id()) && count(level, ModEntities.GRASPER.get()) < MOST_GRASPERS
                    && grasper(level, ship, body);
            case TIDEWYRM -> !besieged(level, ship.id()) && count(level, ModEntities.TIDEWYRM.get()) < MOST_WYRMS
                    && wyrm(level, ship, body);
        };
        if (sent) {
            String key = kind == Kind.RAZORFIN ? "neroships.notice.razorfins"
                    : kind == Kind.GRASPER ? "neroships.notice.grasper" : "neroships.notice.tidewyrm";
            tell(level, ship.id(), key);
            if (pilot != null && !ShipBuoyancy.aboard(level, ship.id()).contains(pilot)) {
                ShipNotices.warn(pilot, net.minecraft.network.chat.Component.translatable(key),
                        net.minecraft.network.chat.Component.translatable(key + ".body"));
            }
        }
        return sent;
    }

    private static int count(ServerLevel level, EntityType<? extends SeaMonster> type) {
        return level.getEntities(type, e -> e.isAlive()).size();
    }

    /** Whether a Grasper or the Tidewyrm has ship {@code shipId} already. */
    private static boolean besieged(ServerLevel level, int shipId) {
        return !level.getEntities(ModEntities.GRASPER.get(), e -> e.isAlive() && e.ship() == shipId).isEmpty()
                || !level.getEntities(ModEntities.TIDEWYRM.get(), e -> e.isAlive() && e.ship() == shipId).isEmpty();
    }

    private static boolean pack(ServerLevel level, ShipRecord ship, ShipBodies.Body body) {
        int room = MOST_RAZORFINS - count(level, ModEntities.RAZORFIN.get());
        int want = Math.min(room, 3 + level.getRandom().nextInt(3));
        double ring = Math.hypot(body.size().x(), body.size().z()) / 2 + 8;
        int came = 0;
        double from = level.getRandom().nextDouble() * 360;
        for (int n = 0; n < 24 && came < want; n++) {
            // Close together where the first one found water, and on round the ship where there is none.
            Vec3 at = around(body, ring + level.getRandom().nextDouble() * 3, from + n * 15);
            double floor = floor(level, at.x, ship.waterline(), at.z);
            if (ship.waterline() - floor >= PACK_DEPTH) {
                put(level, ModEntities.RAZORFIN.get(), ship, new Vec3(at.x, ship.waterline() - 1.8, at.z), from + n * 15);
                came++;
            }
        }
        return came > 0;
    }

    private static boolean grasper(ServerLevel level, ShipRecord ship, ShipBodies.Body body) {
        Vec3 middle = world(body, new Point3(body.size().x() / 2.0, 0, body.size().z() / 2.0));
        double keel = keel(level, ship);
        double y = keel - GRASPER_ROOM;
        double floor = floor(level, middle.x, keel, middle.z);
        if (Double.isNaN(floor) || floor > y) {
            return false;
        }
        int of = GrasperRules.arms(body.size().x(), body.size().z());
        int places = 0;
        for (int n = 0; n < of; n++) {
            GrasperRules.Foot f = GrasperRules.foot(n, of, body.size().x(), body.size().z());
            Vec3 at = world(body, new Point3(f.x(), 0, f.z()));
            if (ship.waterline() - floor(level, at.x, ship.waterline(), at.z) >= PACK_DEPTH) {
                places++;
            }
        }
        if (places <= GrasperRules.HOLDERS) {
            return false;
        }
        put(level, ModEntities.GRASPER.get(), ship, new Vec3(middle.x, y, middle.z), ship.pose().yaw());
        return true;
    }

    private static boolean wyrm(ServerLevel level, ShipRecord ship, ShipBodies.Body body) {
        double ring = WyrmRules.radius(body.size().x(), body.size().z());
        double from = level.getRandom().nextDouble() * 360;
        int deep = 0;
        Vec3 best = null;
        double bestAngle = 0;
        for (int n = 0; n < 12; n++) {
            Vec3 at = around(body, ring, from + n * 30);
            if (ship.waterline() - floor(level, at.x, ship.waterline(), at.z) >= WyrmRules.DEPTH) {
                deep++;
                best = best == null ? at : best;
                bestAngle = best == at ? from + n * 30 : bestAngle;
            }
        }
        if (deep < 8) {
            return false;
        }
        put(level, ModEntities.TIDEWYRM.get(), ship, new Vec3(best.x, ship.waterline() - 6, best.z), bestAngle);
        return true;
    }

    private static Vec3 around(ShipBodies.Body body, double far, double degrees) {
        Vec3 middle = body.bounds().getCenter();
        double r = Math.toRadians(degrees);
        return new Vec3(middle.x + Math.cos(r) * far, middle.y, middle.z + Math.sin(r) * far);
    }

    private static void put(ServerLevel level, EntityType<? extends SeaMonster> type, ShipRecord ship, Vec3 at,
            double yaw) {
        SeaMonster monster = type.create(level, EntitySpawnReason.EVENT);
        if (monster != null) {
            monster.setShip(ship.id());
            monster.snapTo(at.x, at.y, at.z, (float) yaw, 0.0F);
            level.addFreshEntity(monster);
        }
    }

    // ---- the rules -----------------------------------------------------------------------------------------------

    /** Whether sea monsters may act in this level at all. */
    public static boolean allowed(ServerLevel level) {
        return NeroShipsConfig.seaMonsters() && ShipCombat.dangerous(level);
    }

    /**
     * Ship {@code shipId} when a monster here may go for her now: afloat on the water, not going down
     * already, and not protected. Else null.
     */
    public static ShipRecord prey(ServerLevel level, int shipId) {
        if (shipId == 0 || !allowed(level)) {
            return null;
        }
        ShipRecord ship = ShipStore.get(level.getServer()).ship(shipId).orElse(null);
        if (ship == null || ship.state() != ShipLifecycle.AFLOAT || Double.isNaN(ship.waterline())
                || body(level, shipId) == null || !ShipCombat.mayDamage(level, ship, Attacker.MONSTER, 0)) {
            return null;
        }
        ShipBuoyancy.State buoy = ShipBuoyancy.known(shipId);
        return buoy != null && buoy.sinking() ? null : ship;
    }

    public static ShipBodies.Body body(ServerLevel level, int shipId) {
        return shipId == 0 ? null : Guns.body(level, shipId);
    }

    /** The ship nearest to {@code at} within {@code far} that a monster may go for, or 0. */
    public static int nearestPrey(ServerLevel level, Vec3 at, double far) {
        int best = 0;
        double closest = far * far;
        for (ShipBodies.Body body : ShipBodies.bodies(level)) {
            double d = body.bounds().getCenter().distanceToSqr(at);
            if (d < closest && prey(level, body.shipId()) != null) {
                closest = d;
                best = body.shipId();
            }
        }
        return best;
    }

    // ---- who fought ----------------------------------------------------------------------------------------------

    /** {@code monster} was hurt; a player whose own doing that was has a part in the fight. */
    public static void fought(SeaMonster monster, DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            FOUGHT.computeIfAbsent(monster.fight(), k -> new HashSet<>()).add(player.getUUID());
        }
    }

    /** It died: everybody who had a part in the fight has the milestone. */
    public static void slain(ServerLevel level, SeaMonster monster) {
        Set<UUID> who = FOUGHT.remove(monster.fight());
        if (who != null && monster.milestone() != null) {
            for (UUID player : who) {
                ShipMilestones.record(level.getServer(), player, monster.milestone());
                ShipDeeds.report(level.getServer(), player, ShipDeeds.SEA_MONSTER_SLAIN);
            }
        }
    }

    /** It is gone for good, dead or not. */
    public static void gone(SeaMonster monster) {
        FOUGHT.remove(monster.getUUID());
    }

    /** Takes a player out of every fight (their data is being erased). */
    public static void forget(UUID player) {
        FOUGHT.values().forEach(who -> who.remove(player));
    }

    // ---- water ---------------------------------------------------------------------------------------------------

    /** Where there is water in the loaded part of {@code level}. */
    public static Swim.Water water(ServerLevel level) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        return (x, y, z) -> {
            cursor.set((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
            LevelChunk chunk = level.getChunkSource().getChunkNow(cursor.getX() >> 4, cursor.getZ() >> 4);
            return chunk != null && !level.isOutsideBuildHeight(cursor.getY())
                    && chunk.getBlockState(cursor).getFluidState().is(FluidTags.WATER);
        };
    }

    /**
     * The height of the bottom under water whose surface is at {@code surface}, at most {@value #LOOK_DOWN} blocks down;
     * {@link Double#NaN} without water there, or where nothing is loaded.
     */
    public static double floor(ServerLevel level, double x, double surface, double z) {
        Swim.Water water = water(level);
        int top = (int) Math.floor(surface - 0.3);
        if (!water.at(x, top, z)) {
            return Double.NaN;
        }
        int y = top;
        while (y > top - LOOK_DOWN && water.at(x, y - 1, z)) {
            y--;
        }
        return y;
    }

    /** The height of the ship's lowest layer in the world. */
    public static double keel(ServerLevel level, ShipRecord ship) {
        ShipBodies.Body body = body(level, ship.id());
        return body == null ? ship.waterline() : body.transform().toWorld(Point3.ZERO).y();
    }

    // ---- the hull ------------------------------------------------------------------------------------------------

    /** A point in ship space, in the world. */
    public static Vec3 world(ShipBodies.Body body, Point3 at) {
        Point3 w = body.transform().toWorld(at);
        return new Vec3(w.x(), w.y(), w.z());
    }

    /** The middle of the top of stored block {@code pos}, in the world. */
    public static Vec3 seen(ShipBodies.Body body, BlockPos pos) {
        return world(body, new Point3(pos.getX() - body.plotOrigin().x() + 0.5, pos.getY() - body.plotOrigin().y() + 1,
                pos.getZ() - body.plotOrigin().z() + 0.5));
    }

    private static boolean solid(ServerLevel level, ShipBodies.Body body, BlockPos pos) {
        return PlotSpace.inHull(body.plotOrigin(), body.size(), pos.getX(), pos.getY(), pos.getZ())
                && level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
                && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static BlockPos stored(ShipBodies.Body body, double x, double y, double z) {
        return new BlockPos(body.plotOrigin().x() + (int) Math.floor(x), body.plotOrigin().y() + (int) Math.floor(y),
                body.plotOrigin().z() + (int) Math.floor(z));
    }

    /** The highest block of the column at ship space {@code x}, {@code z}, from layer {@code from} down; or null. */
    private static BlockPos top(ServerLevel level, ShipBodies.Body body, double x, int from, double z) {
        for (int y = Math.min(from, body.size().y() - 1); y >= 0; y--) {
            BlockPos pos = stored(body, x, y, z);
            if (solid(level, body, pos)) {
                return pos;
            }
        }
        return null;
    }

    /** The deck or rail an arm at {@code foot} bends over: the top of the second column it meets, or of the first. */
    public static BlockPos deck(ServerLevel level, ShipBodies.Body body, GrasperRules.Foot foot) {
        BlockPos first = null;
        for (int d = 1; d <= 7; d++) {
            BlockPos pos = top(level, body, foot.x() + foot.inX() * d, body.size().y() - 1, foot.z() + foot.inZ() * d);
            if (pos != null && first != null) {
                // Not up a mast: an arm reaches over the side, not much higher.
                return pos.getY() > first.getY() + 2 ? first : pos;
            }
            first = pos == null ? first : pos;
        }
        return first;
    }

    /** The first block of the ship's side inward from {@code foot} at world height {@code y}; or null. */
    public static BlockPos side(ServerLevel level, ShipBodies.Body body, GrasperRules.Foot foot, double y) {
        double layer = y - world(body, Point3.ZERO).y;
        for (int d = 1; d <= 7; d++) {
            BlockPos pos = stored(body, foot.x() + foot.inX() * d, layer, foot.z() + foot.inZ() * d);
            if (solid(level, body, pos)) {
                return pos;
            }
        }
        return null;
    }

    /** The deck block under somebody aboard within {@code far} of {@code from}, picked at random; null for nobody. */
    public static BlockPos underfoot(ServerLevel level, ShipBodies.Body body, Vec3 from, double far) {
        List<BlockPos> under = new ArrayList<>();
        for (ServerPlayer p : aboard(level, body.shipId())) {
            if (Math.hypot(p.getX() - from.x, p.getZ() - from.z) <= far) {
                Point3 s = body.transform().toShip(new Point3(p.getX(), p.getY(), p.getZ()));
                BlockPos pos = top(level, body, s.x(), (int) Math.floor(s.y() + 0.1), s.z());
                if (pos != null) {
                    under.add(pos);
                }
            }
        }
        return under.isEmpty() ? null : under.get(level.getRandom().nextInt(under.size()));
    }

    /** The first hull block from {@code from} toward the middle of the ship, at most {@code far} away; or null. */
    public static BlockPos toward(ServerLevel level, SeaMonster monster, ShipBodies.Body body, Vec3 from, double far) {
        Vec3 middle = body.bounds().getCenter();
        Vec3 way = new Vec3(middle.x - from.x, 0, middle.z - from.z);
        if (way.lengthSqr() < 1.0e-6) {
            return null;
        }
        // A little lower and higher too: a low hull and a high one both have a side to meet.
        for (double y : new double[] {0, -0.8, 0.8, -1.6}) {
            Vec3 a = from.add(0, y, 0);
            ShotHits.ShipHit hit = ShotHits.nearest(level, monster, a, a.add(way.normalize().scale(far)), 0);
            if (hit != null && hit.body().shipId() == body.shipId()) {
                return hit.pos();
            }
        }
        return null;
    }

    /**
     * A blow of {@code power} on stored block {@code pos}, and with the chance {@code beside} one of 1 on each of the
     * blocks round it. Asks the rules first.
     */
    public static void batter(ServerLevel level, ShipRecord ship, BlockPos pos, int power, float beside) {
        if (!allowed(level) || !ShipCombat.mayDamage(level, ship, Attacker.MONSTER, 0)) {
            return;
        }
        // Once she leaks most blows only shake her, so that her crew has a chance to mend.
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        if (buoy != null && buoy.flooding() && level.getRandom().nextInt(3) != 0) {
            Vec3 at = ShipBlockPlaces.seen(level, pos, 0.5);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 1.6F,
                    0.7F);
            return;
        }
        ShipCombat.strike(level, ship, pos, power);
        for (Direction d : Direction.values()) {
            BlockPos p = pos.relative(d);
            if (level.getRandom().nextFloat() < beside && PlotSpace.inHull(ship.plotOrigin(), ship.size(), p.getX(),
                    p.getY(), p.getZ())) {
                ShipCombat.strike(level, ship, p, 1);
            }
        }
    }

    /** Arms have hold of ship {@code shipId} this tick. */
    public static void hold(ServerLevel level, int shipId) {
        ShipCombat.hold(level, shipId);
    }

    public static void tell(ServerLevel level, int shipId, String key) {
        ShipBuoyancy.tellAboard(level, shipId, key);
    }

    /** The players aboard ship {@code shipId}. */
    public static List<ServerPlayer> aboard(ServerLevel level, int shipId) {
        List<ServerPlayer> crew = new ArrayList<>(ShipBuoyancy.aboard(level, shipId));
        crew.removeIf(p -> p.isSpectator() || !p.isAlive());
        return crew;
    }

    // ---- people --------------------------------------------------------------------------------------------------

    /** Hurts every living thing in {@code box} but the monsters themselves. Returns how many it hurt. */
    public static int hurtNear(ServerLevel level, SeaMonster by, AABB box, float damage) {
        if (!allowed(level)) {
            return 0;
        }
        int hurt = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, SeaMonsters::mayHurt)) {
            if (by.harm(level, e, damage)) {
                hurt++;
            }
        }
        return hurt;
    }

    private static boolean mayHurt(LivingEntity e) {
        return e.isAlive() && !e.isSpectator() && !(e instanceof SeaMonster) && !(e instanceof ArmorStand);
    }

    /** One tick of a ball of brine from {@code from} to {@code to}: whether it burst on a ship, the ground or the sea. */
    public static boolean brineLands(ServerLevel level, SeaMonster by, Vec3 from, Vec3 to) {
        if (!level.hasChunk((int) Math.floor(to.x) >> 4, (int) Math.floor(to.z) >> 4)) {
            return true;
        }
        ShotHits.ShipHit ship = ShotHits.nearest(level, by, from, to, 0);
        HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, by));
        Vec3 at = ship != null ? ship.at() : wall.getType() != HitResult.Type.MISS ? wall.getLocation() : null;
        if (at == null) {
            for (Entity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(0.4),
                    SeaMonsters::mayHurt)) {
                at = e.position();
            }
        }
        if (at == null) {
            return false;
        }
        if (ship != null) {
            ShipRecord hit = prey(level, ship.body().shipId());
            if (hit != null) {
                batter(level, hit, ship.pos(), 2, 0.3F);
            }
        }
        hurtNear(level, by, new AABB(at.x - 2.2, at.y - 1.5, at.z - 2.2, at.x + 2.2, at.y + 2.5, at.z + 2.2), BRINE);
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.3, at.z, 120, 1.2, 0.5, 1.2, 0.3);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 1.6F, 0.7F);
        return true;
    }

    /** What a ball of brine does to those it bursts on. */
    private static final float BRINE = 6;
}
