package com.xslrdv.xintech.disintegrator.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public class ModCreativeTabs {
    private static final ResourceKey<CreativeModeTab> XINTECH_TAB = ResourceKey.create(
        Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath("xintech", "xintech_creative_tab"));

    private static void onBuildContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(XINTECH_TAB)) {
            event.accept(ModItems.DISINTEGRATOR.get());

            event.accept(ModItems.HOE_MODULE.get());
            event.accept(ModItems.SHEARS_MODULE.get());
            event.accept(ModItems.UTILITY_MODULE.get());
            event.accept(ModItems.SILK_TOUCH_MODULE.get());
            event.accept(ModItems.EFFICIENCY_MODULE.get());
            event.accept(ModItems.ENERGY_MODULE.get());
            event.accept(ModItems.ENERGY_SAVING_MODULE.get());
            event.accept(ModItems.FORTUNE_MODULE.get());
            event.accept(ModItems.LOOTING_MODULE.get());
            event.accept(ModItems.DAMAGE_MODULE.get());
            event.accept(ModItems.ATTACK_SPEED_MODULE.get());
            event.accept(ModItems.SWEEP_MODULE.get());
        }
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ModCreativeTabs::onBuildContents);
    }
}
