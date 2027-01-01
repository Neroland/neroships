package za.co.neroland.neroships.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

import za.co.neroland.neroships.deck.PilotHold;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.network.ClientSink;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.ship.motion.Steering;

/**
 * The client side of NeroShips: receives the ship payloads, steps the ships' interpolation each client tick and, while
 * this player pilots a ship, sends the held movement keys (forward and back step the telegraph, left and right turn,
 * jump brakes) when they change, and the sneak key to leave the wheel. Each loader's client entry point calls
 * {@link #init()} once and {@link #tick()} every client tick; nothing here loads on a dedicated server.
 */
public final class ShipClient implements ClientSink {

    private static int lastSent = -1;

    private ShipClient() {
    }

    /** Installs the client sink. Called once from each loader's client entry point. */
    public static void init() {
        ClientSink.Holder.install(new ShipClient());
        ShipBodies.onClientChange((level, body) -> ClientShips.blockChanged(body));
        // While this player steers, the movement keys steer the ship and do not walk the player.
        PilotHold.install(player -> ClientShips.pilotShip() != 0 && player == Minecraft.getInstance().player);
    }

    /** Each client tick (end of tick). */
    public static void tick() {
        ClientShips.tick();
        ShipFunnels.tick();
        ClientPreview.tick();
        ClientBerths.tick();
        Minecraft mc = Minecraft.getInstance();
        if (ClientShips.pilotShip() == 0 || mc.player == null) {
            lastSent = -1;
            return;
        }
        int flags = inputFlags(mc.options);
        if (mc.gui.screen() == null && mc.options.keyShift.isDown()) {
            flags |= Steering.RELEASE;
        }
        if (mc.gui.screen() == null && ShipKeys.BROADSIDE.isDown()) {
            flags |= Steering.FIRE;
        }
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
        if (options.keySprint.isDown()) {
            flags |= Steering.DESCEND;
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
        if (p.shipId() == 0) {
            PilotPanel.clear();
            ClientBerths.clearGuide();
        }
        // Keys held when the wheel is taken (the sneak key of a sneaking use) must be released first.
        lastSent = inputFlags(Minecraft.getInstance().options) | (Minecraft.getInstance().options.keyShift.isDown()
                ? Steering.RELEASE : 0);
    }

    @Override
    public void pilotHud(ShipPayloads.PilotHud p) {
        PilotPanel.update(p);
    }

    @Override
    public void berthGuide(ShipPayloads.BerthGuide p) {
        ClientBerths.receive(p);
    }

    @Override
    public void buoy(ShipPayloads.ShipBuoy p) {
        ClientShips.buoy(p);
    }

    @Override
    public void hullMarks(ShipPayloads.HullMarks p) {
        ClientShips.hullMarks(p);
    }

    @Override
    public void seatAboard(ShipPayloads.SeatAboard p) {
        ClientSeats.add(p);
    }

    @Override
    public void name(ShipPayloads.ShipName p) {
        ClientShips.name(p);
    }

    @Override
    public void notice(ShipPayloads.ShipNotice p) {
        ClientNotices.show(p);
    }

    @Override
    public void helmView(ShipPayloads.HelmView p) {
        ClientHelm.receive(p);
    }

    @Override
    public void helmRoute(ShipPayloads.HelmRoute p) {
        ClientHelm.receive(p);
    }

    @Override
    public void helmFerry(ShipPayloads.HelmFerry p) {
        ClientHelm.receive(p);
    }

    @Override
    public void helmStars(ShipPayloads.HelmStars p) {
        ClientHelm.receive(p);
    }

    @Override
    public void launchView(ShipPayloads.LaunchView p) {
        ClientPreview.receive(p);
    }

    @Override
    public void launchViewEnd() {
        ClientPreview.end();
    }
}
