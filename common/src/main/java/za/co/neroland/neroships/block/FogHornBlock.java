package za.co.neroland.neroships.block;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.registry.ContentTable;

/**
 * The Fog Horn sounds a long low note when used or on a rising redstone edge, then rests {@link #COOLDOWN_TICKS}.
 * It is the bell's block with its own sound and rest; aboard a ship the note is heard at the ship.
 */
public class FogHornBlock extends ShipsBellBlock {

    public static final int COOLDOWN_TICKS = 60;

    public FogHornBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    protected int cooldownTicks() {
        return COOLDOWN_TICKS;
    }

    @Override
    protected void sound(ServerLevel level, Vec3 at) {
        // The note block's didgeridoo, played low and loud. Its constant is a plain SoundEvent from 26.4 and a holder
        // before it.
        //? if >=26.4 {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_DIDGERIDOO, SoundSource.BLOCKS, 4.0F, 0.5F);
        //?} else {
        /*level.playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.BLOCKS, 4.0F,
                0.5F);
        *///?}
    }
}
