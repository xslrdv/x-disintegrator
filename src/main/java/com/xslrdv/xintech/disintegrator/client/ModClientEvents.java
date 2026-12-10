package com.xslrdv.xintech.disintegrator.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.client.hud.DisintegratorHud;
import com.xslrdv.xintech.disintegrator.client.screen.DisintegratorModificationScreen;
import com.xslrdv.xintech.disintegrator.client.screen.EfficiencyScreen;
import com.xslrdv.xintech.disintegrator.client.screen.ModeScreen;
import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;
import com.xslrdv.xintech.disintegrator.network.OpenModificationMenuPayload;
import com.xslrdv.xintech.disintegrator.registry.ModMenus;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.Zone;
import net.minecraft.resources.Identifier;

@EventBusSubscriber(modid = Disintegrator.MODID, value = Dist.CLIENT)
public class ModClientEvents {

    private static boolean wasModeKeyDown = false;
    private static boolean wasEfficiencyKeyDown = false;
    private static boolean wasModificationKeyDown = false;

    public static KeyMapping MODE_MENU_KEY;
    public static KeyMapping EFFICIENCY_MENU_KEY;
    public static KeyMapping MODIFICATION_MENU_KEY;

    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(
        Identifier.fromNamespaceAndPath("xintech", "main")
    );

    @SubscribeEvent
    public static void onGui(RegisterGuiLayersEvent e) {
        e.registerAboveAll(
            Identifier.fromNamespaceAndPath(Disintegrator.MODID, "disintegrator_hud"),
            DisintegratorHud::render

        );
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.DISINTEGRATOR_MODIFICATION.get(), DisintegratorModificationScreen::new);
    }

    @SubscribeEvent
    public static void onKeys(RegisterKeyMappingsEvent e) {
        e.registerCategory(CATEGORY);

        MODE_MENU_KEY = new KeyMapping("key." + Disintegrator.MODID + ".mode_menu", InputConstants.KEY_C, CATEGORY);
        e.register(MODE_MENU_KEY);

        EFFICIENCY_MENU_KEY = new KeyMapping("key." + Disintegrator.MODID + ".efficiency_menu", InputConstants.KEY_V, CATEGORY);
        e.register(EFFICIENCY_MENU_KEY);

        MODIFICATION_MENU_KEY = new KeyMapping("key." + Disintegrator.MODID + ".modification_menu", InputConstants.KEY_Z, CATEGORY);
        e.register(MODIFICATION_MENU_KEY);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (mc.gui.screen() != null) {
            wasModeKeyDown = MODE_MENU_KEY != null && MODE_MENU_KEY.isDown();
            wasEfficiencyKeyDown = EFFICIENCY_MENU_KEY != null && EFFICIENCY_MENU_KEY.isDown();
            wasModificationKeyDown = MODIFICATION_MENU_KEY != null && MODIFICATION_MENU_KEY.isDown();
            return;
        }

        if (MODE_MENU_KEY != null) {
            boolean isModeDown = MODE_MENU_KEY.isDown();
            if (isModeDown && !wasModeKeyDown) {
                ItemStack held = mc.player.getMainHandItem();
                if (held.getItem() instanceof DisintegratorItem) {
                    try (Zone _ = Profiler.get().zone(Disintegrator.MODID + ":openModeMenu")) {
                        mc.gui.setScreen(new ModeScreen(
                                held,
                                DisintegratorItem.getMode(held),
                                MODE_MENU_KEY
                        ));
                    }
                }
            }
            wasModeKeyDown = isModeDown;
        }

        if (EFFICIENCY_MENU_KEY != null) {
            boolean isEffDown = EFFICIENCY_MENU_KEY.isDown();
            if (isEffDown && !wasEfficiencyKeyDown) {
                ItemStack held = mc.player.getMainHandItem();
                if (held.getItem() instanceof DisintegratorItem) {
                    try (Zone _ = Profiler.get().zone(Disintegrator.MODID + ":openEfficiencyMenu")) {
                        mc.gui.setScreen(new EfficiencyScreen(
                                held,
                                DisintegratorItem.getEfficiency(held),
                                EFFICIENCY_MENU_KEY
                        ));
                    }
                }
            }
            wasEfficiencyKeyDown = isEffDown;
        }

        if (MODIFICATION_MENU_KEY != null) {
            boolean isModificationDown = MODIFICATION_MENU_KEY.isDown();
            if (isModificationDown && !wasModificationKeyDown) {
                boolean holdingDisintegrator = mc.player.getMainHandItem().getItem() instanceof DisintegratorItem
                        || mc.player.getOffhandItem().getItem() instanceof DisintegratorItem;

                if (holdingDisintegrator) {
                    ClientPacketDistributor.sendToServer(new OpenModificationMenuPayload());
                }
            }
            wasModificationKeyDown = isModificationDown;
        }
    }
}
