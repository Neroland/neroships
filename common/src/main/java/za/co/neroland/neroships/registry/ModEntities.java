package za.co.neroland.neroships.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import za.co.neroland.nerolandcore.entity.EntityRegistrationSupport;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.entity.CannonShotEntity;
import za.co.neroland.neroships.entity.Corsair;
import za.co.neroland.neroships.entity.Razorfin;
import za.co.neroland.neroships.entity.Grasper;
import za.co.neroland.neroships.entity.GrasperArm;
import za.co.neroland.neroships.entity.Tidewyrm;
import za.co.neroland.neroships.entity.SeatEntity;

/** NeroShips' entity types: the invisible seat a player rides on a chair or bench, a cannon shot in the air, and what
 * lives in dangerous seas. */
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

    public static final RegistryEntry<EntityType<CannonShotEntity>> CANNON_SHOT = ENTITIES.register("cannon_shot",
            key -> EntityType.Builder.<CannonShotEntity>of(CannonShotEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .noSummon()
                    .clientTrackingRange(10)
                    .updateInterval(4)
                    .build(key));

    public static final RegistryEntry<EntityType<Corsair>> CORSAIR = ENTITIES.register("corsair",
            key -> EntityType.Builder.<Corsair>of(Corsair::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build(key));

    public static final RegistryEntry<EntityType<Razorfin>> RAZORFIN = ENTITIES.register("razorfin",
            key -> EntityType.Builder.<Razorfin>of(Razorfin::new, MobCategory.MONSTER)
                    .sized(1.3F, 0.8F)
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .build(key));

    public static final RegistryEntry<EntityType<Grasper>> GRASPER = ENTITIES.register("grasper",
            key -> EntityType.Builder.<Grasper>of(Grasper::new, MobCategory.MONSTER)
                    .sized(6.0F, 4.0F)
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .build(key));

    public static final RegistryEntry<EntityType<GrasperArm>> GRASPER_ARM = ENTITIES.register("grasper_arm",
            key -> EntityType.Builder.<GrasperArm>of(GrasperArm::new, MobCategory.MONSTER)
                    .sized(1.4F, 9.0F)
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .build(key));

    public static final RegistryEntry<EntityType<Tidewyrm>> TIDEWYRM = ENTITIES.register("tidewyrm",
            key -> EntityType.Builder.<Tidewyrm>of(Tidewyrm::new, MobCategory.MONSTER)
                    .sized(4.0F, 3.5F)
                    .clientTrackingRange(14)
                    .updateInterval(1)
                    .build(key));

    private ModEntities() {
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }

    /** The attributes of what lives; after {@link #init()}, because Fabric applies them at once. */
    public static void registerAttributes() {
        EntityRegistrationSupport entities = EntityRegistrationSupport.get(NeroShipsCommon.MOD_ID);
        entities.registerAttributes(CORSAIR, () -> Corsair.createAttributes());
        entities.registerAttributes(RAZORFIN, () -> Razorfin.createAttributes());
        entities.registerAttributes(GRASPER, () -> Grasper.createAttributes());
        entities.registerAttributes(GRASPER_ARM, () -> GrasperArm.createAttributes());
        entities.registerAttributes(TIDEWYRM, () -> Tidewyrm.createAttributes());
    }
}
