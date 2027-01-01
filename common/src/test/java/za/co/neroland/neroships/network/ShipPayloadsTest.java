package za.co.neroland.neroships.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.voyage.CargoOrder;
import za.co.neroland.neroships.ship.star.StarChart;
import za.co.neroland.neroships.ship.voyage.Voyage;

class ShipPayloadsTest {

    private static <T> T roundTrip(StreamCodec<FriendlyByteBuf, T> codec, T value) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        codec.encode(buf, value);
        T back = codec.decode(buf);
        assertEquals(0, buf.readableBytes(), "every byte read");
        return back;
    }

    @Test
    void trackRoundTrips() {
        ShipPayloads.ShipTrack t = new ShipPayloads.ShipTrack(7, new Cell(30000016, 8, -48), new Cell(11, 5, 5),
                new Cell(5, 1, 2), new ShipPose(-123.25, 63.5, 4567.75, 271.5));
        assertEquals(t, roundTrip(ShipPayloads.ShipTrack.STREAM_CODEC, t));
    }

    @Test
    void smallPayloadsRoundTrip() {
        ShipPayloads.ShipMove m = new ShipPayloads.ShipMove(3, new ShipPose(1, 2, 3, 359.999));
        assertEquals(m, roundTrip(ShipPayloads.ShipMove.STREAM_CODEC, m));
        assertEquals(new ShipPayloads.ShipForget(9),
                roundTrip(ShipPayloads.ShipForget.STREAM_CODEC, new ShipPayloads.ShipForget(9)));
        assertEquals(new ShipPayloads.PilotState(0),
                roundTrip(ShipPayloads.PilotState.STREAM_CODEC, new ShipPayloads.PilotState(0)));
        assertEquals(new ShipPayloads.ShipReady(12),
                roundTrip(ShipPayloads.ShipReady.STREAM_CODEC, new ShipPayloads.ShipReady(12)));
        assertEquals(new ShipPayloads.PilotInput(127),
                roundTrip(ShipPayloads.PilotInput.STREAM_CODEC, new ShipPayloads.PilotInput(127)));
    }

    @Test
    void typesAreOnTheModNamespace() {
        assertEquals("neroships", ShipPayloads.ShipTrack.TYPE.id().getNamespace());
        assertEquals("ship_track", ShipPayloads.ShipTrack.TYPE.id().getPath());
    }

    @Test
    void pilotPayloadsRoundTrip() {
        ShipPayloads.PilotHud h = new ShipPayloads.PilotHud(4, 5, ShipPayloads.PilotHud.ANCHORING, 3.5f, 271.25f,
                ShipPayloads.PilotCourse.NONE, ShipPayloads.PilotFlight.NONE, ShipPayloads.PilotGuns.NONE);
        assertEquals(h, roundTrip(ShipPayloads.PilotHud.STREAM_CODEC, h));
        ShipPayloads.PilotHud bound = new ShipPayloads.PilotHud(4, 5, ShipPayloads.PilotHud.UNDER_WAY, 3.5f, 271.25f,
                new ShipPayloads.PilotCourse(true, "Northport", 812.5f, 45f, "neroships.star.end", 40),
                new ShipPayloads.PilotFlight(true, Flight.Phase.AIRBORNE, -12, -1, 87, 200),
                new ShipPayloads.PilotGuns(8, 3, 4));
        assertEquals(bound, roundTrip(ShipPayloads.PilotHud.STREAM_CODEC, bound));
        ShipPayloads.RouteStop port = new ShipPayloads.RouteStop("Northport", 812.5f, 45f, "", false,
                CargoOrder.UNLOAD);
        ShipPayloads.HelmRoute r = new ShipPayloads.HelmRoute(3, true, "Home", Voyage.HOME, Optional.of(port),
                List.of(port, new ShipPayloads.RouteStop("", 0f, 0f, "neroships.star.end", true, CargoOrder.NONE)), 2);
        assertEquals(r, roundTrip(ShipPayloads.HelmRoute.STREAM_CODEC, r));
        ShipPayloads.HelmFerry ferry = new ShipPayloads.HelmFerry(3, true, true, 25, 1000, true, true, "Northport", 4, 3,
                true, "Harbour Lines");
        assertEquals(ferry, roundTrip(ShipPayloads.HelmFerry.STREAM_CODEC, ferry));
        ShipPayloads.HelmStars stars = new ShipPayloads.HelmStars(3, 4, 7, 63, 20, "Home Station", true, true,
                List.of(new StarChart.Body("neroships.star.overworld", false, StarChart.Kind.PLANET, -1, 0, 5,
                                StarChart.Status.HERE, "", false, 2, false),
                        new StarChart.Body("Home Station", true, StarChart.Kind.STATION, 0, 1, 1,
                                StarChart.Status.REACHABLE, "station:1", true, 1, true)));
        assertEquals(stars, roundTrip(ShipPayloads.HelmStars.STREAM_CODEC, stars));
        ShipPayloads.HelmEdit home = new ShipPayloads.HelmEdit(3, ShipPayloads.HelmEdit.SET_COURSE, Voyage.HOME, "");
        assertEquals(home, roundTrip(ShipPayloads.HelmEdit.STREAM_CODEC, home));
        ShipPayloads.HelmEdit e = new ShipPayloads.HelmEdit(3, ShipPayloads.HelmEdit.ADD_CREW, 0, "Anna");
        assertEquals(e, roundTrip(ShipPayloads.HelmEdit.STREAM_CODEC, e));
    }

    @Test
    void shipNameRoundTrips() {
        ShipPayloads.ShipName n = new ShipPayloads.ShipName(5, "Sea Wren");
        assertEquals(n, roundTrip(ShipPayloads.ShipName.STREAM_CODEC, n));
        ShipPayloads.ShipName blank = new ShipPayloads.ShipName(6, null);
        assertEquals("", blank.name());
        assertEquals(blank, roundTrip(ShipPayloads.ShipName.STREAM_CODEC, blank));
        assertEquals("ship_name", ShipPayloads.ShipName.TYPE.id().getPath());
    }

    @Test
    void launchPreviewRoundTrips() {
        ShipPayloads.LaunchView v = new ShipPayloads.LaunchView(new Cell(-3, 64, 9), new Cell(-5, 63, 7),
                new Cell(4, 2, 3), new int[] {0, 12, 3, 1}, 2, Double.NaN, 0.5, Double.NaN, 6.5, 13, true,
                java.util.List.of(), java.util.List.of(),
                java.util.List.of(new ShipPayloads.MarkedCell(new Cell(-1, 63, 8), 1)), false);
        ShipPayloads.LaunchView back = roundTrip(ShipPayloads.LaunchView.STREAM_CODEC, v.showing());
        assertTrue(back.sameAs(v));
        assertTrue(back.show());
        assertTrue(back.ready());
        ShipPayloads.PreviewAction a = new ShipPayloads.PreviewAction(ShipPayloads.PreviewAction.TRIM, 3, -5);
        assertEquals(a, roundTrip(ShipPayloads.PreviewAction.STREAM_CODEC, a));
        assertEquals(new ShipPayloads.LaunchViewEnd(),
                roundTrip(ShipPayloads.LaunchViewEnd.STREAM_CODEC, new ShipPayloads.LaunchViewEnd()));
    }
}
