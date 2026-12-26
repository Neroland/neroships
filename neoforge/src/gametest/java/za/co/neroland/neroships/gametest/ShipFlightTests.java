package za.co.neroland.neroships.gametest;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.EnergyLookup;
import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.FittingBlock;
import za.co.neroland.neroships.block.LiftDriveBlockEntity;
import za.co.neroland.neroships.block.StarDriveBlockEntity;
import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.LiftDrives;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.server.StarTravel;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.motion.Steering;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.star.StarRules;
import za.co.neroland.neroships.ship.star.StarWorld;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.JournalMachine;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/** A workboat with a Lift Drive takes off, flies over the basin's wall, comes down on water, lands and glides down. */
final class ShipFlightTests {

    private static final BlockPos DECK = new BlockPos(2, 4, 6);
    private static final BlockPos DRIVE = new BlockPos(3, 1, 3);
    private static final BlockPos STAR = new BlockPos(3, 1, 1);
    private static final int WALL_X = 22;
    private static final int STAR_CHARGE = 400_000;

    /** One flight's ship, pilot and starting state. */
    private static final class Trip {
        final GameTestHelper helper;
        final ServerLevel level;
        final MinecraftServer server;
        final BlockPos origin;
        final BlockPos helm;
        ShipTransferTests.Snapshot original;
        int charge;
        int id;
        ServerPlayer pilot;
        ShipPose start;
        boolean star;
        double mark;
        int ticks;

        Trip(GameTestHelper helper) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.server = level.getServer();
            this.origin = helper.absolutePos(DECK);
            this.helm = origin.offset(Workboat.HELM);
        }

        /** Builds, charges and launches the boat, and puts a pilot at its wheel with the anchor weighed. */
        boolean launch() {
            if (!Steps.idle(server)) {
                return false;
            }
            Workboat.build(level, origin);
            if (level.getBlockEntity(origin.offset(Workboat.FURNACE)) instanceof Container furnace) {
                furnace.setItem(0, ItemStack.EMPTY);
            }
            BlockPos drive = origin.offset(DRIVE);
            level.setBlock(drive, ModBlocks.block("lift_drive").defaultBlockState(), Block.UPDATE_ALL);
            pilot = helper.makeMockServerPlayerInLevel();
            ItemStack coal = new ItemStack(Items.COAL, 2);
            LiftDrives.feed(level, drive, pilot, coal);
            helper.assertTrue(((LiftDriveBlockEntity) level.getBlockEntity(drive)).stored() == LiftDrives.FUEL_ENERGY,
                    "a piece of coal should charge the drive");
            NeroEnergyStorage power = EnergyLookup.INSTANCE.find(level, drive, Direction.UP);
            helper.assertTrue(power != null && power.insert(1000, false) == 1000,
                    "the drive should take power through Core's lookup");
            charge = LiftDrives.FUEL_ENERGY + 1000;
            if (star) {
                BlockPos at = origin.offset(STAR);
                level.setBlock(at, ModBlocks.block("star_drive").defaultBlockState(), Block.UPDATE_ALL);
                ((StarDriveBlockEntity) level.getBlockEntity(at)).add(STAR_CHARGE);
            }
            original = ShipTransferTests.Snapshot.around(level, helm);
            ShipTransfer.Result launched = ShipTransfer.launch(level, helm);
            helper.assertTrue(launched.ok(), "launch refused: " + launched.message().getString());
            id = launched.shipId();
            start = ship().pose();
            ShipPilots.take(pilot, ship());
            ShipSailing.weigh(server, id);
            return true;
        }

        ShipRecord ship() {
            return ShipStore.get(server).ship(id).orElseThrow();
        }

        Flight.Phase phase() {
            return ShipStore.get(server).phase(id);
        }

        ShipPose pose() {
            return ShipSailing.pose(ship());
        }

        LiftDriveBlockEntity drive() {
            BlockPos at = ShipBuoyancy.known(id).lifts().get(0);
            return (LiftDriveBlockEntity) shipLevel().getBlockEntity(at);
        }

        ServerLevel shipLevel() {
            return ShipTransfer.levelOf(server, ship().dimension());
        }

        StarDriveBlockEntity starDrive() {
            return (StarDriveBlockEntity) shipLevel().getBlockEntity(ShipBuoyancy.known(id).stars().get(0));
        }

        /** Keeps the Lift Drive in energy, while the ship is not between worlds. */
        void feed() {
            ShipBuoyancy.State buoy = ShipBuoyancy.known(id);
            if (buoy != null && !buoy.lifts().isEmpty()) {
                drive().add(5000);
            }
        }

        /** Puts the ship at {@code pose}, with the pilot standing where they stood on her deck. */
        void put(ShipPose pose) {
            ShipSailing.settle(server, id);
            ShipPose was = pose();
            ShipStore.get(server).put(ship().withPose(pose));
            pilot.teleportTo(pilot.getX() + pose.x() - was.x(), pilot.getY() + pose.y() - was.y(),
                    pilot.getZ() + pose.z() - was.z());
        }

        /** Where the pilot stands, seen from the helm. */
        Vec3 footing() {
            return footing(pilot);
        }

        Vec3 footing(ServerPlayer player) {
            ShipPose p = pose();
            return player.position().subtract(p.x(), p.y(), p.z());
        }

        boolean keys(int flags) {
            ShipPilots.setFlags(pilot, flags);
            return true;
        }

        boolean atLeast(int wait) {
            if (ticks++ < wait) {
                return false;
            }
            ticks = 0;
            return true;
        }

        /** Tops the drive up to its charge at launch, moors, and checks every block and item came back. */
        boolean moor(int turns) {
            if (!Steps.idle(server)) {
                return false;
            }
            LiftDriveBlockEntity drive = drive();
            drive.burn(drive.stored());
            drive.add(charge);
            if (star) {
                StarDriveBlockEntity core = starDrive();
                core.burn(core.stored());
                core.add(STAR_CHARGE);
            }
            keys(0);
            ShipPilots.release(pilot);
            ShipPose pose = pose();
            ShipTransfer.Result moored = ShipServer.moor(server, id);
            helper.assertTrue(moored.ok(), "mooring refused: " + moored.message().getString());
            BlockPos newHelm = BlockPos.containing(pose.x(), pose.y(), pose.z());
            original.assertTurned(helper, level, newHelm, turns);
            ShipTransferTests.assertIdle(helper, server, id);
            ShipTransferTests.assertNoDrops(helper, level);
            helper.assertTrue(phase() == Flight.Phase.WATER, "a moored ship's phase should be forgotten");
            level.removeBlock(newHelm.subtract(Workboat.HELM).offset(DRIVE), false);
            if (star) {
                level.removeBlock(newHelm.subtract(Workboat.HELM).offset(STAR), false);
            }
            Workboat.clear(level, newHelm.subtract(Workboat.HELM));
            return true;
        }

        void leave() {
            if (pilot != null) {
                server.getPlayerList().remove(pilot);
            }
        }
    }

    private ShipFlightTests() {
    }

    /** Up from the water, over the wall that stops a boat, back again and down onto the water, burning energy. */
    static void airshipFliesOverTheWall(GameTestHelper helper) {
        Trip t = new Trip(helper);
        double wallFace = helper.absolutePos(new BlockPos(WALL_X, 0, 0)).getX();
        double bowReach = 0.5 + (Workboat.LENGTH - 1 - Workboat.HELM.getX());
        Steps.of(helper).cleanup(t::leave)
                .then(t::launch)
                .then(() -> t.atLeast(60))
                .then(() -> {
                    // By now she has settled to her draft.
                    t.start = t.pose();
                    return t.keys(Steering.STOP);
                })
                .then(() -> t.pose().y() > t.start.y() + 14)
                .then(() -> {
                    helper.assertTrue(t.phase() == Flight.Phase.AIRBORNE, "the ship should be in the air");
                    helper.assertTrue(t.drive().stored() < t.charge, "flying should burn energy");
                    helper.assertTrue(!ShipServer.moor(t.server, t.id).ok(), "a ship in the air should not moor");
                    ShipSailing.setThrottle(t.server, t.id, Throttle.FULL_AHEAD);
                    return t.keys(0);
                })
                .then(() -> t.atLeast(20))
                .then(() -> {
                    t.mark = t.pose().y();
                    return true;
                })
                .then(() -> t.pose().x() + bowReach > wallFace + 3)
                .then(() -> {
                    helper.assertTrue(Math.abs(t.pose().y() - t.mark) < 1.0e-6, "she should hold her height");
                    ShipSailing.setThrottle(t.server, t.id, Throttle.FULL_ASTERN);
                    return true;
                })
                .then(() -> t.pose().x() < t.start.x() + 2)
                .then(() -> {
                    ShipSailing.setThrottle(t.server, t.id, Throttle.STOP);
                    return t.keys(Steering.DESCEND);
                })
                .then(() -> t.phase() == Flight.Phase.WATER)
                .then(() -> t.atLeast(20))
                .then(() -> {
                    helper.assertTrue(Math.abs(t.pose().y() - t.start.y()) < 0.05,
                            "she should float where she floated: " + (t.pose().y() - t.start.y()));
                    helper.assertTrue(!Double.isNaN(t.ship().waterline()), "she should know her waterline again");
                    return t.moor(0);
                }).start();
    }

    /** Lands exactly on a stone field, takes off again, runs dry, and turns while she sinks slowly back onto it. */
    static void airshipLandsAndGlidesDown(GameTestHelper helper) {
        Trip t = new Trip(helper);
        int fieldY = t.origin.getY() + 6;
        List<BlockPos> field = BlockPos.betweenClosedStream(t.origin.offset(-2, 6, -6), t.origin.offset(12, 6, 10))
                .map(BlockPos::immutable).toList();
        Steps.of(helper).cleanup(() -> {
            t.leave();
            field.forEach(p -> t.level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        })
                .then(t::launch)
                .then(() -> t.atLeast(5) && t.keys(Steering.STOP))
                .then(() -> t.pose().y() > t.start.y() + 12)
                .then(() -> {
                    field.forEach(p -> t.level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS));
                    return t.keys(Steering.DESCEND);
                })
                .then(() -> t.phase() == Flight.Phase.LANDED)
                .then(() -> {
                    double keel = t.pose().y() - 0.5 - Workboat.HELM.getY();
                    helper.assertTrue(Math.abs(keel - (fieldY + 1)) < 1.0e-6, "she should stand on the stone: " + keel);
                    t.mark = t.drive().stored();
                    ShipSailing.setThrottle(t.server, t.id, Throttle.FULL_AHEAD);
                    return t.keys(0);
                })
                .then(() -> t.atLeast(20))
                .then(() -> {
                    helper.assertTrue(t.drive().stored() == t.mark, "a landed ship should burn nothing");
                    helper.assertTrue(!ShipSailing.underWay(t.id), "a landed ship should not sail");
                    return t.keys(Steering.STOP);
                })
                .then(() -> t.pose().y() > fieldY + 7)
                .then(() -> {
                    t.drive().burn(t.drive().stored());
                    t.mark = t.pose().y();
                    return t.keys(Steering.RIGHT);
                })
                .then(() -> t.atLeast(40))
                .then(() -> {
                    double sunk = t.mark - t.pose().y();
                    // Her last bit of climb runs out first.
                    helper.assertTrue(sunk > 0.2 && sunk < 2.1, "she should sink slowly: " + sunk);
                    helper.assertTrue(t.pose().yaw() > 5, "she should still answer the wheel: " + t.pose().yaw());
                    return t.keys(0);
                })
                .then(() -> t.phase() == Flight.Phase.LANDED)
                .then(() -> {
                    ShipStore store = ShipStore.get(t.server);
                    ShipSailing.settle(t.server, t.id);
                    ShipPose p = t.pose();
                    store.put(t.ship().withPose(new ShipPose(p.x(), p.y(), p.z(), 0)));
                    return t.moor(0);
                }).start();
    }

    /** Docks at a tower berth in the air, hangs there on no energy until the marker goes, and comes down again. */
    static void airshipDocksAtATower(GameTestHelper helper) {
        Trip t = new Trip(helper);
        BlockPos post = helper.absolutePos(new BlockPos(WALL_X, 16, 9));
        BlockPos water = post.below(8);
        BlockState marker = ModBlocks.block("berth_marker").defaultBlockState()
                .setValue(FittingBlock.FACING, Direction.WEST);
        Steps.of(helper).cleanup(() -> {
            t.leave();
            t.level.setBlock(post, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            t.level.setBlock(water, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        })
                .then(t::launch)
                .then(() -> {
                    BerthPlan plan = new BerthPlan(Lie.BOW_IN, 17, 6, 1);
                    for (BlockPos at : new BlockPos[] {post, water}) {
                        t.level.setBlock(at, marker, Block.UPDATE_CLIENTS);
                        // The lower one is a berth for ships afloat: an airship passes it by.
                        ((BerthMarkerBlockEntity) t.level.getBlockEntity(at)).setPlan(plan.withTower(at == post));
                    }
                    return true;
                })
                .then(() -> t.atLeast(5) && t.keys(Steering.STOP))
                .then(() -> t.pose().y() > post.getY() - 1.5)
                .then(() -> {
                    ShipSailing.setThrottle(t.server, t.id, Throttle.FULL_AHEAD);
                    return t.keys(0);
                })
                .then(() -> t.pose().x() > t.start.x() + 1.5)
                .then(() -> {
                    ShipSailing.setThrottle(t.server, t.id, Throttle.STOP);
                    return true;
                })
                .then(() -> ShipSailing.docking(t.id))
                .then(() -> t.ship().anchored())
                .then(() -> {
                    ShipPose p = t.pose();
                    BlockPos helm = helper.absolutePos(new BlockPos(10, 16, 8))
                            .offset(Workboat.HELM.getX(), 0, Workboat.HELM.getZ());
                    helper.assertTrue(p.equals(new ShipPose(helm.getX() + 0.5, post.getY() + 0.5, helm.getZ() + 0.5, 0)),
                            "she should lie exactly at the tower: " + p);
                    t.mark = t.drive().stored();
                    t.start = p;
                    return true;
                })
                .then(() -> t.atLeast(60))
                .then(() -> {
                    helper.assertTrue(t.drive().stored() == t.mark, "a ship at a tower should burn nothing");
                    helper.assertTrue(t.pose().equals(t.start) && t.phase() == Flight.Phase.AIRBORNE,
                            "she should hang where she docked: " + t.pose());
                    t.drive().burn(t.drive().stored());
                    return true;
                })
                .then(() -> t.atLeast(60))
                .then(() -> {
                    helper.assertTrue(t.pose().equals(t.start), "the tower should hold her without energy");
                    t.level.setBlock(post, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    return true;
                })
                .then(() -> t.pose().y() < t.start.y() - 0.5)
                .then(() -> {
                    t.drive().add(LiftDrives.FUEL_ENERGY);
                    ShipSailing.weigh(t.server, t.id);
                    return t.keys(Steering.DESCEND);
                })
                .then(() -> t.phase() == Flight.Phase.WATER)
                .then(() -> t.moor(0)).start();
    }

    /**
     * Sets off for the End from the top of the sky and arrives with her pilot, blocks and contents; a crash on the way
     * back leaves her in exactly one world, whichever moment it strikes; then she comes home and moors whole.
     */
    static void starshipVisitsAnotherWorld(GameTestHelper helper) {
        Trip t = new Trip(helper);
        t.star = true;
        StarWorld end = world("minecraft:the_end");
        StarWorld home = world("minecraft:overworld");
        Vec3[] footing = new Vec3[3];
        // The next stop of her route is a berth in the other world, some way off from right below her.
        BlockPos berth = t.origin.offset(200, 0, 120);
        ServerPlayer[] riders = {helper.makeMockServerPlayerInLevel(), helper.makeMockServerPlayerInLevel()};
        Steps.of(helper).cleanup(() -> {
            t.leave();
            for (ServerPlayer rider : riders) {
                t.server.getPlayerList().remove(rider);
            }
        })
                .then(t::launch)
                .then(() -> t.atLeast(5) && t.keys(Steering.STOP))
                .then(() -> t.pose().y() > t.start.y() + 5)
                .then(() -> {
                    t.keys(0);
                    ShipStore.get(t.server).setVoyage(t.id, Voyage.EMPTY
                            .with(new Stop(end.dimension(), new Cell(berth.getX(), berth.getY(), berth.getZ()),
                                    "Far Pier"))
                            .with(new Stop(home.dimension(), new Cell(0, 0, 0), "Home Pier")).headingFor(0));
                    helper.assertTrue(!StarTravel.depart(t.server, t.ship(), end).ok(), "she is far too low to leave");
                    ShipPose p = t.pose();
                    t.pilot.teleportTo(p.x() - 1, p.y() - 0.5, p.z());
                    t.put(new ShipPose(p.x(), 296, p.z(), 0));
                    return true;
                })
                .then(() -> t.atLeast(5))
                .then(() -> {
                    helper.assertTrue(StarTravel.depart(t.server, t.ship(), end).ok(), "she should be ready to leave");
                    footing[0] = t.footing();
                    for (int i = 0; i < riders.length; i++) {
                        riders[i].teleportTo(t.pilot.getX() - i, t.pilot.getY(), t.pilot.getZ() + 0.5);
                        footing[i + 1] = t.footing(riders[i]);
                    }
                    t.mark = t.starDrive().stored();
                    return true;
                })
                .then(() -> {
                    t.feed();
                    return t.ship().dimension().equals(end.dimension()) && Steps.idle(t.server);
                })
                .then(() -> t.atLeast(5))
                .then(() -> {
                    helper.assertTrue(t.pilot.level().dimension().identifier().toString().equals(end.dimension()),
                            "the pilot should have come along");
                    helper.assertTrue(t.footing().distanceTo(footing[0]) < 0.6,
                            "the pilot should stand where they stood: " + t.footing() + ", was " + footing[0]);
                    for (int i = 0; i < riders.length; i++) {
                        helper.assertTrue(riders[i].level() == t.pilot.level()
                                && t.footing(riders[i]).distanceTo(footing[i + 1]) < 0.6,
                                "passenger " + i + " should have come along where they stood: " + t.footing(riders[i])
                                        + ", was " + footing[i + 1]);
                    }
                    helper.assertTrue(Math.hypot(t.pose().x() - berth.getX(), t.pose().z() - berth.getZ()) < 48,
                            "she should come out near the berth of her next stop: " + t.pose());
                    helper.assertTrue(ShipStore.get(t.server).voyage(t.id).target().orElseThrow().dimension()
                            .equals(end.dimension()), "the course moves on when she docks, not when she arrives");
                    helper.assertTrue(t.ship().anchored() && t.phase() == Flight.Phase.AIRBORNE,
                            "she should lie at anchor in the sky");
                    helper.assertTrue(ShipPilots.pilotOf(t.id).isEmpty(), "the wheel is let go");
                    helper.assertTrue(t.starDrive().stored() == t.mark - StarRules.LEAST_COST,
                            "the journey should cost its energy once: " + t.starDrive().stored());
                    return true;
                })
                .then(() -> crash(helper, t, home, ShipTransfer.StopAt.AFTER_PREPARE, JournalMachine.Recovery.ROLL_BACK))
                .then(() -> t.atLeast(25))
                .then(() -> crash(helper, t, home, ShipTransfer.StopAt.AFTER_COPY, JournalMachine.Recovery.COMPLETE))
                .then(() -> t.atLeast(25))
                .then(() -> crash(helper, t, end, ShipTransfer.StopAt.AFTER_CLEAR, JournalMachine.Recovery.COMPLETE))
                .then(() -> t.atLeast(25))
                .then(() -> crash(helper, t, home, ShipTransfer.StopAt.MID_COPY, JournalMachine.Recovery.ROLL_BACK))
                .then(() -> t.atLeast(25))
                .then(() -> StarTravel.depart(t.server, t.ship(), home).ok())
                .then(() -> {
                    t.feed();
                    return t.ship().dimension().equals(home.dimension()) && Steps.idle(t.server);
                })
                .then(() -> t.atLeast(5))
                .then(() -> {
                    t.put(new ShipPose(t.start.x(), t.start.y() + 3, t.start.z(), 0));
                    ShipPilots.take(t.pilot, t.ship());
                    ShipSailing.weigh(t.server, t.id);
                    return t.keys(Steering.DESCEND);
                })
                .then(() -> t.phase() == Flight.Phase.WATER)
                .then(() -> t.moor(0)).start();
    }

    private static StarWorld world(String dimension) {
        return new StarWorld(dimension, dimension, dimension, true, false, Optional.empty());
    }

    /** Stops a journey half way as a crash would, resolves it as the next start does, and looks for one whole ship. */
    private static boolean crash(GameTestHelper helper, Trip t, StarWorld to, ShipTransfer.StopAt stop,
            JournalMachine.Recovery expected) {
        ServerLevel target = ShipTransfer.levelOf(t.server, to.dimension());
        String from = t.ship().dimension();
        if (!Steps.idle(t.server)) {
            return false;
        }
        t.feed();
        ShipPose p = t.pose();
        StarTravel.go(t.server, t.ship(), to, target, p, stop, null);
        helper.assertTrue(ShipTransfer.recover(t.server).orElse(null) == expected, stop + " should " + expected);
        helper.assertTrue(t.ship().dimension().equals(expected == JournalMachine.Recovery.COMPLETE ? to.dimension()
                : from), "she should be in one world after " + stop + ": " + t.ship().dimension());
        helper.assertTrue(t.pilot.level().dimension().identifier().toString().equals(t.ship().dimension()),
                "the pilot should be with her after " + stop);
        return true;
    }
}
