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
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.event.ThresholdEvents;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.CannonLoad;
import za.co.neroland.neroships.block.DeckCannonBlock;
import za.co.neroland.neroships.command.fixture.FixturePalette;
import za.co.neroland.neroships.command.fixture.PirateShip;
import za.co.neroland.neroships.command.fixture.ShipPlan;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.entity.Corsair;
import za.co.neroland.neroships.progression.LaunchThresholds;
import za.co.neroland.neroships.progression.ShipDeeds;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.Aim;
import za.co.neroland.neroships.ship.combat.CombatRules.Attacker;
import za.co.neroland.neroships.ship.combat.Helmsman;
import za.co.neroland.neroships.ship.combat.PirateKind;
import za.co.neroland.neroships.ship.combat.PirateState;
import za.co.neroland.neroships.ship.combat.PirateState.Stage;
import za.co.neroland.neroships.ship.crew.ShipCrew;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.MoveRule;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.PlotChunks;
import za.co.neroland.neroships.ship.storage.PlotLayout;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Pirate ships: they are built in ship storage out of loaded sight, sail like any other ship, fire their own guns and
 * grapple, and are beaten once no corsair is left or the ship goes down. A beaten ship lies there for whoever takes her,
 * and is gone some time after everybody has left. What a pirate ship is and how her fight stands is saved with her; whom
 * she is after, and who fought her, are session memory.
 */
public final class Pirates {

    /** The world total of beaten pirate ships; its scope is the dimension the last one was beaten in. */
    public static final Identifier PIRATES_BEATEN =
            Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "pirates_beaten");

    /** The most pirate ships with a crew in one world. */
    private static final int MOST = 2;
    /** How far from her prey one comes up, and how far she looks for prey. */
    private static final double COMES_AT = 72;
    private static final double SIGHT = 160;
    /** The longest shot she takes, and the longest throw of a grapple. */
    private static final double GUN_RANGE = 46;
    private static final double GRAPPLE_RANGE = 22;
    private static final int GRAPPLE_REST = 600;
    /** How long she holds her fire once her prey is in range. */
    private static final int FIRST_SHOT = 80;
    /** Ticks with nobody near before a ship with a crew, and one without, is gone. */
    private static final int LONELY = 1200;
    private static final int ABANDONED = 12_000;
    private static final int CENSUS = 20;
    /** Counts without a corsair in a row before she is beaten: their chunks may still be loading. */
    private static final int EMPTY_COUNTS = 4;
    /** Ticks without moving before she backs off, and how long she does. */
    private static final int STUCK = 60;
    private static final int BACK_OFF = 80;

    /** One ship's session. */
    private static final class Fight {
        private final Set<UUID> fought = new HashSet<>();
        private int prey;
        private Helmsman.Order order = new Helmsman.Order(Throttle.STOP, 0);
        private long nextShot;
        private long nextGrapple;
        private int lonely;
        private int empty;
        private int still;
        private int back;
        private double depth = -1;
        private double lastX;
        private double lastZ;
    }

    /** A ship whose place in storage is still loading. */
    private record Coming(ServerLevel level, PirateKind kind, ShipPlan plan, int prey, ShipPose pose, double waterline,
            int plot, Cell origin, int[] chunks, long since) {
    }

    private static final Map<Integer, Fight> FIGHTS = new HashMap<>();
    private static Coming coming;

    private Pirates() {
    }

    static void clear() {
        FIGHTS.clear();
        coming = null;
    }

    /** Takes a player out of every fight (their data is being erased). */
    public static void forget(UUID player) {
        FIGHTS.values().forEach(f -> f.fought.remove(player));
    }

    public static boolean allowed(ServerLevel level) {
        return NeroShipsConfig.pirateShips() && ShipCombat.dangerous(level);
    }

    /** How a pirate ship is steered this tick; null for any other ship, and for one that is beaten. */
    static Helmsman.Order steer(int shipId) {
        Fight fight = FIGHTS.get(shipId);
        return fight == null ? null : fight.order;
    }

    /** Pirates know their ships: with a crew aboard a heavy one still keeps up with her prey. */
    static double pace(int shipId) {
        Fight fight = FIGHTS.get(shipId);
        return fight == null || fight.order == null ? 1 : 1.8;
    }

    // ---- coming --------------------------------------------------------------------------------------------------

    /**
     * Sends a pirate ship after {@code target}. False when the rules forbid it, when there are enough of them, or when
     * there is no open, loaded water for her. She is there a moment later.
     */
    public static boolean send(ServerLevel level, PirateKind kind, ShipRecord target) {
        return send(level, kind, target, COMES_AT);
    }

    /** {@link #send(ServerLevel, PirateKind, ShipRecord)} from {@code far} blocks away at the most. */
    public static boolean send(ServerLevel level, PirateKind kind, ShipRecord target, double far) {
        ShipStore store = ShipStore.get(level.getServer());
        if (coming != null || target == null || !prey(level, target)
                || store.pirates().stream().filter(s -> store.sea(s.id()).hostile()).count() >= MOST) {
            return false;
        }
        ShipBodies.Body body = Guns.body(level, target.id());
        if (body == null) {
            return false;
        }
        ShipPlan plan = PirateShip.plan(kind);
        double from = level.getRandom().nextDouble() * 360;
        for (int n = 0; n < 16; n++) {
            // Ahead and round: the nearest rings of water may be loaded on one side only.
            ShipPose pose = place(level, plan, target, body, from + n * 67.5, n % 2 == 0 ? far : far * 0.75);
            if (pose != null) {
                return begin(level, kind, plan, target, pose);
            }
        }
        return false;
    }

    private static Cell size(ShipPlan plan) {
        return new Cell(plan.length(), plan.height(), plan.beam());
    }

    /** Where she would float {@code far} from {@code body} in direction {@code degrees}, bow to her prey; or null. */
    private static ShipPose place(ServerLevel level, ShipPlan plan, ShipRecord target, ShipBodies.Body body,
            double degrees, double far) {
        Point3 middle = Grapples.middle(body);
        double r = Math.toRadians(degrees);
        double x = middle.x() + Math.cos(r) * far;
        double z = middle.z() + Math.sin(r) * far;
        double yaw = degrees + 180 + 35;
        double draft = plan.floating(40).draft();
        Point3 pivot = new Point3(plan.helm().x() + 0.5, plan.helm().y() + 0.5, plan.helm().z() + 0.5);
        ShipTransform turned = new ShipTransform(new ShipPose(0, 0, 0, yaw), pivot);
        Point3 off = turned.toWorld(new Point3(plan.length() / 2.0, plan.helm().y() + 0.5, plan.beam() / 2.0));
        ShipPose pose = new ShipPose(x - off.x(), target.waterline() - draft + pivot.y(), z - off.z(),
                ((yaw % 360) + 360) % 360);
        for (ShipBodies.Body other : ShipBodies.bodies(level)) {
            Point3 there = Grapples.middle(other);
            if (Math.hypot(there.x() - x, there.z() - z) < plan.length()
                    + Math.hypot(other.size().x(), other.size().z()) / 2) {
                return null;
            }
        }
        return MoveRule.check(MoveRule.Hull.of(plan.cellList()), pivot, pose,
                new MoveRule.Water(draft, draft + NeroShipsConfig.keelClearance() + 1), new LevelMoveProbe(level))
                == MoveRule.Verdict.CLEAR ? pose : null;
    }

    private static boolean begin(ServerLevel level, PirateKind kind, ShipPlan plan, ShipRecord target,
            ShipPose pose) {
        PlotLayout layout = PlotLayout.fromBlocks(PlotLayout.CURRENT, NeroShipsConfig.plotOriginX(),
                NeroShipsConfig.plotOriginZ(), NeroShipsConfig.plotBaseY());
        int plot = ShipStore.get(level.getServer()).freePlotIndex(target.dimension(), layout.version());
        Cell origin = layout.origin(plot);
        int[] chunks = PlotLayout.hullChunks(origin, size(plan));
        PlotChunks.force(level, chunks, false);
        coming = new Coming(level, kind, plan, target.id(), pose, target.waterline(), plot, origin, chunks,
                level.getServer().getTickCount());
        return true;
    }

    private static void come(MinecraftServer server) {
        Coming c = coming;
        if (ShipTransfer.busy(server)) {
            return;
        }
        ShipStore store = ShipStore.get(server);
        String dimension = c.level.dimension().identifier().toString();
        if (store.freePlotIndex(dimension, PlotLayout.CURRENT) != c.plot) {
            // A launch took her place meanwhile, and its chunks with it.
            coming = null;
            return;
        }
        ShipRecord target = store.ship(c.prey).orElse(null);
        if (target == null || !prey(c.level, target) || server.getTickCount() - c.since > 600) {
            PlotChunks.unforce(c.level, c.chunks);
            coming = null;
            return;
        }
        if (!PlotChunks.loaded(c.level, c.chunks)) {
            return;
        }
        coming = null;
        put(server, store, c, dimension);
    }

    private static void put(MinecraftServer server, ShipStore store, Coming c, String dimension) {
        ServerLevel level = c.level;
        Cell size = size(c.plan);
        PlotChunks.clear(level, c.origin, size);
        FixturePalette.build(level, ShipBlocks.pos(c.origin), c.plan, (be, n) -> stock(level, be, n));
        ShipRecord ship = new ShipRecord(store.claimPirateId(), dimension, c.plot, c.origin, size, c.plan.helm(), c.pose,
                Heading.EAST, ShipLifecycle.AFLOAT, ShipCrew.NONE, "", false, PlotLayout.CURRENT, c.waterline);
        store.put(ship);
        store.setSea(ship.id(), store.sea(ship.id()).withPirate(
                new PirateState(c.kind.id(), Stage.SAILING, c.kind.crew())));
        // At the height her real weight gives her: her crew would sink into a deck that rose under them.
        ShipBuoyancy.State buoy = ShipBuoyancy.of(level, ship);
        double rest = buoy == null ? Double.NaN : ShipBuoyancy.restY(ship, buoy);
        if (!Double.isNaN(rest)) {
            ship = ship.withPose(new ShipPose(c.pose.x(), rest, c.pose.z(), c.pose.yaw()));
            store.put(ship);
        }
        ServerShipBodies.refresh(server);
        Fight fight = new Fight();
        fight.prey = c.prey;
        fight.nextGrapple = server.getTickCount() + GRAPPLE_REST / 2;
        FIGHTS.put(ship.id(), fight);
        crew(level, ship, c.kind);
        ShipBuoyancy.tellAboard(level, c.prey, "neroships.notice.pirates");
    }

    private static void crew(ServerLevel level, ShipRecord ship, PirateKind kind) {
        ShipTransform at = new ShipTransform(ShipSailing.presented(ship, level.getGameTime()), ship.pivot());
        List<Cell> stations = PirateShip.stations(kind);
        for (int n = 0; n < kind.crew() && n < stations.size(); n++) {
            Corsair one = ModEntities.CORSAIR.get().create(level, EntitySpawnReason.EVENT);
            if (one == null) {
                return;
            }
            Cell c = stations.get(n);
            Point3 p = at.toWorld(new Point3(c.x() + 0.5, c.y() + 0.1, c.z() + 0.5));
            one.snapTo(p.x(), p.y(), p.z(), (float) ship.pose().yaw() - 90, 0);
            one.enlist(ship.id(), n == 0 ? Corsair.Role.CAPTAIN
                    : n <= kind.bosuns() ? Corsair.Role.BOSUN : Corsair.Role.DECKHAND);
            level.addFreshEntity(one);
        }
    }

    /** The first chest is the captain's own. */
    private static void stock(ServerLevel level, BlockEntity be, int n) {
        if (!(be instanceof Container hold)) {
            return;
        }
        Identifier id = Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID,
                n == 0 ? "chests/pirate_captain" : "chests/pirate_hold");
        //? if >=1.20.5 {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(
                net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, id));
        //?} else {
        /*LootTable table = level.getServer().getLootData().getLootTable(id);
        *///?}
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,
                Vec3.atCenterOf(be.getBlockPos())).create(LootContextParamSets.CHEST);
        table.fill(hold, params, level.getRandom().nextLong());
        be.setChanged();
    }

    // ---- every tick ----------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        if (coming != null) {
            come(server);
        }
        ShipStore store = ShipStore.get(server);
        FIGHTS.keySet().removeIf(id -> store.sea(id).pirate().isEmpty());
        for (ShipRecord ship : store.pirates()) {
            ServerLevel level = ship.state() == ShipLifecycle.AFLOAT ? ShipTransfer.levelOf(server, ship.dimension())
                    : null;
            ShipBodies.Body body = level == null ? null : Guns.body(level, ship.id());
            ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
            if (body == null || buoy == null) {
                continue;
            }
            Fight fight = FIGHTS.computeIfAbsent(ship.id(), k -> new Fight());
            if (store.sea(ship.id()).hostile()) {
                sail(server, store, level, ship, body, buoy, fight);
            } else {
                fight.order = null;
                if ((server.getTickCount() + ship.id()) % CENSUS == 0) {
                    rest(server, store, level, ship, body, buoy, fight);
                }
            }
        }
    }

    private static boolean prey(ServerLevel level, ShipRecord ship) {
        if (!allowed(level) || ship.state() != ShipLifecycle.AFLOAT || Double.isNaN(ship.waterline())
                || !ShipCombat.mayDamage(level, ship, Attacker.PIRATE, 0)) {
            return false;
        }
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        return buoy == null || !buoy.sinking();
    }

    /** The one she is after, or the nearest other in sight; null for nobody. */
    private static ShipBodies.Body target(ServerLevel level, ShipStore store, ShipBodies.Body body, Fight fight) {
        ShipBodies.Body best = null;
        double closest = SIGHT;
        for (ShipBodies.Body other : ShipBodies.bodies(level)) {
            ShipRecord ship = store.ship(other.shipId()).orElse(null);
            if (ship == null || other.shipId() == body.shipId() || !prey(level, ship)) {
                continue;
            }
            double far = Grapples.gap(body, other) * (other.shipId() == fight.prey ? 0.5 : 1);
            if (far < closest) {
                closest = far;
                best = other;
            }
        }
        fight.prey = best == null ? 0 : best.shipId();
        return best;
    }

    private static void sail(MinecraftServer server, ShipStore store, ServerLevel level, ShipRecord ship,
            ShipBodies.Body body, ShipBuoyancy.State buoy, Fight fight) {
        long now = server.getTickCount();
        PirateState state = store.sea(ship.id()).pirate().orElseThrow();
        if (buoy.goingDown()) {
            beaten(server, store, level, ship, fight, true);
            return;
        }
        if ((now + ship.id()) % CENSUS == 0 && !census(server, store, level, ship, body, state, fight)) {
            return;
        }
        ShipBodies.Body prey = target(level, store, body, fight);
        Point3 mine = Grapples.middle(body);
        double heading = ShipSailing.pose(ship).yaw() + headingOf(ship.bow());
        boolean stuck = stuck(mine, fight);
        if (prey == null) {
            Vec3 away = nearestPlayer(level, mine);
            fight.order = Helmsman.leave(heading, away.x - mine.x(), away.z - mine.z(), stuck);
            fight.nextShot = now + FIRST_SHOT;
            return;
        }
        Point3 theirs = Grapples.middle(prey);
        double gap = Grapples.gap(body, prey);
        fight.order = Helmsman.steer(heading, theirs.x() - mine.x(), theirs.z() - mine.z(), gap,
                Grapples.joined(ship.id(), prey.shipId()), stuck);
        if (gap > GUN_RANGE) {
            fight.nextShot = Math.max(fight.nextShot, now + FIRST_SHOT / 2);
        } else if (now >= fight.nextShot && shoot(level, store, ship, body, buoy, prey, gap, fight, now)) {
            double pace = level.getDifficulty() == Difficulty.HARD ? 0.8 : level.getDifficulty() == Difficulty.EASY
                    ? 1.5 : 1;
            fight.nextShot = now + (long) (PirateKind.byId(state.kind()).fireTicks() * pace
                    * (0.7 + level.getRandom().nextDouble() * 0.6));
        }
    }

    private static double headingOf(Heading bow) {
        return Math.toDegrees(Math.atan2(bow.stepZ(), bow.stepX()));
    }

    /** Whether she has stood still for a while though her telegraph says otherwise; then she backs off for a time. */
    private static boolean stuck(Point3 at, Fight fight) {
        boolean wants = fight.order != null && fight.order.throttle() != Throttle.STOP;
        boolean moved = Math.hypot(at.x() - fight.lastX, at.z() - fight.lastZ) > 0.02;
        fight.lastX = at.x();
        fight.lastZ = at.z();
        if (fight.back > 0) {
            fight.back--;
            return true;
        }
        fight.still = wants && !moved ? fight.still + 1 : 0;
        if (fight.still > STUCK) {
            fight.still = 0;
            fight.back = BACK_OFF;
            return true;
        }
        return false;
    }

    private static Vec3 nearestPlayer(ServerLevel level, Point3 at) {
        Vec3 best = new Vec3(at.x() - 1, at.y(), at.z());
        double closest = Double.MAX_VALUE;
        for (ServerPlayer p : level.players()) {
            double d = p.position().distanceToSqr(at.x(), at.y(), at.z());
            if (d < closest) {
                closest = d;
                best = p.position();
            }
        }
        return best;
    }

    // ---- guns ----------------------------------------------------------------------------------------------------

    /** One of her guns that bears fires at her prey, a little wide of the mark. */
    private static boolean shoot(ServerLevel level, ShipStore store, ShipRecord ship, ShipBodies.Body body,
            ShipBuoyancy.State buoy, ShipBodies.Body prey, double gap, Fight fight, long now) {
        List<BlockPos> bearing = new ArrayList<>();
        Point3 mark = mark(level, store, prey, gap);
        for (BlockPos pos : buoy.guns()) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof DeckCannonBlock)
                    || level.getBlockTicks().hasScheduledTick(pos, state.getBlock())) {
                continue;
            }
            Direction side = DeckCannonBlock.side(state);
            if (Aim.toward(body.transform().vectorToShip(Aim.lob(world(body, pos), mark)), side.getStepX(),
                    side.getStepZ())) {
                bearing.add(pos);
            }
        }
        if (bearing.isEmpty()) {
            return false;
        }
        BlockPos pos = bearing.get(level.getRandom().nextInt(bearing.size()));
        CannonLoad load = CannonLoad.ROUND;
        if (gap < GRAPPLE_RANGE && now >= fight.nextGrapple && !Grapples.joined(ship.id(), prey.shipId())) {
            load = CannonLoad.GRAPPLE;
            fight.nextGrapple = now + GRAPPLE_REST / 3;
        } else if (level.getRandom().nextInt(4) == 0 || leaking(prey.shipId())) {
            // They want her, not her wreck: a ship that takes on water is only slowed and boarded.
            load = CannonLoad.CHAIN;
        }
        if (Grapples.joined(ship.id(), prey.shipId())) {
            fight.nextGrapple = now + GRAPPLE_REST;
        }
        Point3 look = body.transform().vectorToShip(Aim.lob(world(body, pos), mark));
        return Guns.fire(level, pos, level.getBlockState(pos), load, look, null);
    }

    private static boolean leaking(int shipId) {
        ShipBuoyancy.State buoy = ShipBuoyancy.known(shipId);
        return buoy != null && buoy.flooding();
    }

    private static Point3 world(ShipBodies.Body body, BlockPos pos) {
        return body.transform().toWorld(new Point3(pos.getX() - body.plotOrigin().x() + 0.5,
                pos.getY() - body.plotOrigin().y() + 0.55, pos.getZ() - body.plotOrigin().z() + 0.5));
    }

    /** Where she aims: at the side of the hull near the water, led by its way, and off by more the farther it is. */
    private static Point3 mark(ServerLevel level, ShipStore store, ShipBodies.Body prey, double gap) {
        ShipRecord ship = store.ship(prey.shipId()).orElseThrow();
        Point3 at = Grapples.middle(prey);
        double wide = 1.5 + gap * 0.12;
        double way = ShipSailing.speed(prey.shipId()) * gap / Aim.SPEED;
        double heading = Math.toRadians(ShipSailing.pose(ship).yaw() + headingOf(ship.bow()));
        return new Point3(at.x() + Math.cos(heading) * way + level.getRandom().nextGaussian() * wide,
                ship.waterline() + 0.8 + level.getRandom().nextGaussian() * wide * 0.4,
                at.z() + Math.sin(heading) * way + level.getRandom().nextGaussian() * wide);
    }

    // ---- the fight -----------------------------------------------------------------------------------------------

    /** {@code player} hit ship {@code shipId} or one of her crew. */
    public static void fought(ServerLevel level, int shipId, ServerPlayer player) {
        if (ShipCombat.sea(level, shipId).hostile()) {
            FIGHTS.computeIfAbsent(shipId, k -> new Fight()).fought.add(player.getUUID());
        }
    }

    /** Whether anybody plays within {@code far} of {@code body}. */
    private static boolean near(ServerLevel level, ShipBodies.Body body, double far) {
        Vec3 at = body.bounds().getCenter();
        return level.players().stream().anyMatch(p -> !p.isSpectator() && p.position().distanceToSqr(at) < far * far);
    }

    /** Counts her crew. False when that ended the fight or she is gone. */
    private static boolean census(MinecraftServer server, ShipStore store, ServerLevel level, ShipRecord ship,
            ShipBodies.Body body, PirateState state, Fight fight) {
        if (!allowed(level) && ShipBuoyancy.aboard(level, ship.id()).isEmpty()) {
            remove(server, store, level, ship);
            return false;
        }
        if (!near(level, body, SIGHT)) {
            fight.lonely += CENSUS;
            if (fight.lonely >= LONELY) {
                remove(server, store, level, ship);
                return false;
            }
            return true;
        }
        fight.lonely = 0;
        int crew = level.getEntities(ModEntities.CORSAIR.get(), c -> c.isAlive() && c.ship() == ship.id()).size();
        if (crew != state.crew()) {
            store.setSea(ship.id(), store.sea(ship.id()).withPirate(state.withCrew(crew)));
        }
        fight.empty = crew == 0 ? fight.empty + 1 : 0;
        if (fight.empty >= EMPTY_COUNTS) {
            beaten(server, store, level, ship, fight, false);
            return false;
        }
        return true;
    }

    private static void beaten(MinecraftServer server, ShipStore store, ServerLevel level, ShipRecord ship, Fight fight,
            boolean sinking) {
        PirateState state = store.sea(ship.id()).pirate().orElseThrow();
        store.setSea(ship.id(), store.sea(ship.id()).withPirate(state.withStage(Stage.BEATEN)));
        fight.order = null;
        fight.lonely = 0;
        Grapples.forget(ship.id());
        if (fight.fought.isEmpty()) {
            return;
        }
        String key = sinking ? "neroships.notice.pirates_sunk" : "neroships.notice.pirates_beaten";
        for (UUID player : fight.fought) {
            ShipMilestones.record(server, player, ShipMilestones.FIRST_PIRATE_BEATEN);
            ShipDeeds.report(server, player, ShipDeeds.PIRATES_BEATEN);
            ServerPlayer online = server.getPlayerList().getPlayer(player);
            if (online != null) {
                ShipNotices.good(online, Component.translatable(key), Component.translatable(key + ".body"));
            }
        }
        fight.fought.clear();
        int total = store.countPirateBeaten();
        for (long mark : LaunchThresholds.crossed(total - 1, total)) {
            ThresholdEvents.fire(NeroShipsCommon.MOD_ID, new ThresholdEvents.ThresholdCrossing(PIRATES_BEATEN,
                    ship.dimension(), total, mark, true));
        }
    }

    // ---- afterwards ----------------------------------------------------------------------------------------------

    /** A beaten ship: she becomes a wreck once she lies on the bottom, and is gone when nobody comes back to her. */
    private static void rest(MinecraftServer server, ShipStore store, ServerLevel level, ShipRecord ship,
            ShipBodies.Body body, ShipBuoyancy.State buoy, Fight fight) {
        PirateState state = store.sea(ship.id()).pirate().orElseThrow();
        boolean settled = buoy.goingDown() && buoy.sunk() > 0 && buoy.sunk() == fight.depth;
        fight.depth = buoy.sunk();
        if (state.stage() == Stage.BEATEN && settled) {
            store.setSea(ship.id(), store.sea(ship.id()).withPirate(state.withStage(Stage.WRECK)));
        }
        fight.lonely = near(level, body, SIGHT) || ShipPilots.piloted(ship.id()) ? 0 : fight.lonely + CENSUS;
        if (fight.lonely >= ABANDONED) {
            remove(server, store, level, ship);
        }
    }

    /** Takes a pirate ship and what is left of her crew out of the world. */
    public static void remove(MinecraftServer server, ShipStore store, ServerLevel level, ShipRecord ship) {
        List<Corsair> crew = new ArrayList<>(level.getEntities(ModEntities.CORSAIR.get(), c -> c.ship() == ship.id()));
        for (Corsair c : crew) {
            c.discard();
        }
        ShipPilots.pilotOf(ship.id()).ifPresent(ShipPilots::release);
        Grapples.forget(ship.id());
        Guns.forget(ship.id());
        FIGHTS.remove(ship.id());
        store.remove(ship.id());
        ShipBuoyancy.forget(ship.id());
        PlotChunks.clear(level, ship.plotOrigin(), ship.size());
        PlotChunks.release(level, ship);
        ServerShipBodies.refresh(server);
    }

    /** {@code player} claimed ship {@code ship}: if she was a pirate ship she is theirs now, like any other. */
    static void claimed(MinecraftServer server, ServerPlayer player, int ship) {
        ShipStore store = ShipStore.get(server);
        if (store.sea(ship).pirate().isPresent()) {
            store.setSea(ship, store.sea(ship).withPirate(null));
            FIGHTS.remove(ship);
            ShipMilestones.record(server, player.getUUID(), ShipMilestones.FIRST_PRIZE);
        }
    }
}
