package za.co.neroland.neroships.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

import za.co.neroland.neroships.network.ClientSink;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.ship.motion.Steering;

/**
 * The client side of NeroShips: receives the ship payloads, steps the ships' interpolation each client tick and, while
 * this player pilots a ship, sends the held movement keys (forward, back, left, right, and jump to brake) when they
 * change. Each loader's client entry point calls {@link #init()} once and {@link #tick()} every client tick; nothing
 * here loads on a dedicated server.
 */
public final class ShipClient implements ClientSink {

    private static int lastSent = -1;

    private ShipClient() {
    }

    /** Installs the client sink. Called once from each loader's client entry point. */
    public static void init() {
        ClientSink.Holder.install(new ShipClient());
    }

    /** Each client tick (end of tick). */
    public static void tick() {
        ClientShips.tick();
        Minecraft mc = Minecraft.getInstance();
        if (ClientShips.pilotShip() == 0 || mc.player == null) {
            lastSent = -1;
            return;
        }
        int flags = inputFlags(mc.options);
        if (flags != lastSent) {
            Services.NETWORK.sendToServer(new ShipPayloads.PilotInput(flags));
            lastSent = flags;
        }
    }

    private static int inputFlags(Options options) {
        int flags = 0;
        if (options.keyUp.isDown()) {
            flags |= Steering.FORWARD;
        }
        if (options.keyDown.isDown()) {
            flags |= Steering.BACK;
        }
        if (options.keyLeft.isDown()) {
            flags |= Steering.LEFT;
        }
        if (options.keyRight.isDown()) {
            flags |= Steering.RIGHT;
        }
        if (options.keyJump.isDown()) {
            flags |= Steering.STOP;
        }
        return flags;
    }

    @Override
    public void track(ShipPayloads.ShipTrack p) {
        ClientShips.track(p);
    }

    @Override
    public void move(ShipPayloads.ShipMove p) {
        ClientShips.move(p);
    }

    @Override
    public void forget(ShipPayloads.ShipForget p) {
        ClientShips.forget(p);
    }

    @Override
    public void pilot(ShipPayloads.PilotState p) {
        ClientShips.pilot(p);
        lastSent = -1;
    }
}
