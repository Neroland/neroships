package za.co.neroland.neroships.ship.freight;

//? if <1.20.5 {
/*import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.JsonOps;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.freight.FreightHold;
import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.nerolandcore.freight.FreightState;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.storage.FreightStore;
import za.co.neroland.neroships.ship.voyage.Stop;

/^* Places and the ledger, on real items; the older lines are where a plain JVM has both ready. ^/
class LegacyFreightLedgerTest {

    private static final ResourceKey<Level> HOME = world("minecraft", "overworld");
    private static final ResourceKey<Level> MARS = world("space", "mars");
    private static final FreightPlace A = new FreightPlace(HOME, new BlockPos(0, 64, 0), 48);
    private static final FreightPlace B = new FreightPlace(MARS, new BlockPos(0, 64, 0), 48);
    private static final Stop AT_A = new Stop("minecraft:overworld", new Cell(-48, 10, 48), "");
    private static final Stop AT_B = new Stop("space:mars", new Cell(5, 200, 5), "");
    private static final List<Stop> ROUTE = List.of(AT_A, AT_B);
    private static final int SHIP = 3;

    private final FreightHold hold = new FreightHold();
    private final FreightLedger ledger = new FreightLedger(hold);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static ResourceKey<Level> world(String namespace, String path) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(namespace, path));
    }

    private long send(FreightPlace from, FreightPlace to) {
        return hold.accept(from, to, List.of(new ItemStack(Items.BREAD, 12)), "").getAsLong();
    }

    private FreightState state(long number) {
        return hold.status(number).state();
    }

    @Test
    void aBerthCountsInsideThePlaceAtAnyHeightAndInItsWorldOnly() {
        assertTrue(FreightRules.in(A, AT_A));
        assertFalse(FreightRules.in(B, AT_A));
        assertFalse(FreightRules.in(A, new Stop("minecraft:overworld", new Cell(49, 64, 0), "")));
    }

    @Test
    void aShipServesTwoPlacesOnlyWithABerthInBoth() {
        assertTrue(FreightRules.serves(List.of(AT_A, AT_B), A, B));
        assertTrue(FreightRules.serves(List.of(AT_A, AT_B), B, A));
        assertFalse(FreightRules.serves(List.of(AT_A), A, B));
        assertFalse(FreightRules.serves(List.of(AT_A, AT_B), A, A), "a place to itself");
    }

    @Test
    void goodsBoardAtOneBerthAndArriveAtTheOther() {
        long out = send(A, B);
        long home = send(B, A);
        assertEquals(new FreightLedger.Handled(0, 1), ledger.call(SHIP, AT_A, ROUTE, 4, 10));
        assertEquals(1, ledger.aboard(SHIP));
        assertTrue(ledger.call(SHIP, AT_A, ROUTE, 4, 11).nothing(), "docking twice changes nothing");
        assertTrue(ledger.call(SHIP + 1, AT_B, List.of(AT_B), 4, 12).nothing(), "another ship does not have them");
        assertEquals(new FreightLedger.Handled(1, 1), ledger.call(SHIP, AT_B, ROUTE, 4, 20));
        assertEquals(FreightState.ARRIVED, state(out));
        assertEquals(FreightState.MOVING, state(home));
        assertEquals(1, hold.collect(out).size());
        assertTrue(hold.collect(out).isEmpty());
    }

    @Test
    void aShipTakesOnlyWhatSheCallsAtAndHasRoomFor() {
        long first = send(A, B);
        long second = send(A, B);
        assertTrue(ledger.call(SHIP, AT_A, List.of(AT_A), 4, 0).nothing());
        assertTrue(ledger.call(SHIP, AT_A, List.of(), 4, 0).nothing(), "a ship that takes no freight");
        assertEquals(new FreightLedger.Handled(0, 1), ledger.call(SHIP, AT_A, ROUTE, 1, 0));
        assertEquals(FreightState.MOVING, state(first));
        assertEquals(FreightState.WAITING, state(second));
        assertTrue(ledger.call(SHIP, AT_A, ROUTE, 1, 0).nothing(), "she is full");
    }

    @Test
    void goodsGoBackWhenTheShipIsGoneOrNoLongerCallsThere() {
        long number = send(A, B);
        ledger.call(SHIP, AT_A, ROUTE, 4, 0);
        assertTrue(ledger.sweep(id -> ROUTE, List.of(ROUTE), 100).isEmpty());
        assertEquals(Map.of(SHIP, 1), ledger.sweep(id -> List.of(AT_A), List.of(), 100));
        assertEquals(FreightState.RETURNED, state(number));
        assertTrue(ledger.call(SHIP, AT_B, ROUTE, 4, 200).nothing(), "she can't deliver them any more");
        assertEquals(1, hold.collect(number).size());
        assertFalse(ledger.busy());
    }

    @Test
    void goodsDoNotStayAboardForever() {
        long number = send(A, B);
        ledger.call(SHIP, AT_A, ROUTE, 4, 50);
        ledger.sweep(id -> ROUTE, List.of(ROUTE), 49 + FreightRules.ABOARD_TICKS);
        assertEquals(FreightState.MOVING, state(number));
        ledger.sweep(id -> ROUTE, List.of(ROUTE), 50 + FreightRules.ABOARD_TICKS);
        assertEquals(FreightState.RETURNED, state(number));
    }

    @Test
    void waitingGoodsGoBackOnlyAfterAWhileWithoutAShip() {
        long number = send(A, B);
        ledger.sweep(id -> List.of(), List.of(), 0);
        ledger.sweep(id -> ROUTE, List.of(ROUTE), FreightRules.UNSERVED_TICKS - 1);
        ledger.sweep(id -> List.of(), List.of(), FreightRules.UNSERVED_TICKS);
        assertEquals(FreightState.WAITING, state(number), "a ship in between starts the wait again");
        ledger.sweep(id -> List.of(), List.of(), 2 * FreightRules.UNSERVED_TICKS);
        assertEquals(FreightState.RETURNED, state(number));
    }

    @Test
    void theStoreKeepsWhoCarriesWhat() {
        FreightStore store = new FreightStore();
        long number = store.ledger().hold().accept(A, B, List.of(new ItemStack(Items.BREAD, 12)), "").getAsLong();
        assertTrue(store.isDirty());
        store.ledger().call(SHIP, AT_A, ROUTE, 4, 5);
        FreightStore read = FreightStore.CODEC.parse(JsonOps.INSTANCE,
                FreightStore.CODEC.encodeStart(JsonOps.INSTANCE, store).result().orElseThrow()).result().orElseThrow();
        assertEquals(1, read.ledger().aboard(SHIP));
        assertFalse(read.isDirty());
        read.ledger().call(SHIP, AT_B, ROUTE, 4, 6);
        assertTrue(read.isDirty());
        assertEquals(12, read.ledger().hold().collect(number).get(0).getCount());
    }
}
*///?}
