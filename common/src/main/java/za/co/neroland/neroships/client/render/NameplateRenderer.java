package za.co.neroland.neroships.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?} else {
/*import za.co.neroland.neroships.client.render.compat.BlockEntityRenderState;
import za.co.neroland.neroships.client.render.compat.CameraRenderState;
import za.co.neroland.neroships.client.render.compat.LegacyBlockEntityRenderer;
import za.co.neroland.neroships.client.render.compat.ModelFeatureRenderer;
import za.co.neroland.neroships.client.render.compat.SubmitNodeCollector;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.NameplateBlockEntity;
import za.co.neroland.neroships.block.PlaqueBlock;
import za.co.neroland.neroships.client.ClientShips;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.fitting.NameplateText;

/**
 * Writes a nameplate's line in its texture's clear field: both faces of a Pier Nameboard (white), the plate of a Ship
 * Plaque (dark). A Ship Plaque aboard an afloat ship shows the ship's name as the server sent it
 * ({@link ClientShips.Ship#name()}), else its own line. The text is scaled to fit its box and never runs past it.
 * Culled: nothing for a blank plate, beyond {@link #RANGE} blocks, or behind the first-person view. Aboard a ship
 * {@code ShipRenderer} asks with the camera carried into plot space. Client only.
 */
//? if >=1.21.9 {
public class NameplateRenderer implements BlockEntityRenderer<NameplateBlockEntity, NameplateRenderer.State> {
//?} else {
/*public class NameplateRenderer implements LegacyBlockEntityRenderer<NameplateBlockEntity, NameplateRenderer.State> {
*///?}

    public static final int RANGE = 16;
    private static final int BOARD_COLOUR = 0xFFF4F4F0;
    private static final int PLAQUE_COLOUR = 0xFF2A1E10;
    /** Glyph height the font draws, in font units. */
    private static final float GLYPH_HEIGHT = 8.0F;
    /** One model unit, in blocks. */
    private static final float PX = 1.0F / 16.0F;
    /** How far the text stands off its face, in blocks (no z-fighting with the model). */
    private static final float LIFT = 0.006F;

    /** Per-frame state. */
    public static class State extends BlockEntityRenderState {
        String text = "";
        boolean plaque;
        /** Horizontal facing, in quarter turns from north (blockstate y / 90). */
        int turns;
        /** Plaque mounting: blockstate x rotation / 90 (0 floor, 1 wall, 2 ceiling). */
        int tilt;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return RANGE;
    }

    /** NeoForge frustum hook (inert elsewhere, so no {@code @Override}). */
    public AABB getRenderBoundingBox(NameplateBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(0.1D);
    }

    @Override
    public boolean shouldRender(NameplateBlockEntity be, Vec3 camera) {
        BlockPos pos = be.getBlockPos();
        double dx = pos.getX() + 0.5D - camera.x;
        double dy = pos.getY() + 0.5D - camera.y;
        double dz = pos.getZ() + 0.5D - camera.z;
        double sq = dx * dx + dy * dy + dz * dz;
        if (sq > (double) RANGE * RANGE) {
            return false;
        }
        if (shown(be).isEmpty()) {
            return false;
        }
        return sq < 9.0D || inView(be.getLevel(), dx, dy, dz, sq);
    }

    // A ship's block is asked with the camera in plot space, where the player's look does not apply.
    private static boolean inView(Level level, double dx, double dy, double dz, double sq) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson() || level == null) {
            return true;
        }
        Vec3 look = mc.player.getViewVector(1.0F);
        return (look.x * dx + look.y * dy + look.z * dz) / Math.sqrt(sq) > -0.5D;
    }

    /** The line this plate shows: a plaque aboard shows its ship's name, else the plate's own line. */
    private static String shown(NameplateBlockEntity be) {
        Level level = be.getLevel();
        if (level != null && be.getBlockState().getBlock() instanceof PlaqueBlock) {
            ShipBodies.Body body = ShipBodies.hullAt(level, be.getBlockPos());
            if (body != null) {
                ClientShips.Ship ship = ClientShips.ship(body.shipId());
                if (ship != null && !ship.name().isEmpty()) {
                    return NameplateText.clean(ship.name());
                }
            }
        }
        return be.text();
    }

    private static int turns(Direction facing) {
        return switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    @Override
    public void extractRenderState(NameplateBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        //? if >=1.21.9 {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breaking);
        //?}
        BlockState block = be.getBlockState();
        state.plaque = block.getBlock() instanceof PlaqueBlock;
        state.text = shown(be);
        Direction facing = block.hasProperty(HorizontalDirectionalBlock.FACING)
                ? block.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        AttachFace face = block.hasProperty(FaceAttachedHorizontalDirectionalBlock.FACE)
                ? block.getValue(FaceAttachedHorizontalDirectionalBlock.FACE) : AttachFace.FLOOR;
        state.tilt = switch (face) {
            case WALL -> 1;
            case CEILING -> 2;
            default -> 0;
        };
        // The plaque's ceiling models are turned half a turn more (x = 180 flips the facing): see its blockstate.
        state.turns = (turns(facing) + (state.plaque && state.tilt == 2 ? 2 : 0)) & 3;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.text.isEmpty()) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        FormattedCharSequence line = FormattedCharSequence.forward(state.text, Style.EMPTY);
        float width = font.width(line);
        pose.pushPose();
        // The blockstate's rotation about the block's centre: y first, then x (as the block model turns).
        pose.translate(0.5F, 0.5F, 0.5F);
        rotate(pose, Axis.YP, -90.0F * state.turns);
        rotate(pose, Axis.XP, -90.0F * state.tilt);
        pose.translate(-0.5F, -0.5F, -0.5F);
        if (state.plaque) {
            // Up face of the plate (y = 1), box x 4 to 12, z 6 to 10; the text's top toward +z.
            pose.pushPose();
            pose.translate(8 * PX, 1 * PX + LIFT, 8 * PX);
            rotate(pose, Axis.XP, 90.0F);
            rotate(pose, Axis.YP, 180.0F);
            text(pose, collector, font, line, width, 8 * PX, 4 * PX, PLAQUE_COLOUR, state.lightCoords);
            pose.popPose();
        } else {
            // Both faces of the board, box x 1 to 15, y 9 to 14.
            pose.pushPose();
            pose.translate(8 * PX, 11.5F * PX, 8.5F * PX + LIFT);
            text(pose, collector, font, line, width, 14 * PX, 5 * PX, BOARD_COLOUR, state.lightCoords);
            pose.popPose();
            pose.pushPose();
            pose.translate(8 * PX, 11.5F * PX, 7.5F * PX - LIFT);
            rotate(pose, Axis.YP, 180.0F);
            text(pose, collector, font, line, width, 14 * PX, 5 * PX, BOARD_COLOUR, state.lightCoords);
            pose.popPose();
        }
        pose.popPose();
    }

    // One centred line facing +z of the current pose, x to the right and y up, scaled into boxWidth by boxHeight.
    private static void text(PoseStack pose, SubmitNodeCollector collector, Font font, FormattedCharSequence line,
            float width, float boxWidth, float boxHeight, int colour, int light) {
        // A little margin inside the box, and never larger than a sign's lettering.
        float scale = NameplateText.fit(width, GLYPH_HEIGHT, boxWidth * 0.92F, boxHeight * 0.8F, 1.0F / 60.0F);
        pose.scale(scale, -scale, scale);
        collector.submitText(pose, -width / 2.0F, -GLYPH_HEIGHT / 2.0F, line, false, Font.DisplayMode.POLYGON_OFFSET,
                light, colour, 0, 0);
    }

    private static void rotate(PoseStack pose, Axis axis, float degrees) {
        if (degrees == 0.0F) {
            return;
        }
        //? if >=26.3 {
        pose.rotate(axis.rotationDegrees(degrees));
        //?} else {
        /*pose.mulPose(axis.rotationDegrees(degrees));
        *///?}
    }
}
