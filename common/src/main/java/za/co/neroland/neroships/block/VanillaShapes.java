package za.co.neroland.neroships.block;

import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/**
 * The vanilla block families whose constructors are not public, opened for NeroShips' stairs, door, hatch, railings,
 * rope ladder and portholes. They behave exactly like their vanilla parents.
 */
public final class VanillaShapes {

    private VanillaShapes() {
    }

    /** Deck planking and hull plating stairs. */
    public static class Stairs extends StairBlock {
        public Stairs(BlockState base, BlockBehaviour.Properties properties) {
            super(base, properties);
        }
    }

    /**
     * The set type of the steel door and hatch: opened by hand, with metal sounds. Copper's from 1.20.3 (the first
     * line with copper doors); before it the wooden one, so they still open by hand.
     */
    //? if >=1.20.3 {
    public static final BlockSetType STEEL = BlockSetType.COPPER;
    //?} else {
    /*public static final BlockSetType STEEL = BlockSetType.DEFAULT_WOOD;
    *///?}

    /** The Ship's Door and the Steel Ship's Door. */
    public static class Door extends DoorBlock {
        public Door(BlockBehaviour.Properties properties) {
            super(BlockSetType.DEFAULT_WOOD, properties);
        }

        /** A door of set type {@code type} (the steel one: {@link #STEEL}). */
        public Door(BlockSetType type, BlockBehaviour.Properties properties) {
            //? if >=1.20.3 {
            super(type, properties);
            //?} else {
            /*super(properties, type);
            *///?}
        }
    }

    /** The Deck Hatch and the Steel Deck Hatch. */
    public static class Hatch extends TrapDoorBlock {
        public Hatch(BlockBehaviour.Properties properties) {
            super(BlockSetType.DEFAULT_WOOD, properties);
        }

        /** A trapdoor of set type {@code type} (the steel one: {@link #STEEL}). */
        public Hatch(BlockSetType type, BlockBehaviour.Properties properties) {
            //? if >=1.20.3 {
            super(type, properties);
            //?} else {
            /*super(properties, type);
            *///?}
        }
    }

    /** The railings and the rope fence: pane-like, joining their neighbours like iron bars. */
    public static class Railing extends IronBarsBlock {
        public Railing(BlockBehaviour.Properties properties) {
            super(properties);
        }
    }

    /** The Rope Ladder: climbable, hung on the block behind it. */
    public static class Ladder extends LadderBlock {
        public Ladder(BlockBehaviour.Properties properties) {
            super(properties);
        }
    }

    /** A porthole: glass in a brass, steel or wooden ring. */
    public static class Porthole extends TransparentBlock {
        public Porthole(BlockBehaviour.Properties properties) {
            super(properties);
        }
    }
}
