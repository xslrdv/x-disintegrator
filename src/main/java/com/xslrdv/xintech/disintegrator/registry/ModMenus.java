package com.xslrdv.xintech.disintegrator.registry;

import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.menu.DisintegratorModificationMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(Registries.MENU, Disintegrator.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<DisintegratorModificationMenu>> DISINTEGRATOR_MODIFICATION =
            MENUS.register("disintegrator_modification", () -> IMenuTypeExtension.create(DisintegratorModificationMenu::new));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }
}
