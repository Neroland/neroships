package za.co.neroland.neroships.ship.combat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What the ship store remembers about a pirate ship: which plan she was built from, the fight's stage and how many of
 * her crew are left. Nothing about a player is in it.
 *
 * @param kind  the plan's id ({@code PirateKind})
 * @param stage where the fight stands
 * @param crew  corsairs still fighting for her
 */
public record PirateState(String kind, Stage stage, int crew) {

    public enum Stage {
        /** Under way with a crew aboard. */
        SAILING,
        /** No crew left: whoever takes her owns her. */
        BEATEN,
        /** Gone down: a wreck for the Salvage Winch. */
        WRECK;

        public static final Codec<Stage> CODEC = Codec.STRING.xmap(Stage::byName,
                s -> s.name().toLowerCase(java.util.Locale.ROOT));

        private static Stage byName(String name) {
            for (Stage s : values()) {
                if (s.name().equalsIgnoreCase(name)) {
                    return s;
                }
            }
            return BEATEN;
        }
    }

    public static final Codec<PirateState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("kind").forGetter(PirateState::kind),
            Stage.CODEC.optionalFieldOf("stage", Stage.SAILING).forGetter(PirateState::stage),
            Codec.INT.optionalFieldOf("crew", 0).forGetter(PirateState::crew))
            .apply(i, PirateState::new));

    public boolean hostile() {
        return stage == Stage.SAILING;
    }

    public PirateState withStage(Stage next) {
        return new PirateState(kind, next, next == Stage.SAILING ? crew : 0);
    }

    public PirateState withCrew(int left) {
        return new PirateState(kind, stage, left);
    }
}
