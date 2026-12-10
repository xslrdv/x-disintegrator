package com.xslrdv.xintech.disintegrator.registry;

import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

public class ModCapabilities {

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(
            Capabilities.Energy.ITEM,
            (stack, access) -> new ItemAccessEnergyHandler(
                access,
                ModDataComponents.STORED_ENERGY.get(),
                DisintegratorItem.getCapacity(stack),
                DisintegratorItem.MAX_RECEIVE,
                0 // only charge
            ),
            ModItems.DISINTEGRATOR.get()
        );
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ModCapabilities::registerCapabilities);
    }
}
