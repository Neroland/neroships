package za.co.neroland.neroships.gametest;

import java.util.function.Consumer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

import za.co.neroland.neroships.NeroShipsCommon;

/**
 * Development-only server GameTests for NeroShips (26.4 NeoForge cell). Each test is a vanilla
 * {@code test_function} paired with a data-driven {@code test_instance} under
 * {@code data/neroships_gametest/test_instance}. Tests that hold the server's one transfer slot over several ticks
 * (sliced launches and moorings, the gallery's fleet) use the test environment
 * {@code neroships_gametest:sliced_transfers}, so they run in a batch of their own. Run with {@code gradlew :neoforge:26.4:runGameTestServer}.
 */
@Mod(NeroShipsGameTests.MOD_ID)
public final class NeroShipsGameTests {

    public static final String MOD_ID = "neroships_gametest";

    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, MOD_ID);

    static {
        FUNCTIONS.register("creative_tab_registered", () -> NeroShipsGameTests::creativeTabRegistered);
        FUNCTIONS.register("launch_moor_conserves", () -> ShipTransferTests::launchMoorConserves);
        FUNCTIONS.register("blocked_mooring_changes_nothing", () -> ShipTransferTests::blockedMooringChangesNothing);
        FUNCTIONS.register("unfinished_journal_leaves_one_copy",
                () -> ShipTransferTests::unfinishedJournalLeavesOneCopy);
        FUNCTIONS.register("sail_stops_at_wall_then_moors", () -> ShipSailingTests::sailStopsAtWallThenMoors);
        FUNCTIONS.register("airship_flies_over_the_wall", () -> ShipFlightTests::airshipFliesOverTheWall);
        FUNCTIONS.register("airship_lands_and_glides_down", () -> ShipFlightTests::airshipLandsAndGlidesDown);
        FUNCTIONS.register("airship_docks_at_a_tower", () -> ShipFlightTests::airshipDocksAtATower);
        FUNCTIONS.register("starship_visits_another_world", () -> ShipFlightTests::starshipVisitsAnotherWorld);
        FUNCTIONS.register("deck_carries_riders", () -> ShipDeckTests::deckCarriesRiders);
        FUNCTIONS.register("sleeper_sails_in_hammock", () -> ShipSleepTests::sleeperSailsInHammock);
        FUNCTIONS.register("beds_and_seats_aboard", () -> ShipFurnitureTests::bedsAndSeatsAboard);
        FUNCTIONS.register("nerodecor_rooms_aboard", () -> ShipFurnitureTests::neroDecorAboard);
        FUNCTIONS.register("nerodecor_rooms_stay_whole", () -> ShipFurnitureTests::neroDecorStaysWhole);
        FUNCTIONS.register("use_ship_blocks_aboard", () -> ShipUseTests::useShipBlocksAboard);
        FUNCTIONS.register("gallery_builds_and_clears", () -> GalleryTests::galleryBuildsAndClears);
        FUNCTIONS.register("owner_pilots_and_anchors", () -> ShipCrewTests::ownerPilotsAndAnchors);
        FUNCTIONS.register("stranger_cannot_pilot_or_open", () -> ShipCrewTests::strangerCannotPilotOrOpen);
        FUNCTIONS.register("crew_opens_containers", () -> ShipCrewTests::crewOpensContainers);
        FUNCTIONS.register("cut_leaves_the_pier", () -> LaunchPreviewTests::cutLeavesThePier);
        FUNCTIONS.register("trim_never_splits_a_door", () -> LaunchPreviewTests::trimNeverSplitsADoor);
        FUNCTIONS.register("ship_docks_in_a_berth", () -> ShipBerthTests::shipDocksInABerth);
        FUNCTIONS.register("hoist_loads_and_unloads", () -> ShipCargoTests::hoistLoadsAndUnloads);
        FUNCTIONS.register("ship_carries_colony_freight", () -> ShipFreightTests::shipCarriesColonyFreight);
        FUNCTIONS.register("every_block_places_and_works", () -> ContentTests::everyBlockPlacesAndWorks);
        FUNCTIONS.register("multi_chunk_launch_sails_and_moors",
                () -> ShipFleetTests::multiChunkLaunchSailsAndMoors);
        FUNCTIONS.register("heavy_ship_floats_deeper", () -> ShipFleetTests::heavyShipFloatsDeeper);
        FUNCTIONS.register("sliced_transfer_recovers", () -> ShipFleetTests::slicedTransferRecovers);
        FUNCTIONS.register("intact_hull_stays_dry", () -> ShipFloodTests::intactHullStaysDry);
        FUNCTIONS.register("living_wood_heals", () -> ShipFloodTests::livingWoodHeals);
        FUNCTIONS.register("holed_hull_floods_and_sinks", () -> ShipFloodTests::holedHullFloodsAndSinks);
        FUNCTIONS.register("razorfins_hunt_swimmers", () -> SeaMonsterTests::razorfinsHuntSwimmers);
        FUNCTIONS.register("grasper_holds_a_ship", () -> SeaMonsterTests::grasperHoldsAShip);
        FUNCTIONS.register("pirates_board_and_are_beaten", () -> PirateTests::piratesBoardAndAreBeaten);
        FUNCTIONS.register("pirates_sink_and_are_salvaged", () -> PirateTests::piratesSinkAndAreSalvaged);
        FUNCTIONS.register("tidewyrm_can_be_slain", () -> SeaMonsterTests::tidewyrmCanBeSlain);
    }

    public NeroShipsGameTests(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
    }

    /** The mod loaded and its creative tab reached the registry. */
    static void creativeTabRegistered(GameTestHelper helper) {
        Identifier tab = Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, NeroShipsCommon.MOD_ID);
        helper.assertTrue(BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(tab), "creative tab " + tab + " is missing");
        helper.succeed();
    }
}
