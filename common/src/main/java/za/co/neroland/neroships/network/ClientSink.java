package za.co.neroland.neroships.network;

/**
 * Where clientbound payloads land. Common code only sees this interface; the client installs its implementation from
 * its client entry point, so no client class loads on a dedicated server. Until then every payload is ignored.
 */
public interface ClientSink {

    ClientSink NONE = new ClientSink() { };

    default void track(ShipPayloads.ShipTrack p) { }

    default void move(ShipPayloads.ShipMove p) { }

    default void forget(ShipPayloads.ShipForget p) { }

    default void pilot(ShipPayloads.PilotState p) { }

    default void berthGuide(ShipPayloads.BerthGuide p) { }

    default void pilotHud(ShipPayloads.PilotHud p) { }

    default void buoy(ShipPayloads.ShipBuoy p) { }

    default void name(ShipPayloads.ShipName p) { }

    default void seatAboard(ShipPayloads.SeatAboard p) { }

    default void hullMarks(ShipPayloads.HullMarks p) { }

    default void notice(ShipPayloads.ShipNotice p) { }

    default void helmView(ShipPayloads.HelmView p) { }

    default void helmRoute(ShipPayloads.HelmRoute p) { }

    default void helmFerry(ShipPayloads.HelmFerry p) { }

    default void helmStars(ShipPayloads.HelmStars p) { }

    default void launchView(ShipPayloads.LaunchView p) { }

    default void launchViewEnd() { }

    /** The installed sink. */
    final class Holder {
        private static volatile ClientSink sink = NONE;

        private Holder() {
        }

        public static ClientSink get() {
            return sink;
        }

        public static void install(ClientSink next) {
            sink = next == null ? NONE : next;
        }
    }
}
