package za.co.neroland.neroships.ship.transfer;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.nbt.CompoundTag;

import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;

/**
 * One open transfer's write-ahead journal entry: the full snapshot of every block it moves. Saved inside the ship
 * store before the first block moves and deleted after the last check (see {@link JournalMachine}). Holds block
 * states and block-entity data, and the ship's record (whose crew is erased with the store, see
 * {@code ShipStore#erase}).
 *
 * @param kind  launch, mooring or journey
 * @param phase how far the transfer got
 * @param ship  the ship's record as it was when the entry was opened (for a launch, the record being created)
 * @param target for a journey, the ship's record at its destination; empty otherwise
 * @param blocks every block that moves, in the order it is copied
 */
public record ShipJournal(JournalMachine.Kind kind, JournalMachine.Phase phase, ShipRecord ship,
        Optional<ShipRecord> target, List<Block> blocks) {

    /**
     * One moving block.
     *
     * @param from       where it is before the transfer
     * @param to         where it goes
     * @param fromState  its block state at {@code from} ({@code NbtUtils.writeBlockState})
     * @param toState    its block state at {@code to} (turned, for a mooring)
     * @param priorState what {@code to} held before the transfer (air or a liquid), restored on roll-back
     * @param blockEntity its block entity's full data, when it has one
     */
    public record Block(Cell from, Cell to, CompoundTag fromState, CompoundTag toState, CompoundTag priorState,
            Optional<CompoundTag> blockEntity) {

        public static final Codec<Block> CODEC = RecordCodecBuilder.create(i -> i.group(
                Cell.CODEC.fieldOf("from").forGetter(Block::from),
                Cell.CODEC.fieldOf("to").forGetter(Block::to),
                CompoundTag.CODEC.fieldOf("from_state").forGetter(Block::fromState),
                CompoundTag.CODEC.fieldOf("to_state").forGetter(Block::toState),
                CompoundTag.CODEC.fieldOf("prior_state").forGetter(Block::priorState),
                CompoundTag.CODEC.optionalFieldOf("block_entity").forGetter(Block::blockEntity))
                .apply(i, Block::new));
    }

    public static final Codec<ShipJournal> CODEC = RecordCodecBuilder.create(i -> i.group(
            JournalMachine.Kind.CODEC.fieldOf("kind").forGetter(ShipJournal::kind),
            JournalMachine.Phase.CODEC.fieldOf("phase").forGetter(ShipJournal::phase),
            ShipRecord.CODEC.fieldOf("ship").forGetter(ShipJournal::ship),
            ShipRecord.CODEC.optionalFieldOf("target").forGetter(ShipJournal::target),
            Block.CODEC.listOf().fieldOf("blocks").forGetter(ShipJournal::blocks)).apply(i, ShipJournal::new));

    public ShipJournal {
        blocks = List.copyOf(blocks);
    }

    /** A launch or a mooring. */
    public ShipJournal(JournalMachine.Kind kind, JournalMachine.Phase phase, ShipRecord ship, List<Block> blocks) {
        this(kind, phase, ship, Optional.empty(), blocks);
    }

    /** This entry with every ship record in it changed (erasure scrubs the crew they hold). */
    public ShipJournal mapShips(UnaryOperator<ShipRecord> change) {
        return new ShipJournal(kind, phase, change.apply(ship), target.map(change), blocks);
    }

    /** The ship's record at the end {@code how} brings about. */
    public ShipRecord shipAfter(JournalMachine.Recovery how) {
        return how == JournalMachine.Recovery.COMPLETE ? target.orElse(ship) : ship;
    }

    /** This entry advanced to {@code next}; refuses an illegal step. */
    public ShipJournal advance(JournalMachine.Phase next) {
        if (!JournalMachine.canAdvance(phase, next)) {
            throw new IllegalStateException("illegal journal step " + phase + " -> " + next);
        }
        return new ShipJournal(kind, next, ship, target, blocks);
    }
}
