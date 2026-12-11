package za.co.neroland.neroships.registry;

import java.util.Set;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.CargoBlockEntity;

/** NeroShips' block entity types: one, the 27-slot cargo shared by the Cargo Crate and the Cargo Barrel Rack. */
public final class ModBlockEntities {

    public static final RegistrationProvider<BlockEntityType<?>> BLOCK_ENTITIES =
            RegistrationProvider.get(Registries.BLOCK_ENTITY_TYPE, NeroShipsCommon.MOD_ID);

    public static final RegistryEntry<BlockEntityType<CargoBlockEntity>> CARGO = BLOCK_ENTITIES.register("cargo",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(CargoBlockEntity::new,
                    Set.of(ModBlocks.block("cargo_crate"), ModBlocks.block("cargo_barrel_rack"))));
            //?} else {
            /*// Before 1.21.2 a block entity type is built through its builder.
            key -> BlockEntityType.Builder.of(CargoBlockEntity::new,
                    ModBlocks.block("cargo_crate"), ModBlocks.block("cargo_barrel_rack")).build(null));
            *///?}

    private ModBlockEntities() {
    }

    /** Forces registration (common init step 3, after the blocks). */
    public static void init() {
    }
}
