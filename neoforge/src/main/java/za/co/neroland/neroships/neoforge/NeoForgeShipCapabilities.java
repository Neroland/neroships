package za.co.neroland.neroships.neoforge;

//? if >=1.20.3 {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;
import za.co.neroland.neroships.registry.ModBlockEntities;

/**
 * The Lift Drive's energy buffer on Core's shared energy capability, so any Nero machine, and through Core any Forge
 * Energy source, can charge it.
 */
public final class NeoForgeShipCapabilities {

    private NeoForgeShipCapabilities() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NeoForgeShipCapabilities::onRegisterCapabilities);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                NeoForgeEnergyLookup.ENERGY,
                ModBlockEntities.LIFT.get(),
                (drive, side) -> drive.getEnergy());
        event.registerBlockEntity(
                NeoForgeEnergyLookup.ENERGY,
                ModBlockEntities.STAR.get(),
                (drive, side) -> drive.getEnergy());
    }
}
//?} else {
/*import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.capabilities.Capability;
import net.neoforged.neoforge.common.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.common.util.LazyOptional;
import net.neoforged.neoforge.event.AttachCapabilitiesEvent;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.DriveBlockEntity;
import za.co.neroland.neroships.registry.ModBlockEntities;

// NeoForge 20.2: the Forge-style attach system (before the 20.3 capability rework). The Lift Drive answers
// Core's energy capability.
public final class NeoForgeShipCapabilities {

    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "energy");

    private NeoForgeShipCapabilities() {
    }

    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addGenericListener(BlockEntity.class, NeoForgeShipCapabilities::attach);
    }

    private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        if (event.getObject() instanceof DriveBlockEntity drive) {
            LazyOptional<?> energy = LazyOptional.of(drive::getEnergy);
            event.addCapability(ID, new ICapabilityProvider() {
                @Override
                public <C> LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
                    return cap == NeoForgeEnergyLookup.ENERGY ? energy.cast() : LazyOptional.empty();
                }
            });
            event.addListener(energy::invalidate);
        }
    }
}
*///?}
