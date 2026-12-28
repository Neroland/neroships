package za.co.neroland.neroships.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;

import za.co.neroland.neroships.block.CannonLoad;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.entity.Corsair;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.server.Grapples;
import za.co.neroland.neroships.server.Pirates;
import za.co.neroland.neroships.server.SeaMonsters;
import za.co.neroland.neroships.server.ShipAccess;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipCombat;
import za.co.neroland.neroships.server.ShipHelm;
import za.co.neroland.neroships.server.ShotHits;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.CombatRules.Attacker;
import za.co.neroland.neroships.ship.combat.PirateKind;
import za.co.neroland.neroships.ship.combat.PirateState.Stage;
import za.co.neroland.neroships.ship.storage.ShipStore;

/** A pirate cutter against a launch, in the flooded {@code fleet_yard}. */
final class PirateTests {

    private PirateTests() {
    }

    /** She comes, shoots, boards over a grapple line, is refused to everybody, loses her crew and is claimed. */
    static void piratesBoardAndAreBeaten(GameTestHelper helper) {
        SeaMonsterTests.Sea sea = new SeaMonsterTests.Sea(helper, 1, 4, 4);
        int[] ticks = {0};
        int[] hits = {0};
        int[] shots = {0};
        coming(helper, sea).then(() -> {
            sea.mend();
            hits[0] += ShipCombat.fighting(sea.server, sea.id) ? 1 : 0;
            shots[0] += sea.level.getEntities(ModEntities.CANNON_SHOT.get(), e -> e.tickCount <= 1
                    && sea.yard().contains(e.position())).size();
            helper.assertTrue(++ticks[0] < 1600, "she never hit the launch: " + shots[0] + " shots, she lies at "
                    + pirate(sea).pose() + ", the launch at " + sea.record().pose());
            return hits[0] > 0;
        }).then(() -> {
            ShipRecord pirate = pirate(sea);
            helper.assertFalse(ShipHelm.wheel(sea.owner, pirate).ok(), "pirates keep their wheel");
            helper.assertFalse(ShipHelm.claim(sea.owner, pirate).ok(), "she can't be claimed with a crew aboard");
            helper.assertFalse(ShipAccess.mayOpenContainers(sea.owner, pirate), "her holds are theirs");
            helper.assertFalse(ShipHelm.togglePeace(sea.owner, sea.record()).ok(), "no peace in the middle of a fight");
            sea.owner.setGameMode(GameType.SURVIVAL);
            Grapples.attach(sea.level, pirate.id(), sea.id);
            ticks[0] = 0;
            return true;
        }).then(() -> {
            sea.mend();
            ShipBodies.Body mine = SeaMonsters.body(sea.level, sea.id);
            // Nothing moves a mock player: it is kept on the deck beside the helm.
            sea.owner.snapTo(mine.bounds().getCenter().x, sea.record().pose().y() - 0.5, mine.bounds().getCenter().z, 0,
                    0);
            if (!Grapples.joined(pirate(sea).id(), sea.id)) {
                Grapples.attach(sea.level, pirate(sea).id(), sea.id);
            }
            long over = crew(sea).stream().filter(c -> mine.bounds().inflate(0.5).contains(c.position())).count();
            helper.assertTrue(++ticks[0] < 2400, over + " boarded, health " + sea.owner.getHealth());
            return over > 0 && sea.owner.getHealth() < sea.owner.getMaxHealth();
        }).then(() -> {
            sea.owner.setGameMode(GameType.CREATIVE);
            sea.mend();
            for (Corsair c : crew(sea)) {
                c.hurtServer(sea.level, sea.level.damageSources().playerAttack(sea.owner), 500);
            }
            helper.assertTrue(++ticks[0] < 3000, "still aboard: " + crew(sea).size());
            return crew(sea).isEmpty();
        }).then(() -> {
            sea.mend();
            helper.assertTrue(++ticks[0] < 3400, "she is not beaten without a crew");
            return ShipStore.get(sea.server).sea(pirate(sea).id()).pirate().orElseThrow().stage() == Stage.BEATEN;
        }).then(() -> {
            ShipRecord pirate = pirate(sea);
            helper.assertTrue(sea.has(ShipMilestones.FIRST_PIRATE_BEATEN), "whoever fought has the milestone");
            helper.assertFalse(sea.level.getEntitiesOfClass(ItemEntity.class, sea.yard()).isEmpty(), "corsairs drop something");
            helper.assertTrue(loot(sea, pirate) > 5, "her holds are stocked");
            ShipHelm.Outcome claimed = ShipHelm.claim(sea.owner, pirate);
            helper.assertTrue(claimed.ok(), claimed.status().getString());
            helper.assertTrue(sea.has(ShipMilestones.FIRST_PRIZE), "a prize is a milestone");
            ShipStore store = ShipStore.get(sea.server);
            helper.assertTrue(pirates(sea).isEmpty() && store.ship(pirate.id()).isPresent(), "she is an owned ship now");
            Pirates.remove(sea.server, store, sea.level, store.ship(pirate.id()).orElseThrow());
            ticks[0] = 0;
            return true;
        }).then(() -> {
            helper.assertTrue(++ticks[0] < 900, "the launch can't be moored");
            sea.level.getEntitiesOfClass(ItemEntity.class, sea.yard()).forEach(Entity::discard);
            return sea.moor();
        }).cleanup(() -> clean(sea)).start();
    }

    /** Holed by round shot she goes down with her crew, and counts as beaten. */
    static void piratesSinkAndAreSalvaged(GameTestHelper helper) {
        SeaMonsterTests.Sea sea = new SeaMonsterTests.Sea(helper, 1, 4, 4);
        int[] ticks = {0};
        coming(helper, sea).then(() -> {
            sea.mend();
            ShipRecord pirate = pirate(sea);
            ShipBodies.Body body = SeaMonsters.body(sea.level, pirate.id());
            helper.assertTrue(ShipCombat.mayDamage(sea.level, pirate, Attacker.PLAYER, sea.id), "she may be shot at");
            for (int x = 6; x < 14; x += 2) {
                BlockPos side = ShipBlocks.pos(pirate.plotOrigin()).offset(x, 2, 0);
                for (int n = 0; n < 2; n++) {
                    ShotHits.land(sea.level, new ShotHits.ShipHit(body, side, body.bounds().getCenter()),
                            CannonLoad.ROUND, Attacker.PLAYER, sea.id);
                }
            }
            Pirates.fought(sea.level, pirate.id(), sea.owner);
            return true;
        }).then(() -> {
            sea.mend();
            ShipBuoyancy.State buoy = ShipBuoyancy.known(pirate(sea).id());
            helper.assertTrue(++ticks[0] < 4000, "flood " + buoy.flood() + ", sunk " + buoy.sunk());
            return ShipStore.get(sea.server).sea(pirate(sea).id()).pirate().orElseThrow().stage() == Stage.WRECK;
        }).then(() -> {
            helper.assertTrue(sea.has(ShipMilestones.FIRST_PIRATE_BEATEN), "a sunk pirate ship is a beaten one");
            ShipStore store = ShipStore.get(sea.server);
            Pirates.remove(sea.server, store, sea.level, pirate(sea));
            helper.assertTrue(pirates(sea).isEmpty() && crew(sea).isEmpty(), "nothing of her is left");
            return true;
        }).then(sea::moor).cleanup(() -> clean(sea)).start();
    }

    private static Steps coming(GameTestHelper helper, SeaMonsterTests.Sea sea) {
        boolean[] sent = {false};
        int[] tries = {0};
        return sea.launched().then(() -> {
            // A launch in another test can take her place in storage; then she has to be sent again.
            sent[0] |= pirates(sea).isEmpty() && Pirates.send(sea.level, PirateKind.CUTTER, sea.record(), 40);
            helper.assertTrue(++tries[0] < 800, "there is room for a cutter: " + sent[0]);
            // Her crew is counted a tick after it stepped aboard.
            return sent[0] && !pirates(sea).isEmpty() && !crew(sea).isEmpty();
        }).then(() -> {
            helper.assertFalse(Pirates.send(sea.level, PirateKind.GALLEON, sea.record(), 20), "no room so close");
            helper.assertTrue(crew(sea).size() == PirateKind.CUTTER.crew(), "crew: " + crew(sea).size());
            helper.assertTrue(crew(sea).stream().filter(c -> c.role() == Corsair.Role.CAPTAIN).count() == 1, "a captain");
            return true;
        });
    }

    private static ShipRecord pirate(SeaMonsterTests.Sea sea) {
        return pirates(sea).get(0);
    }

    /** Those in this test's own yard: the tests share one world. */
    private static List<ShipRecord> pirates(SeaMonsterTests.Sea sea) {
        return ShipStore.get(sea.server).pirates().stream()
                .filter(s -> sea.yard().contains(s.pose().x(), s.pose().y(), s.pose().z())).toList();
    }

    private static List<Corsair> crew(SeaMonsterTests.Sea sea) {
        return sea.all(ModEntities.CORSAIR.get()).stream().filter(Entity::isAlive).toList();
    }

    private static int loot(SeaMonsterTests.Sea sea, ShipRecord ship) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(ShipBlocks.pos(ship.plotOrigin()), ShipBlocks.pos(ship.plotOrigin())
                .offset(ship.size().x(), ship.size().y(), ship.size().z()))) {
            BlockEntity be = sea.level.getBlockEntity(p);
            if (be instanceof Container c) {
                for (int i = 0; i < c.getContainerSize(); i++) {
                    n += c.getItem(i).isEmpty() ? 0 : 1;
                }
            }
        }
        return n;
    }

    private static void clean(SeaMonsterTests.Sea sea) {
        ShipStore store = ShipStore.get(sea.server);
        pirates(sea).forEach(s -> Pirates.remove(sea.server, store, sea.level, s));
        sea.clean();
    }
}
