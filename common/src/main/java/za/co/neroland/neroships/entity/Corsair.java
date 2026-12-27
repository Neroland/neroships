package za.co.neroland.neroships.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** One of a pirate ship's crew. */
public class Corsair extends Monster {

    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(Corsair.class, EntityDataSerializers.INT);

    public Corsair(EntityType<? extends Corsair> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ROLE, 0);
    }

    /** What a corsair is aboard: it sets their look and strength. */
    public enum Role {
        DECKHAND,
        BOSUN,
        CAPTAIN
    }

    public Role role() {
        return Role.values()[Math.floorMod(this.entityData.get(DATA_ROLE), Role.values().length)];
    }
}
