package za.co.neroland.neroships.forge;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
//? if <1.21.6 {
/*import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
*///?}

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.ForgeEnergyLookup;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.LiftDriveBlockEntity;

/**
 * The Lift Drive's energy buffer on Core's shared energy capability, so any Nero machine, and through Core any Forge
 * Energy source, can charge it.
 */
public final class ForgeShipCapabilities {

    private static final Identifier LIFT_ENERGY =
            Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "lift_energy");

    private ForgeShipCapabilities() {
    }

    public static void register() {
        //? if >=1.21.6 {
        AttachCapabilitiesEvent.BlockEntities.BUS.addListener(ForgeShipCapabilities::onAttachBlockEntity);
        //?} else {
        /*MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, ForgeShipCapabilities::onAttachBlockEntity);
        *///?}
    }

    //? if >=1.21.6 {
    private static void onAttachBlockEntity(AttachCapabilitiesEvent.BlockEntities event) {
    //?} else {
    /*private static void onAttachBlockEntity(AttachCapabilitiesEvent<BlockEntity> event) {
    *///?}
        if (!(event.getObject() instanceof LiftDriveBlockEntity drive)) {
            return;
        }
        LiftEnergyProvider provider = new LiftEnergyProvider(drive);
        event.addCapability(LIFT_ENERGY, provider);
        event.addListener(provider::invalidate);
    }

    private static final class LiftEnergyProvider implements ICapabilityProvider {

        private final LazyOptional<NeroEnergyStorage> energy;

        LiftEnergyProvider(LiftDriveBlockEntity drive) {
            this.energy = LazyOptional.of(drive::getEnergy);
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            return cap == ForgeEnergyLookup.ENERGY ? energy.cast() : LazyOptional.empty();
        }

        void invalidate() {
            energy.invalidate();
        }
    }
}
