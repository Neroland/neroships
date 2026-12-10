package za.co.neroland.neroships.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.ShipHelmBlock;

/** NeroShips' blocks, registered cross-loader through Neroland Core's {@link RegistrationProvider}. */
public final class ModBlocks {

    public static final RegistrationProvider<Block> BLOCKS =
            RegistrationProvider.get(Registries.BLOCK, NeroShipsCommon.MOD_ID);

    public static final String SHIP_HELM_ID = "ship_helm";

    public static final RegistryEntry<Block> SHIP_HELM = BLOCKS.register(SHIP_HELM_ID,
            key -> new ShipHelmBlock(PropertiesCompat.block(key).strength(2.0F).sound(BlockSoundSets.WOOD)));

    private ModBlocks() {
    }

    /** Classload-forcing no-op (common init step 3). */
    public static void init() {
    }
}
