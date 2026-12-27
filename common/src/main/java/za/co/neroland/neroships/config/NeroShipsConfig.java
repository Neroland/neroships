package za.co.neroland.neroships.config;

import za.co.neroland.nerolandcore.config.ConfigManager;
import za.co.neroland.nerolandcore.config.ConfigSchema;
import za.co.neroland.nerolandcore.config.ConfigValue;

import za.co.neroland.neroships.NeroShipsCommon;

/**
 * NeroShips config schema, built on Neroland Core's config framework (file {@code config/neroships.properties},
 * hot-reloadable via {@code /neroland config reload}). Registered once from {@link NeroShipsCommon#init()},
 * before anything else; every other subsystem reads it, including telemetry's opt-out flag.
 *
 * <p><b>POPIA/GDPR:</b> {@code telemetryEnabled} is deliberately <b>not</b> server-authoritative: anonymous
 * crash reporting is a per-client opt-out that a server must never force on or off.
 */
public final class NeroShipsConfig {

    public static final ConfigSchema SCHEMA =
            ConfigSchema.create(NeroShipsCommon.MOD_ID, "NeroShips configuration.");

    private static final ConfigValue<Boolean> TELEMETRY = SCHEMA.bool(
            "telemetryEnabled", true, false,
            "send anonymous, NeroShips-only crash reports (Sentry, EU servers) - ON by default. Sends the "
                    + "stack trace, mod/MC/loader/OS/Java versions and your other installed mods' ids "
                    + "and versions; never your IP, username, UUID, position, world data or chat; file paths "
                    + "are scrubbed of your account name. Set false to opt out of all of it (takes effect "
                    + "on restart). See PRIVACY.md");

    private static final ConfigValue<Integer> PLOT_ORIGIN_X = SCHEMA.intRange(
            "plotOriginX", 3_000_000, -4_000_000, 4_000_000, true,
            "block X where the ship storage region starts. Ships' blocks are kept in plots on a grid from here, in "
                    + "the same dimension as the ship, far from any build. Kept within 4,000,000 blocks of the centre: much further out the game's own "
                    + "collision maths loses precision and a falling block there can stop the server. Changing it affects "
                    + "new launches only");

    private static final ConfigValue<Integer> PLOT_ORIGIN_Z = SCHEMA.intRange(
            "plotOriginZ", 3_000_000, -4_000_000, 4_000_000, true,
            "block Z where the ship storage region starts (see plotOriginX)");

    private static final ConfigValue<Integer> PLOT_BASE_Y = SCHEMA.intRange(
            "plotBaseY", 200, -2_000, 2_000, true,
            "lowest Y of a stored hull. A plot uses the hull's height plus one block above and below; it must fit "
                    + "inside the dimension's build height or launching there is refused");

    private static final ConfigValue<Double> SHIP_TOP_SPEED = SCHEMA.doubleRange(
            "shipTopSpeed", 0.15, 0.0, 1.0, true,
            "a ship's top speed ahead, in blocks per tick (astern is half of it). Ships speed up and slow down gently");

    private static final ConfigValue<Double> SHIP_TURN_RATE = SCHEMA.doubleRange(
            "shipTurnRate", 1.5, 0.0, 10.0, true,
            "how fast a ship turns at most, in degrees per tick");

    private static final ConfigValue<Integer> MIN_WATER_DEPTH = SCHEMA.intRange(
            "minWaterDepth", 1, 0, 16, true,
            "the least water, in blocks, a ship needs below the waterline under every block of its lowest layer to "
                    + "move (it needs its draft plus keelClearance when that is more); 0 lets a ship move over dry "
                    + "land");

    private static final ConfigValue<Double> KEEL_CLEARANCE = SCHEMA.doubleRange(
            "keelClearance", 1.0, 0.0, 8.0, true,
            "water, in blocks, a ship needs under its keel beyond its draft to move");

    private static final ConfigValue<Integer> MAX_SHIP_SPAN = SCHEMA.intRange(
            "maxShipSpan", 64, 1, 128, true,
            "the longest and widest hull a helm launches, in blocks (each horizontal axis; hard cap 128)");

    private static final ConfigValue<Integer> MAX_SHIP_HEIGHT = SCHEMA.intRange(
            "maxShipHeight", 48, 1, 96, true,
            "the tallest hull a helm launches, in blocks (hard cap 96)");

    private static final ConfigValue<Integer> MAX_SHIP_BLOCKS = SCHEMA.intRange(
            "maxShipBlocks", 16_384, 1, 65_536, true,
            "the most blocks a hull may have to launch (hard cap 65536)");

    private static final ConfigValue<Integer> TRANSFER_BLOCKS_PER_TICK = SCHEMA.intRange(
            "transferBlocksPerTick", 2_048, 64, 65_536, true,
            "blocks moved per server tick while a ship launches or moors; a larger ship takes several ticks");

    private static final ConfigValue<Double> MASS_MULTIPLIER = SCHEMA.doubleRange(
            "massMultiplier", 1.0, 0.1, 10.0, true,
            "multiplies every ship's mass: higher makes ships float deeper and handle more heavily");

    private static final ConfigValue<Double> SHIP_BOBBING = SCHEMA.doubleRange(
            "shipBobbing", 1.0, 0.0, 1.0, true,
            "how much ships afloat rise and fall on the water, 0 (still) to 1. The deck moves for everyone, so this "
                    + "is a server setting");

    private static final ConfigValue<Boolean> SHIP_FLOODING = SCHEMA.bool(
            "shipFlooding", true, true,
            "whether a breached hull takes on water and can sink. Off, water never comes in through a hole (an intact "
                    + "hull is always dry inside either way)");

    private static final ConfigValue<Double> FLOOD_RATE = SCHEMA.doubleRange(
            "floodRate", 0.05, 0.0, 1.0, true,
            "water, in cubic blocks per tick, that comes in through each opening of a breached hull below the "
                    + "waterline (at most 16 openings count)");

    private static final ConfigValue<Integer> MAX_FERRY_FARE = SCHEMA.intRange(
            "maxFerryFare", 1_000, 0, 1_000_000, true,
            "the highest fare, in credits, a ship's owner may ask of ferry passengers; 0 makes every ferry free. Fares "
                    + "need a mod that provides credits, such as NeroEconomy; without one ferries are free");

    private static final ConfigValue<Integer> CARGO_HOIST_RATE = SCHEMA.intRange(
            "cargoHoistRate", 64, 1, 1_024, true,
            "how many items a Cargo Hoist moves a second between a docked ship and the pier");

    private static final ConfigValue<Boolean> COLONY_FREIGHT = SCHEMA.bool(
            "colonyFreight", true, true,
            "whether ships carry goods between colonies: a ship open to visitors with a saved berth in both colonies "
                    + "takes waiting goods aboard when she docks. Off, no new goods are taken; goods aboard still "
                    + "arrive");

    private static final ConfigValue<Integer> COLONY_FREIGHT_PER_SHIP = SCHEMA.intRange(
            "colonyFreightPerShip", 4, 1, 64, true,
            "how many colony shipments, of up to 27 stacks each, one ship carries at a time");

    private static final ConfigValue<Integer> LIFT_PER_DRIVE = SCHEMA.intRange(
            "liftPerDrive", 100, 1, 100_000, true,
            "how many tonnes one Lift Drive holds in the air; a ship heavier than all her drives lift cannot fly");

    private static final ConfigValue<Double> LIFT_ENERGY = SCHEMA.doubleRange(
            "liftEnergyRate", 0.5, 0.0, 100.0, true,
            "energy a tick an airship burns for every tonne she weighs while she hovers; climbing burns three times "
                    + "as much, descending half; 0 makes flight free");

    private static final ConfigValue<Integer> AIRSHIP_CEILING = SCHEMA.intRange(
            "airshipCeiling", 300, -64, 4_000, true,
            "the greatest height an airship's keel climbs to");

    private static final ConfigValue<Integer> STAR_ENERGY = SCHEMA.intRange(
            "starEnergyPerTonne", 1_000, 0, 100_000, true,
            "energy a journey to another world takes out of the Star Drives for every tonne the ship weighs, at least "
                    + "50000 in all; 0 makes journeys free");

    private static final ConfigValue<Boolean> STAR_VISITED = SCHEMA.bool(
            "starVisitedWorldsOnly", true, true,
            "whether a Star Drive reaches only the Nerospace worlds the one at the helm has been to before; false "
                    + "lists every world");

    private static final ConfigValue<Boolean> DANGEROUS_SEAS = SCHEMA.bool(
            "dangerousSeas", true, true,
            "sea monsters and pirate ships far from harbour; false makes every sea a peaceful one (as Peaceful does)");

    private static final ConfigValue<Boolean> SEA_MONSTERS = SCHEMA.bool(
            "seaMonsters", true, true, "whether dangerous seas have Razorfins, Graspers and the Tidewyrm");

    private static final ConfigValue<Boolean> PIRATE_SHIPS = SCHEMA.bool(
            "pirateShips", true, true, "whether dangerous seas have pirate ships");

    private static final ConfigValue<Double> DANGER_RATE = SCHEMA.doubleRange(
            "dangerRate", 1.0, 0.0, 10.0, true,
            "how soon danger finds a ship far from harbour; 2 is twice as soon, 0 never");

    private static final ConfigValue<Integer> HARBOUR_SAFE_RADIUS = SCHEMA.intRange(
            "harbourSafeRadius", 192, 0, 2048, true,
            "how far round a Berth Marker and the world spawn the sea is safe, in blocks");

    private static final ConfigValue<Boolean> PRIZE_CAPTURE = SCHEMA.bool(
            "prizeCapture", true, true, "whether a beaten pirate ship can be claimed at her helm");

    private static final ConfigValue<Boolean> SHIP_COMBAT = SCHEMA.bool(
            "shipCombat", false, true,
            "whether cannons may damage other players' ships and, where players may hurt each other, players");

    private NeroShipsConfig() {
    }

    /** Block X of the ship storage region. */
    public static int plotOriginX() {
        return PLOT_ORIGIN_X.get();
    }

    /** Block Z of the ship storage region. */
    public static int plotOriginZ() {
        return PLOT_ORIGIN_Z.get();
    }

    /** Lowest Y of a stored hull. */
    public static int plotBaseY() {
        return PLOT_BASE_Y.get();
    }

    /** A ship's top speed ahead, in blocks per tick. */
    public static double shipTopSpeed() {
        return SHIP_TOP_SPEED.get();
    }

    /** A ship's top turn rate, in degrees per tick. */
    public static double shipTurnRate() {
        return SHIP_TURN_RATE.get();
    }

    /** The least water a ship needs below the waterline to move, in blocks. */
    public static int minWaterDepth() {
        return MIN_WATER_DEPTH.get();
    }

    /** Water a ship needs under its keel beyond its draft, in blocks. */
    public static double keelClearance() {
        return KEEL_CLEARANCE.get();
    }

    /** The longest and widest hull a helm launches, in blocks. */
    public static int maxShipSpan() {
        return MAX_SHIP_SPAN.get();
    }

    /** The tallest hull a helm launches, in blocks. */
    public static int maxShipHeight() {
        return MAX_SHIP_HEIGHT.get();
    }

    /** The most blocks a hull may have to launch. */
    public static int maxShipBlocks() {
        return MAX_SHIP_BLOCKS.get();
    }

    /** Blocks moved per server tick while a ship launches or moors. */
    public static int transferBlocksPerTick() {
        return TRANSFER_BLOCKS_PER_TICK.get();
    }

    /** The multiplier on every ship's mass. */
    public static double massMultiplier() {
        return MASS_MULTIPLIER.get();
    }

    /** Whether breached hulls take on water. */
    public static boolean shipFlooding() {
        return SHIP_FLOODING.get();
    }

    /** Water per opening per tick through a breach, cubic blocks. */
    public static double floodRate() {
        return FLOOD_RATE.get();
    }

    /** The highest ferry fare, in credits; 0 makes every ferry free. */
    public static int maxFerryFare() {
        return MAX_FERRY_FARE.get();
    }

    /** Items a Cargo Hoist moves a second. */
    public static int cargoHoistRate() {
        return CARGO_HOIST_RATE.get();
    }

    /** Whether ships carry colony freight. */
    public static boolean colonyFreight() {
        return COLONY_FREIGHT.get();
    }

    /** Colony shipments one ship carries at a time. */
    public static int colonyFreightPerShip() {
        return COLONY_FREIGHT_PER_SHIP.get();
    }

    /** Tonnes one Lift Drive holds in the air. */
    public static int liftPerDrive() {
        return LIFT_PER_DRIVE.get();
    }

    /** Energy a tick for every tonne of a hovering airship. */
    public static double liftEnergyRate() {
        return LIFT_ENERGY.get();
    }

    /** The greatest height of an airship's keel. */
    public static int airshipCeiling() {
        return AIRSHIP_CEILING.get();
    }

    /** Energy a journey between worlds takes per tonne; 0 is free. */
    public static int starEnergyPerTonne() {
        return STAR_ENERGY.get();
    }

    /** Whether a Star Drive reaches only worlds its pilot has been to. */
    public static boolean starVisitedOnly() {
        return STAR_VISITED.get();
    }

    /** Whether the seas hold any danger at all. */
    public static boolean dangerousSeas() {
        return DANGEROUS_SEAS.get();
    }

    public static boolean seaMonsters() {
        return SEA_MONSTERS.get();
    }

    public static boolean pirateShips() {
        return PIRATE_SHIPS.get();
    }

    /** The multiplier on how fast danger builds up on the open sea. */
    public static double dangerRate() {
        return DANGER_RATE.get();
    }

    /** How far round a harbour the sea is safe, in blocks. */
    public static int harbourSafeRadius() {
        return HARBOUR_SAFE_RADIUS.get();
    }

    /** Whether a beaten pirate ship can be claimed. */
    public static boolean prizeCapture() {
        return PRIZE_CAPTURE.get();
    }

    /** Whether players' cannons may harm other players' ships. */
    public static boolean shipCombat() {
        return SHIP_COMBAT.get();
    }

    /** How much ships afloat bob, 0 to 1. */
    public static double shipBobbing() {
        return SHIP_BOBBING.get();
    }

    /**
     * Whether anonymous NeroShips-only crash reporting is on (default true, opt-out). Read once at bootstrap by
     * {@code NeroShipsTelemetry.init()}; changes take effect on restart.
     */
    public static boolean isTelemetryEnabled() {
        return TELEMETRY.get();
    }

    /** Registers the schema with Core's ConfigManager. Called once from common init. */
    public static void init() {
        ConfigManager.register(SCHEMA);
    }
}
