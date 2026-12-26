package za.co.neroland.neroships.client;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.command.CommandArguments;
import za.co.neroland.neroships.command.GalleryLayout;

/**
 * Client only, creative: a repeatable screenshot pass over the {@code /neroships gallery} harbour. It pins time and
 * weather, rebuilds the gallery where the player stands, removes the floating labels, then poses the camera for each
 * shot with every overlay hidden and writes one PNG per shot to {@code screenshots/neroships/}.
 *
 * <p>The root is {@code /nshipsgallery}, not {@code /neroships}: a client command root that shares its name with a
 * server command shadows the server's children. {@code capture [time]} runs the pass ({@code time} is {@code day},
 * {@code noon}, {@code night}, {@code midnight} or a tick count; default {@code noon}); {@code capture shot <name>}
 * grabs the current view once. Every pose is an offset from the origin the pass started at, read against
 * {@link GalleryLayout}. Each loader wires {@link #registerClientCommands} into its client-command hook and
 * {@link #tick()} into its client tick. Nothing here records a player, a name or a position.
 */
public final class GalleryCaptureHarness {

    /** Ticks a pinned pose renders before the frame is grabbed. */
    private static final int SETTLE_TICKS = 12;
    /** Ticks after the teleport for the chunks to load before the build. */
    private static final int BUILD_WARMUP_TICKS = 60;
    /** Ticks after the build for the afloat ship to reach the client and the furnace and lamp to light. */
    private static final int SCENE_TICKS = 80;

    private static final String SUBFOLDER = "neroships";

    /**
     * One capture: {@code setup} commands first, {@code build} after {@code warmup} ticks, {@code cleanup} after
     * {@link #SCENE_TICKS} more; {@code camera} and {@code target} give the pose, or are null to keep the view.
     */
    private record Shot(String name, List<String> setup, List<String> build, List<String> cleanup, int warmup,
            Vec3 camera, Vec3 target) {
    }

    private enum Phase { MOVE, WARMUP, SCENE, SETTLE, SHOOT }

    private static final Deque<Shot> QUEUE = new ArrayDeque<>();
    private static boolean running;
    private static boolean hudWasHidden;
    private static boolean bobViewWas;
    private static boolean flyingWas;
    private static CloudStatus cloudsWere;
    private static Phase phase = Phase.MOVE;
    private static int countdown;
    private static Shot current;

    private GalleryCaptureHarness() {
    }

    /**
     * Registers {@code /nshipsgallery capture ...}. Generic in the source type, so one call serves NeoForge and Forge
     * ({@code CommandSourceStack}) and Fabric ({@code FabricClientCommandSource}); the bodies never read the source.
     */
    public static <S> void registerClientCommands(CommandDispatcher<S> dispatcher) {
        dispatcher.register(LiteralArgumentBuilder.<S>literal("nshipsgallery")
                .then(LiteralArgumentBuilder.<S>literal("capture")
                        .executes(ctx -> startCapture("noon"))
                        .then(LiteralArgumentBuilder.<S>literal("shot")
                                .then(RequiredArgumentBuilder.<S, String>argument("name", CommandArguments.word())
                                        .executes(ctx -> shotHere(StringArgumentType.getString(ctx, "name")))))
                        .then(RequiredArgumentBuilder.<S, String>argument("time", CommandArguments.word())
                                .executes(ctx -> startCapture(StringArgumentType.getString(ctx, "time"))))));
    }

    private static int startCapture(String time) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return 0;
        }
        if (running) {
            say(mc, Component.translatable("neroships.gallery.capture.running"));
            return 0;
        }
        QUEUE.clear();
        QUEUE.addAll(passQueue(mc.player.blockPosition(), time));
        begin(mc);
        say(mc, Component.translatable("neroships.gallery.capture.started", time, QUEUE.size()));
        return Command.SINGLE_SUCCESS;
    }

    private static int shotHere(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || running) {
            return 0;
        }
        QUEUE.clear();
        QUEUE.add(new Shot(name, List.of(), List.of(), List.of(), 0, null, null));
        begin(mc);
        return Command.SINGLE_SUCCESS;
    }

    /** The shot list, with the environment pins and the one rebuild attached to the first shot. */
    private static List<Shot> passQueue(BlockPos origin, String time) {
        List<Shot> shots = new ArrayList<>(shots(origin));
        List<String> setup = List.of(
                "tp @s " + (origin.getX() + 0.5) + " " + origin.getY() + " " + (origin.getZ() + 0.5),
                "gamerule advance_time false",
                "gamerule advance_weather false",
                "time set " + time,
                "weather clear");
        // gallery builds where the player stands and clears an earlier gallery itself.
        List<String> build = List.of("neroships gallery");
        List<String> cleanup = List.of(
                "kill @e[type=armor_stand,tag=" + GalleryLayout.ENTITY_TAG + ",distance=..64]",
                "kill @e[type=item,distance=..64]");
        Shot first = shots.get(0);
        shots.set(0, new Shot(first.name(), setup, build, cleanup, BUILD_WARMUP_TICKS, first.camera(),
                first.target()));
        return shots;
    }

    private static void begin(Minecraft mc) {
        new File(mc.gameDirectory, "screenshots/" + SUBFOLDER).mkdirs();
        hudWasHidden = mc.gui.hud.isHidden();
        setHudHidden(mc, true);
        cloudsWere = mc.options.cloudStatus().get();
        mc.options.cloudStatus().set(CloudStatus.OFF);
        bobViewWas = mc.options.bobView().get();
        mc.options.bobView().set(false);
        flyingWas = mc.player != null && mc.player.getAbilities().flying;
        setFlying(mc, true);
        running = true;
        phase = Phase.MOVE;
        current = null;
    }

    /** Called every client tick from each loader's client-tick hook; does nothing unless a pass is running. */
    public static void tick() {
        if (!running) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            finish(mc);
            return;
        }
        switch (phase) {
            case MOVE -> {
                current = QUEUE.poll();
                if (current == null) {
                    finish(mc);
                    return;
                }
                current.setup().forEach(player.connection::sendCommand);
                countdown = current.warmup();
                phase = Phase.WARMUP;
            }
            case WARMUP -> {
                holdStill(mc, player);
                if (--countdown <= 0) {
                    current.build().forEach(player.connection::sendCommand);
                    countdown = current.build().isEmpty() ? 0 : SCENE_TICKS;
                    phase = Phase.SCENE;
                }
            }
            case SCENE -> {
                holdStill(mc, player);
                if (--countdown <= 0) {
                    current.cleanup().forEach(player.connection::sendCommand);
                    applyPose(player, current);
                    countdown = SETTLE_TICKS;
                    phase = Phase.SETTLE;
                }
            }
            case SETTLE -> {
                applyPose(player, current);
                if (--countdown <= 0) {
                    phase = Phase.SHOOT;
                }
            }
            case SHOOT -> {
                grab(mc, current.name());
                phase = Phase.MOVE;
            }
        }
    }

    private static void holdStill(Minecraft mc, LocalPlayer player) {
        if (!player.getAbilities().flying && player.getAbilities().mayfly) {
            setFlying(mc, true);
        }
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static void setFlying(Minecraft mc, boolean fly) {
        if (mc.player == null) {
            return;
        }
        mc.player.getAbilities().flying = fly && mc.player.getAbilities().mayfly;
        mc.player.onUpdateAbilities();
    }

    /** Snaps the player, and so the camera, to the shot's pose. */
    private static void applyPose(LocalPlayer player, Shot shot) {
        Vec3 cam = shot.camera();
        Vec3 tgt = shot.target();
        if (cam == null || tgt == null) {
            return;
        }
        double dx = tgt.x - cam.x;
        double dy = tgt.y - cam.y;
        double dz = tgt.z - cam.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        player.snapTo(cam.x, cam.y, cam.z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static void grab(Minecraft mc, String name) {
        //? if >=1.21.6 {
        Screenshot.grab(mc.gameDirectory, SUBFOLDER + "/" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                msg -> say(mc, msg));
        //?} else {
        /*// Before 1.21.6 a screenshot has no downscale factor.
        Screenshot.grab(mc.gameDirectory, SUBFOLDER + "/" + name + ".png", mc.gameRenderer.mainRenderTarget(),
                msg -> say(mc, msg));
        *///?}
    }

    private static void finish(Minecraft mc) {
        setHudHidden(mc, hudWasHidden);
        if (cloudsWere != null) {
            mc.options.cloudStatus().set(cloudsWere);
        }
        mc.options.bobView().set(bobViewWas);
        setFlying(mc, flyingWas);
        running = false;
        current = null;
        QUEUE.clear();
        say(mc, Component.translatable("neroships.gallery.capture.done"));
    }

    private static void setHudHidden(Minecraft mc, boolean hidden) {
        if (mc.gui.hud.isHidden() != hidden) {
            mc.gui.hud.toggle();
        }
    }

    private static void say(Minecraft mc, Component message) {
        if (mc.player != null) {
            mc.player.sendSystemMessage(message);
        }
    }

    // ---- the shots: offsets from the origin, framed against GalleryLayout --------------------------------------

    private static List<Shot> shots(BlockPos o) {
        GalleryLayout.Offset moored = GalleryLayout.helmOf(GalleryLayout.MOORED_BOAT);
        GalleryLayout.Offset afloat = GalleryLayout.helmOf(GalleryLayout.AFLOAT_BOAT);
        List<Shot> shots = new ArrayList<>();
        shots.add(shot(o, "harbour", 15, 10, 4, 0, -1, -12));
        shots.add(shot(o, "harbour_top", 0.5, 28, -11.5, 0, -1, -12));
        shots.add(shot(o, "workboat_moored", -6, 4.5, -1, -6, 0.5, -7));
        shots.add(shot(o, "ship_helm", moored.dx() + 2.5, 2.6, moored.dz() + 2.5, moored.dx(), 1.4, moored.dz()));
        shots.add(shot(o, "ship_afloat", 9, 5, -3, afloat.dx(), 0.5, afloat.dz() - 4));
        shots.add(shot(o, "ship_afloat_bow", afloat.dx(), 4, afloat.dz() - 13, afloat.dx(), 0.5, afloat.dz() - 4));
        shots.add(shot(o, "berth_marker", 10.2, 1.6, -7.2, GalleryLayout.BERTH.dx(), 0.9, GalleryLayout.BERTH.dz()));
        shots.add(shot(o, "cargo_hoist", 9.8, 2.4, -14.6, GalleryLayout.HOIST.dx(), 0.8, GalleryLayout.HOIST.dz()));
        shots.add(shot(o, "content_wall", -12, 10, 8, -27, 0.5, -18));
        shots.add(shot(o, "content_fittings", -29, 3, -12, -32, 0.5, -18));
        // The fleet basin, east of the harbour: the three ships from the south-east, then the steamer's bow.
        shots.add(shot(o, "fleet", 92, 30, 10, 50, 2, -25));
        shots.add(shot(o, "fleet_steamer", 88, 14, -24, 62, 8, -38));
        shots.add(shot(o, "airship", 84, 10, 8, 67, 8, -10));
        shots.add(shot(o, "lift_drive", 65, 11.6, -7, 68, 8.4, -10));
        shots.add(shot(o, "star_drive", 63.5, 11.6, -7.5, 65, 8.4, -10));
        return shots;
    }

    /** A camera-only shot whose pose is an offset from the origin's block centre. */
    private static Shot shot(BlockPos o, String name, double cx, double cy, double cz, double tx, double ty,
            double tz) {
        return new Shot(name, List.of(), List.of(), List.of(), 0,
                new Vec3(o.getX() + 0.5 + cx, o.getY() + cy, o.getZ() + 0.5 + cz),
                new Vec3(o.getX() + 0.5 + tx, o.getY() + ty, o.getZ() + 0.5 + tz));
    }
}
