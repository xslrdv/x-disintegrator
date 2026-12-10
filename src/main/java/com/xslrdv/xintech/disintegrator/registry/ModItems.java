package com.xslrdv.xintech.disintegrator.registry;

import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;
import com.xslrdv.xintech.disintegrator.item.DisintegratorModuleItem;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Disintegrator.MODID);

    public static final DeferredItem<Item> DISINTEGRATOR = ITEMS.registerItem("disintegrator", DisintegratorItem::new);

    public static final DeferredItem<DisintegratorModuleItem> HOE_MODULE =
        ITEMS.registerItem("hoe_module", props -> new DisintegratorModuleItem(props, 1));

    public static final DeferredItem<DisintegratorModuleItem> SHEARS_MODULE =
        ITEMS.registerItem("shears_module", props -> new DisintegratorModuleItem(props, 1));

    public static final DeferredItem<DisintegratorModuleItem> UTILITY_MODULE =
        ITEMS.registerItem("utility_module", props -> new DisintegratorModuleItem(props, 1));

    public static final DeferredItem<DisintegratorModuleItem> SILK_TOUCH_MODULE =
        ITEMS.registerItem("silk_touch_module", props -> new DisintegratorModuleItem(props, 1));

    public static final DeferredItem<DisintegratorModuleItem> EFFICIENCY_MODULE =
        ITEMS.registerItem("efficiency_module",
            props -> new DisintegratorModuleItem(
                props.stacksTo(DisintegratorItem.MAX_EFFICIENCY_MODULES),
                DisintegratorItem.MAX_EFFICIENCY_MODULES
            ));

    public static final DeferredItem<DisintegratorModuleItem> ENERGY_MODULE =
        ITEMS.registerItem("energy_module",
            props -> new DisintegratorModuleItem(props, DisintegratorItem.MAX_ENERGY_MODULES));

    public static final DeferredItem<DisintegratorModuleItem> ENERGY_SAVING_MODULE =
        ITEMS.registerItem("energy_saving_module",
            props -> new DisintegratorModuleItem(props, DisintegratorItem.MAX_ENERGY_SAVING_MODULES));

    public static final DeferredItem<DisintegratorModuleItem> FORTUNE_MODULE =
        ITEMS.registerItem("fortune_module",
            props -> new DisintegratorModuleItem(props, DisintegratorItem.MAX_FORTUNE_MODULES));

    public static final DeferredItem<DisintegratorModuleItem> LOOTING_MODULE =
        ITEMS.registerItem("looting_module",
            props -> new DisintegratorModuleItem(props, DisintegratorItem.MAX_LOOTING_MODULES));

    public static final DeferredItem<DisintegratorModuleItem> DAMAGE_MODULE =
        ITEMS.registerItem("damage_module",
            props -> new DisintegratorModuleItem(props, DisintegratorItem.MAX_DAMAGE_MODULES));

    public static final DeferredItem<DisintegratorModuleItem> ATTACK_SPEED_MODULE =
        ITEMS.registerItem("attack_speed_module",
            props -> new DisintegratorModuleItem(props, DisintegratorItem.MAX_ATTACK_SPEED_MODULES));

    public static final DeferredItem<DisintegratorModuleItem> SWEEP_MODULE =
        ITEMS.registerItem("sweep_module", props -> new DisintegratorModuleItem(props, 1));

                
    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
