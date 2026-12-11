package za.co.neroland.neroships.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.entity.SeatEntity;

/** NeroShips' entity types: the invisible seat a player rides on a chair or bench. */
public final class ModEntities {

    public static final String SEAT_ID = "seat";

    public static final RegistrationProvider<EntityType<?>> ENTITIES =
            RegistrationProvider.get(Registries.ENTITY_TYPE, NeroShipsCommon.MOD_ID);

    public static final RegistryEntry<EntityType<SeatEntity>> SEAT = ENTITIES.register(SEAT_ID,
            key -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.001F, 0.001F)
                    .noSummon()
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .build(key));

    private ModEntities() {
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
