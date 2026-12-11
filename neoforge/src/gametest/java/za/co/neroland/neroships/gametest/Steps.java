package za.co.neroland.neroships.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * A test that runs over several ticks as a list of steps, driven once a tick: each step returns {@code true} when it
 * is done (the next one runs in the same tick) or {@code false} to be asked again next tick. A failing assertion fails
 * the test. The cleanup runs once, whether the test passes or fails.
 *
 * <p>Tests that run transfers over several ticks share one server-wide transfer slot, so a step that starts a launch
 * or a mooring first checks the slot is free ({@link #idle}) and starts it in the same step.
 */
final class Steps {

    private final GameTestHelper helper;
    private final List<BooleanSupplier> steps = new ArrayList<>();
    private Runnable cleanup = () -> {
    };

    private Steps(GameTestHelper helper) {
        this.helper = helper;
    }

    static Steps of(GameTestHelper helper) {
        return new Steps(helper);
    }

    Steps then(BooleanSupplier step) {
        steps.add(step);
        return this;
    }

    Steps cleanup(Runnable cleanup) {
        this.cleanup = cleanup;
        return this;
    }

    /** Starts driving the steps; the test succeeds after the last one. */
    void start() {
        int[] at = {0};
        boolean[] over = {false};
        helper.onEachTick(() -> {
            if (over[0]) {
                return;
            }
            try {
                while (at[0] < steps.size() && steps.get(at[0]).getAsBoolean()) {
                    at[0]++;
                }
            } catch (RuntimeException | Error e) {
                over[0] = true;
                cleanup.run();
                throw e;
            }
            if (at[0] == steps.size()) {
                over[0] = true;
                cleanup.run();
                helper.succeed();
            }
        });
    }

    /** Whether no transfer is open or waiting on this server. */
    static boolean idle(MinecraftServer server) {
        return !ShipTransfer.busy(server);
    }
}
