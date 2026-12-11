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

    /** The Ship's Door: a wooden door. */
    public static class Door extends DoorBlock {
        public Door(BlockBehaviour.Properties properties) {
            super(BlockSetType.DEFAULT_WOOD, properties);
        }
    }

    /** The Deck Hatch: a wooden trapdoor. */
    public static class Hatch extends TrapDoorBlock {
        public Hatch(BlockBehaviour.Properties properties) {
            super(BlockSetType.DEFAULT_WOOD, properties);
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
