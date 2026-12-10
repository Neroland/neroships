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
            "plotOriginX", 20_000_000, -29_000_000, 29_000_000, true,
            "block X where the ship storage region starts. Ships' blocks are kept in plots on a grid from here, in "
                    + "the same dimension as the ship, far from any build. Changing it affects new launches only");

    private static final ConfigValue<Integer> PLOT_ORIGIN_Z = SCHEMA.intRange(
            "plotOriginZ", 20_000_000, -29_000_000, 29_000_000, true,
            "block Z where the ship storage region starts (see plotOriginX)");

    private static final ConfigValue<Integer> PLOT_BASE_Y = SCHEMA.intRange(
            "plotBaseY", 200, -2_000, 2_000, true,
            "lowest Y of a stored hull. Each plot uses 18 blocks from one below this; it must fit inside the "
                    + "dimension's build height or launching there is refused");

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
