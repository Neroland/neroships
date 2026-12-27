package za.co.neroland.neroships.ship.combat;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import za.co.neroland.neroships.ship.damage.HullDamage;

/**
 * What dangerous seas add to a ship: whether she sails in peace, the damage to her hull, and for a pirate ship the
 * state of the fight. World data, kept beside the ship's record and gone with it.
 */
public record SeaLife(boolean peaceful, HullDamage damage, Optional<PirateState> pirate) {

    public static final SeaLife NONE = new SeaLife(false, HullDamage.NONE, Optional.empty());

    public static final MapCodec<SeaLife> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.optionalFieldOf("peaceful", false).forGetter(SeaLife::peaceful),
            HullDamage.CODEC.optionalFieldOf("damage", HullDamage.NONE).forGetter(SeaLife::damage),
            PirateState.CODEC.optionalFieldOf("pirate").forGetter(SeaLife::pirate))
            .apply(i, SeaLife::new));

    /** Nothing worth saving. */
    public boolean plain() {
        return !peaceful && !damage.any() && pirate.isEmpty();
    }

    public boolean hostile() {
        return pirate.isPresent() && pirate.get().hostile();
    }

    public SeaLife withPeaceful(boolean next) {
        return new SeaLife(next, damage, pirate);
    }

    public SeaLife withDamage(HullDamage next) {
        return new SeaLife(peaceful, next, pirate);
    }

    public SeaLife withPirate(PirateState next) {
        return new SeaLife(peaceful, damage, Optional.ofNullable(next));
    }
}
