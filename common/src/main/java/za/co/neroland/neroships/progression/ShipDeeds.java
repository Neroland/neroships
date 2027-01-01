package za.co.neroland.neroships.progression;

import java.util.List;
import java.util.UUID;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.deed.Deed;
import za.co.neroland.nerolandcore.deed.Deeds;

import za.co.neroland.neroships.NeroShipsCommon;

/**
 * What NeroShips tells Neroland Core's deeds each time a player does it, so that another mod (NeroTrophies' Trophy
 * Seasons) can count it. Nothing is stored here and no player is logged. The ids are a public contract: never rename one.
 */
public final class ShipDeeds {

    /** Docked a ship at the berth her course was set for. */
    public static final Identifier PORT_CALL = id("port_call");
    /** Had a part in beating a pirate ship. */
    public static final Identifier PIRATES_BEATEN = id("pirates_beaten");
    /** Had a part in killing a sea monster. */
    public static final Identifier SEA_MONSTER_SLAIN = id("sea_monster_slain");
    /** Opened a Salvage Winch that had brought something up. */
    public static final Identifier SALVAGE_RECOVERED = id("salvage_recovered");
    /** Came to another world aboard a ship. */
    public static final Identifier STAR_JOURNEY = id("star_journey");

    public static final List<Identifier> ALL =
            List.of(PORT_CALL, PIRATES_BEATEN, SEA_MONSTER_SLAIN, SALVAGE_RECOVERED, STAR_JOURNEY);

    private ShipDeeds() {
    }

    /** {@code player}, who may be offline, did {@code deed} once. */
    public static void report(MinecraftServer server, UUID player, Identifier deed) {
        Deeds.report(server, player, deed, 1, Deed.UNTIMED);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, path);
    }
}
