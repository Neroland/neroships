package za.co.neroland.neroships.client;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import za.co.neroland.neroships.NeroShipsCommon;

/** NeroShips' own keys; each loader registers {@link #all()}. Steering uses the movement keys. */
public final class ShipKeys {

    //? if >=1.21.9 {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, NeroShipsCommon.MOD_ID));
    //?} else {
    /*public static final String CATEGORY = "key.category.neroships.neroships";
    *///?}

    /** Fires the guns on the side the pilot looks to. */
    public static final KeyMapping BROADSIDE = new KeyMapping("key.neroships.broadside", InputConstants.KEY_R, CATEGORY);

    private static final List<KeyMapping> ALL = List.of(BROADSIDE);

    private ShipKeys() {
    }

    public static List<KeyMapping> all() {
        return ALL;
    }
}
