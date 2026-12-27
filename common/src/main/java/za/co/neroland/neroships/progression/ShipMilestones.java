package za.co.neroland.neroships.progression;

import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.progression.ProgressionGates;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.telemetry.NeroShipsTelemetry;

/**
 * NeroShips' player-scope <b>record gates</b> ({@code data/neroships/neroland_gates/*.json}): milestones a quest pack
 * or a trophy reads with {@code gate_open}. They have no {@code requires}, they are opened only here, and nothing in
 * NeroShips (or anywhere) reads them to decide what a player may do: ships never gate gameplay.
 *
 * <p>The player id goes only into Core's gate store; it is never logged, broadcast or sent to telemetry (a failure
 * reports the exception class and a fixed operation label).
 */
public final class ShipMilestones {

    public static final Identifier FIRST_LAUNCH = gate("first_launch");
    public static final Identifier WEIGHED_ANCHOR = gate("weighed_anchor");
    public static final Identifier FIRST_VOYAGE = gate("first_voyage");
    public static final Identifier FIRST_MOORING = gate("first_mooring");
    public static final Identifier FIRST_DOCKING = gate("first_docking");
    public static final Identifier FIRST_FLIGHT = gate("first_flight");
    /** Came out over another world aboard a ship with a Star Drive. */
    public static final Identifier FIRST_JOURNEY = gate("first_journey");
    public static final Identifier ROUTE_COMPLETED = gate("route_completed");
    public static final Identifier NAMED_SHIP = gate("named_ship");
    public static final Identifier FIRST_CREW = gate("first_crew");
    public static final Identifier BIG_SHIP = gate("big_ship");
    public static final Identifier HEAVY_HAULER = gate("heavy_hauler");
    public static final Identifier FIRST_PIRATE_BEATEN = gate("first_pirate_beaten");
    public static final Identifier FIRST_PRIZE = gate("first_prize");
    public static final Identifier FIRST_SALVAGE = gate("first_salvage");
    public static final Identifier GRASPER_SLAIN = gate("grasper_slain");
    public static final Identifier TIDEWYRM_SLAIN = gate("tidewyrm_slain");

    /** Every record gate, in the order the wiki lists them. */
    public static final List<Identifier> ALL = List.of(FIRST_LAUNCH, WEIGHED_ANCHOR, FIRST_VOYAGE, FIRST_MOORING,
            FIRST_DOCKING, FIRST_FLIGHT, FIRST_JOURNEY, ROUTE_COMPLETED, NAMED_SHIP, FIRST_CREW, BIG_SHIP, HEAVY_HAULER,
            FIRST_PIRATE_BEATEN, FIRST_PRIZE, FIRST_SALVAGE, GRASPER_SLAIN, TIDEWYRM_SLAIN);

    /** Blocks sailed as pilot in one server session for {@link #FIRST_VOYAGE}. */
    public static final double VOYAGE_BLOCKS = 256.0;
    /** Hull blocks for {@link #BIG_SHIP}. */
    public static final int BIG_SHIP_BLOCKS = 2048;
    /** Tonnes (with the server's multiplier) for {@link #HEAVY_HAULER}, sailing and not overloaded. */
    public static final double HEAVY_TONNES = 300.0;

    private ShipMilestones() {
    }

    private static Identifier gate(String path) {
        return Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, path);
    }

    /**
     * Opens {@code gate} for {@code player} if it is not open yet (works offline). A failure is reported anonymously
     * and never reaches gameplay.
     */
    public static void record(@Nullable MinecraftServer server, @Nullable UUID player, Identifier gate) {
        if (server == null || player == null) {
            return;
        }
        try {
            if (!ProgressionGates.isOpen(server, player, gate)) {
                ProgressionGates.open(server, player, gate);
            }
        } catch (RuntimeException e) {
            NeroShipsTelemetry.captureHandledException(e, "progression", "record_gate");
        }
    }
}
