package za.co.neroland.neroships.gametest;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.progression.ProgressionGates;
import za.co.neroland.neroships.command.fixture.FixturePalette;
import za.co.neroland.neroships.command.fixture.Launch;
import za.co.neroland.neroships.command.fixture.ShipPlan;
import za.co.neroland.neroships.entity.Grasper;
import za.co.neroland.neroships.entity.GrasperArm;
import za.co.neroland.neroships.entity.Razorfin;
import za.co.neroland.neroships.entity.SeaMonster;
import za.co.neroland.neroships.entity.Tidewyrm;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.registry.ModItems;
import za.co.neroland.neroships.server.SeaMonsters;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipCombat;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShotHits;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.damage.HullDamage;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * The sea monsters against a launch with an owner, in the flooded {@code fleet_yard}: Razorfins bite a swimmer and go
 * when the ship sails in peace; a Grasper's arms stop the ship until they are cut away; the Tidewyrm fights, is hit on
 * its body, dies and leaves its scales.
 */
final class SeaMonsterTests {

    private SeaMonsterTests() {
    }

    static void razorfinsHuntSwimmers(GameTestHelper helper) {
        Sea sea = new Sea(helper, 0);
        int[] ticks = {0};
        sea.launched().then(() -> {
            helper.assertTrue(sea.send(SeaMonsters.Kind.RAZORFIN), "a pack finds water round the ship");
            int pack = sea.all(ModEntities.RAZORFIN.get()).size();
            helper.assertTrue(pack >= 3 && pack <= 5, "a pack is three to five, not " + pack);
            sea.owner.setGameMode(GameType.SURVIVAL);
            return true;
        }).then(() -> {
            // Nothing ticks a mock player: it is put in the water and told so.
            Vec3 swim = Vec3.atCenterOf(helper.absolutePos(new BlockPos(32, 6, 7)));
            sea.owner.snapTo(swim.x, swim.y, swim.z, 0, 0);
            sea.owner.baseTick();
            for (Razorfin fin : sea.all(ModEntities.RAZORFIN.get())) {
                helper.assertTrue(sea.inBasin(fin.position()), "a Razorfin stays in the water: " + fin.position());
            }
            helper.assertTrue(++ticks[0] < 1500, "no Razorfin has bitten the swimmer");
            return sea.owner.getHealth() < sea.owner.getMaxHealth();
        }).then(() -> {
            helper.assertFalse(ShipCombat.fighting(sea.server, sea.id), "Razorfins leave the hull alone");
            sea.owner.setGameMode(GameType.CREATIVE);
            ShipStore store = ShipStore.get(sea.server);
            store.setSea(sea.id, store.sea(sea.id).withPeaceful(true));
            helper.assertFalse(sea.send(SeaMonsters.Kind.RAZORFIN), "none come for a ship that sails in peace");
            ticks[0] = 0;
            return true;
        }).then(() -> {
            helper.assertTrue(++ticks[0] < 200, "the pack must leave a ship that sails in peace");
            return sea.all(ModEntities.RAZORFIN.get()).isEmpty();
        }).then(sea::moor).cleanup(sea::clean).start();
    }

    static void grasperHoldsAShip(GameTestHelper helper) {
        Sea sea = new Sea(helper, 3);
        int[] ticks = {0};
        ShipPose[] at = {null};
        sea.launched().then(() -> {
            helper.assertTrue(sea.send(SeaMonsters.Kind.GRASPER), "a Grasper finds room under the ship");
            helper.assertFalse(sea.send(SeaMonsters.Kind.GRASPER), "one great monster a ship");
            helper.assertFalse(sea.send(SeaMonsters.Kind.TIDEWYRM), "one great monster a ship");
            return true;
        }).then(() -> {
            helper.assertTrue(++ticks[0] < 1500, "the arms never took hold");
            return ShipCombat.held(sea.server, sea.id);
        }).then(() -> {
            Grasper body = sea.one(ModEntities.GRASPER.get());
            helper.assertTrue(body.holding() >= 2, "two arms hold her");
            helper.assertTrue(body.getY() + body.getBbHeight() < sea.record().waterline() - 1, "the body lies under her");
            ShipPilots.take(sea.owner, sea.record());
            ShipSailing.weigh(sea.server, sea.id);
            ShipSailing.setThrottle(sea.server, sea.id, Throttle.FULL_AHEAD);
            at[0] = ShipSailing.pose(sea.record());
            ticks[0] = 0;
            return true;
        }).then(() -> {
            sea.mend();
            helper.assertTrue(ShipSailing.throttle(sea.record()) == Throttle.FULL_AHEAD, "the telegraph is ahead");
            // As long as they hold she stays where she is, with the telegraph at full ahead.
            if (!ShipCombat.held(sea.server, sea.id)) {
                at[0] = null;
            } else if (at[0] == null) {
                at[0] = ShipSailing.pose(sea.record());
            } else {
                double moved = far(at[0], ShipSailing.pose(sea.record()));
                helper.assertTrue(moved < 0.2, "a held ship moved " + moved);
            }
            return ++ticks[0] >= 60;
        }).then(() -> {
            sea.mend();
            // Cut away every arm as it comes up.
            Grasper body = sea.one(ModEntities.GRASPER.get());
            for (GrasperArm arm : body.arms()) {
                sea.kill(arm);
            }
            helper.assertTrue(++ticks[0] < 600, "arms left: " + body.armsLeft());
            return body.armsLeft() == 0;
        }).then(() -> {
            ticks[0] = 0;
            at[0] = ShipSailing.pose(sea.record());
            return true;
        }).then(() -> {
            helper.assertTrue(++ticks[0] < 400, "she is not free without the arms");
            return !ShipCombat.held(sea.server, sea.id) && far(at[0], ShipSailing.pose(sea.record())) > 1.5;
        }).then(() -> {
            ShipSailing.anchor(sea.server, sea.id);
            ShipPilots.release(sea.owner);
            ticks[0] = 0;
            return true;
        }).then(() -> {
            sea.mend();
            Grasper body = sea.one(ModEntities.GRASPER.get());
            helper.assertTrue(body.angry(), "a Grasper without arms is angry");
            helper.assertTrue(++ticks[0] < 400, "it must come up: " + body.position());
            return body.getY() + body.getBbHeight() > sea.record().waterline();
        }).then(() -> {
            helper.assertFalse(sea.has(ShipMilestones.GRASPER_SLAIN), "it is not dead yet");
            sea.kill(sea.one(ModEntities.GRASPER.get()));
            helper.assertTrue(sea.has(ShipMilestones.GRASPER_SLAIN), "who killed it has the milestone");
            return true;
        }).then(() -> sea.all(ModEntities.GRASPER.get()).isEmpty() && sea.all(ModEntities.GRASPER_ARM.get()).isEmpty())
                .then(sea::moor).cleanup(sea::clean).start();
    }

    static void tidewyrmCanBeSlain(GameTestHelper helper) {
        Sea sea = new Sea(helper, 1);
        Set<Tidewyrm.Act> seen = EnumSet.noneOf(Tidewyrm.Act.class);
        int[] ticks = {0};
        int[] hits = {0};
        sea.launched().then(() -> {
            helper.assertTrue(sea.send(SeaMonsters.Kind.TIDEWYRM), "the Tidewyrm finds room round the ship");
            helper.assertFalse(sea.send(SeaMonsters.Kind.TIDEWYRM), "there is only one");
            return true;
        }).then(() -> {
            Tidewyrm wyrm = sea.one(ModEntities.TIDEWYRM.get());
            seen.add(wyrm.act());
            hits[0] += ShipStore.get(sea.server).sea(sea.id).damage().any() ? 1 : 0;
            sea.mend();
            helper.assertTrue(sea.inBasin(wyrm.position()), "it stays in its water: " + wyrm.position());
            helper.assertTrue(++ticks[0] < 2400, "it has only done " + seen + " and hit the hull " + hits[0] + " times");
            return seen.containsAll(EnumSet.of(Tidewyrm.Act.CIRCLE, Tidewyrm.Act.SPIT, Tidewyrm.Act.RAM,
                    Tidewyrm.Act.DIVE, Tidewyrm.Act.BREACH)) && hits[0] >= 3;
        }).then(() -> {
            Tidewyrm wyrm = sea.one(ModEntities.TIDEWYRM.get());
            Vec3 back = wyrm.part(10, 1);
            helper.assertTrue(back.distanceTo(wyrm.position()) > 5, "its body lies behind its head");
            ShotHits.CreatureHit hit = ShotHits.creature(sea.level, back.add(0, 5, 0), back.add(0, -5, 0));
            helper.assertTrue(hit != null && hit.creature() == wyrm, "a shot at its body hits it");
            sea.kill(wyrm);
            helper.assertTrue(wyrm.act() == Tidewyrm.Act.SLAIN, "dead, it sinks");
            helper.assertTrue(sea.has(ShipMilestones.TIDEWYRM_SLAIN), "who killed it has the milestone");
            int scales = 0;
            for (ItemEntity item : sea.level.getEntitiesOfClass(ItemEntity.class, wyrm.getBoundingBox().inflate(4))) {
                if (item.getItem().is(ModItems.item("wyrmscale"))) {
                    scales += item.getItem().getCount();
                    item.discard();
                }
            }
            helper.assertTrue(scales >= Tidewyrm.SCALES && scales <= Tidewyrm.SCALES + 3, "scales: " + scales);
            return true;
        }).then(() -> sea.all(ModEntities.TIDEWYRM.get()).isEmpty()).then(sea::moor).cleanup(sea::clean).start();
    }

    private static double far(ShipPose a, ShipPose b) {
        return Math.hypot(a.x() - b.x(), a.z() - b.z());
    }

    /** The flooded yard, a launch in the middle of it, and its owner. */
    static final class Sea {

        final GameTestHelper helper;
        final ServerLevel level;
        final MinecraftServer server;
        private final int atX;
        private final int atZ;
        private final ShipPlan plan = Launch.plan(false);
        ServerPlayer owner;
        private final int deeper;
        int id;

        /** {@code deeper} blocks more water than the flood tests have. */
        Sea(GameTestHelper helper, int deeper) {
            this(helper, deeper, 24, 17);
        }

        /** The same with the launch at {@code atX}, {@code atZ} of the yard. */
        Sea(GameTestHelper helper, int deeper, int atX, int atZ) {
            this.atX = atX;
            this.atZ = atZ;
            this.deeper = deeper;
            this.helper = helper;
            this.level = helper.getLevel();
            this.server = level.getServer();
        }

        Steps launched() {
            BlockPos origin = helper.absolutePos(new BlockPos(atX, ShipFloodTests.keel(plan) + deeper, atZ));
            return Steps.of(helper).then(() -> {
                helper.assertTrue(ShipCombat.dangerous(level), "the test world has dangerous seas");
                ShipBuoyancy.setBobbingForTests(0);
                ShipFloodTests.flood(helper, level, 8 + deeper);
                FixturePalette.build(level, origin, plan);
                owner = helper.makeMockServerPlayerInLevel();
                owner.snapTo(origin.getX() + 6.5, origin.getY() + 6, origin.getZ() + 3.5, 0, 0);
                return true;
            }).then(() -> {
                if (id == 0) {
                    if (!Steps.idle(server)) {
                        return false;
                    }
                    ShipTransfer.Result r = ShipTransfer.launch(level, origin.offset(ShipBlocks.pos(plan.helm())),
                            ShipTransfer.StopAt.NONE, owner);
                    helper.assertTrue(r.ok(), "launch refused: " + r.message().getString());
                    id = r.shipId();
                }
                return record().state() == ShipLifecycle.AFLOAT && !Double.isNaN(record().waterline())
                        && ShipBuoyancy.of(level, record()) != null && SeaMonsters.body(level, id) != null;
            });
        }

        ShipRecord record() {
            return ShipStore.get(server).ship(id).orElseThrow();
        }

        boolean send(SeaMonsters.Kind kind) {
            return SeaMonsters.send(level, kind, record(), owner);
        }

        <T extends Entity> List<T> all(EntityType<T> type) {
            return level.getEntitiesOfClass(Entity.class, yard()).stream().filter(e -> e.getType() == type)
                    .map(type::tryCast).toList();
        }

        <T extends Entity> T one(EntityType<T> type) {
            List<T> all = all(type);
            helper.assertTrue(all.size() == 1, "one " + type + ", not " + all.size());
            return all.get(0);
        }

        void kill(SeaMonster monster) {
            // Every blow counts: the moment of safety after one is the player's own to wait for.
            for (int n = 0; n < 60 && monster.isAlive(); n++) {
                monster.hurtServer(level, level.damageSources().playerAttack(owner), 2000);
            }
            helper.assertFalse(monster.isAlive(), monster.getType() + " can be killed");
        }

        /** What her crew would do between two blows: tar on every mark. */
        void mend() {
            ShipRecord ship = record();
            for (HullDamage.Mark mark : ShipStore.get(server).sea(id).damage().list()) {
                BlockPos pos = ShipBlocks.pos(ship.plotOrigin()).offset(ShipBlocks.pos(mark.cell()));
                ShipCombat.mend(owner, level, pos, new ItemStack(ModItems.item("tar_bucket")));
            }
        }

        boolean has(net.minecraft.resources.Identifier gate) {
            return ProgressionGates.isOpen(server, owner.getUUID(), gate);
        }

        AABB yard() {
            BlockPos a = helper.absolutePos(BlockPos.ZERO);
            return new AABB(a.getX(), a.getY() - 20, a.getZ(), a.getX() + 64, a.getY() + 60, a.getZ() + 40);
        }

        boolean inBasin(Vec3 at) {
            BlockPos a = helper.absolutePos(BlockPos.ZERO);
            return at.x > a.getX() + 1 && at.x < a.getX() + 63 && at.z > a.getZ() + 1 && at.z < a.getZ() + 39
                    && at.y > a.getY() + 0.9;
        }

        /** Puts the ship back once the fight is over: nobody moors in the middle of one. */
        boolean moor() {
            if (ShipCombat.fighting(server, id)) {
                return false;
            }
            return ShipFloodTests.moorAndRemove(helper, server, level, id, plan);
        }

        void clean() {
            ShipBuoyancy.setBobbingForTests(Double.NaN);
            level.getEntitiesOfClass(SeaMonster.class, yard()).forEach(Entity::discard);
            if (owner != null) {
                ShipPilots.release(owner);
                server.getPlayerList().remove(owner);
            }
        }
    }
}
