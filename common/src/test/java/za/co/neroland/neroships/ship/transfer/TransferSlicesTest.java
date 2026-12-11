package za.co.neroland.neroships.ship.transfer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class TransferSlicesTest {

    /** Runs a transfer of {@code total} blocks at {@code budget} a tick, recording each tick's actions. */
    private static List<List<TransferSlices.Action>> run(int total, int budget) {
        List<List<TransferSlices.Action>> ticks = new ArrayList<>();
        JournalMachine.Phase phase = JournalMachine.Phase.PREPARED;
        int cursor = 0;
        int written = 0;
        int removed = 0;
        boolean finished = false;
        while (!finished) {
            List<TransferSlices.Action> tick = new ArrayList<>();
            int left = budget;
            while (true) {
                TransferSlices.Step step = TransferSlices.next(phase, cursor, total, left);
                tick.add(step.action());
                switch (step.action()) {
                    case WRITE -> {
                        assertEquals(written, step.from(), "slices must follow on");
                        written = step.to();
                        cursor = step.to();
                    }
                    case REMOVE -> {
                        assertEquals(removed, step.from(), "slices must follow on");
                        removed = step.to();
                        cursor = step.to();
                    }
                    case COPIED -> {
                        assertEquals(total, written, "the journal advances only once every block is written");
                        phase = JournalMachine.Phase.COPIED;
                        cursor = 0;
                    }
                    case CLEARED -> {
                        assertEquals(total, removed, "the journal advances only once every source is removed");
                        phase = JournalMachine.Phase.CLEARED;
                        cursor = 0;
                    }
                    case FINISH -> finished = true;
                }
                left -= step.cost();
                if (finished || left <= 0) {
                    break;
                }
            }
            ticks.add(tick);
            if (ticks.size() > 10_000) {
                throw new AssertionError("the transfer never ends");
            }
        }
        return ticks;
    }

    @Test
    void aShipWithinOneSliceMovesInOneTick() {
        List<List<TransferSlices.Action>> ticks = run(55, 2048);
        assertEquals(1, ticks.size());
        assertEquals(List.of(TransferSlices.Action.WRITE, TransferSlices.Action.COPIED, TransferSlices.Action.REMOVE,
                TransferSlices.Action.CLEARED, TransferSlices.Action.FINISH), ticks.get(0));
    }

    @Test
    void aLargeShipTakesWholeSlicesOfBothPhases() {
        for (int[] c : new int[][] {{16_384, 2048}, {790, 128}, {7849, 2048}, {1000, 64}, {1, 1}}) {
            List<List<TransferSlices.Action>> ticks = run(c[0], c[1]);
            assertEquals(TransferSlices.ticks(c[0], c[1]), ticks.size(), c[0] + " blocks at " + c[1]);
        }
        assertEquals(17, TransferSlices.ticks(16_384, 2048), "the last slice fills the tick: the check is next");
        assertEquals(8, TransferSlices.ticks(7849, 2048));
    }

    @Test
    void theJournalNeverAdvancesInTheMiddleOfAPhase() {
        List<List<TransferSlices.Action>> ticks = run(300, 64);
        // 300 writes take five slices (64 x 4 + 44); the fifth tick ends the copy and starts removing.
        for (int t = 0; t < 4; t++) {
            assertEquals(List.of(TransferSlices.Action.WRITE), ticks.get(t));
        }
        assertEquals(List.of(TransferSlices.Action.WRITE, TransferSlices.Action.COPIED, TransferSlices.Action.REMOVE),
                ticks.get(4));
    }
}
