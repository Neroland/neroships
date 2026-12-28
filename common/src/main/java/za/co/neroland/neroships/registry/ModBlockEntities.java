package za.co.neroland.neroships.registry;

import java.util.Set;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.CargoBlockEntity;
import za.co.neroland.neroships.block.CargoHoistBlockEntity;
import za.co.neroland.neroships.block.LiftDriveBlockEntity;
import za.co.neroland.neroships.block.SalvageWinchBlockEntity;
import za.co.neroland.neroships.block.StarDriveBlockEntity;
import za.co.neroland.neroships.block.NameplateBlockEntity;

/**
 * NeroShips' block entity types: the 27-slot cargo shared by the Cargo Crate, the Cargo Barrel Rack and the Sea Chest,
 * and the one-line nameplate shared by the Pier Nameboard and the Ship Plaque.
 */
public final class ModBlockEntities {

    public static final RegistrationProvider<BlockEntityType<?>> BLOCK_ENTITIES =
            RegistrationProvider.get(Registries.BLOCK_ENTITY_TYPE, NeroShipsCommon.MOD_ID);

    public static final RegistryEntry<BlockEntityType<CargoBlockEntity>> CARGO = BLOCK_ENTITIES.register("cargo",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(CargoBlockEntity::new,
                    Set.of(ModBlocks.block("cargo_crate"), ModBlocks.block("cargo_barrel_rack"),
                            ModBlocks.block("sea_chest"))));
            //?} else {
            /*// Before 1.21.2 a block entity type is built through its builder.
            key -> BlockEntityType.Builder.of(CargoBlockEntity::new,
                    ModBlocks.block("cargo_crate"), ModBlocks.block("cargo_barrel_rack"), ModBlocks.block("sea_chest"))
                    .build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<NameplateBlockEntity>> NAMEPLATE =
            BLOCK_ENTITIES.register("nameplate",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(NameplateBlockEntity::new,
                    Set.of(ModBlocks.block("pier_nameboard"), ModBlocks.block("ship_plaque"))));
            //?} else {
            /*key -> BlockEntityType.Builder.of(NameplateBlockEntity::new,
                    ModBlocks.block("pier_nameboard"), ModBlocks.block("ship_plaque")).build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<BerthMarkerBlockEntity>> BERTH =
            BLOCK_ENTITIES.register("berth",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(BerthMarkerBlockEntity::new, Set.of(ModBlocks.block("berth_marker"))));
            //?} else {
            /*key -> BlockEntityType.Builder.of(BerthMarkerBlockEntity::new, ModBlocks.block("berth_marker"))
                    .build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<CargoHoistBlockEntity>> HOIST =
            BLOCK_ENTITIES.register("hoist",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(CargoHoistBlockEntity::new, Set.of(ModBlocks.block("cargo_hoist"))));
            //?} else {
            /*key -> BlockEntityType.Builder.of(CargoHoistBlockEntity::new, ModBlocks.block("cargo_hoist"))
                    .build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<LiftDriveBlockEntity>> LIFT =
            BLOCK_ENTITIES.register("lift",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(LiftDriveBlockEntity::new, Set.of(ModBlocks.block("lift_drive"))));
            //?} else {
            /*key -> BlockEntityType.Builder.of(LiftDriveBlockEntity::new, ModBlocks.block("lift_drive"))
                    .build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<StarDriveBlockEntity>> STAR =
            BLOCK_ENTITIES.register("star",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(StarDriveBlockEntity::new, Set.of(ModBlocks.block("star_drive"))));
            //?} else {
            /*key -> BlockEntityType.Builder.of(StarDriveBlockEntity::new, ModBlocks.block("star_drive"))
                    .build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<SalvageWinchBlockEntity>> WINCH =
            BLOCK_ENTITIES.register("salvage_winch",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(SalvageWinchBlockEntity::new, Set.of(ModBlocks.block("salvage_winch"))));
            //?} else {
            /*key -> BlockEntityType.Builder.of(SalvageWinchBlockEntity::new, ModBlocks.block("salvage_winch"))
                    .build(null));
            *///?}

    private ModBlockEntities() {
    }

    /** Forces registration (common init step 3, after the blocks). */
    public static void init() {
    }
}
