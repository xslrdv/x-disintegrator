package com.xslrdv.xintech.disintegrator.client.hud;

import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.item.DisintegratorEfficiency;
import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;
import com.xslrdv.xintech.disintegrator.item.DisintegratorMode;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;

public class DisintegratorHud {

    public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof DisintegratorItem)) return;

        DisintegratorMode mode = DisintegratorItem.getMode(stack);
        DisintegratorEfficiency efficiency = DisintegratorItem.getEfficiency(stack);

        Font font = mc.font;

        Component modeLine = Component.translatable(
                "tooltip." + Disintegrator.MODID + ".mode",
                mode.getDisplayName()
        );

        Component efficiencyLine = Component.translatable(
                "tooltip." + Disintegrator.MODID + ".efficiency",
                efficiency.getMultiplierDisplayName()
        );

        int stored = DisintegratorItem.getStoredEnergy(stack);
        int capacity = Math.max(1, DisintegratorItem.getCapacity(stack));
        int percent = Math.round((stored * 100.0f) / capacity);
       
        Component energyLine = Component.translatable(
                "tooltip." + Disintegrator.MODID + ".stored_energy",
                percent + "%"
        );
        
        float scale = 0.7f;
        float scaledLineHeight = font.lineHeight * scale;

        int marginLeft = 3;
        int marginBottom = 3;
        float gap = 2.0f;

        float x = marginLeft;
        float yBottom = g.guiHeight() - marginBottom;

        float energyY = yBottom - scaledLineHeight;
        float efficiencyY = energyY - scaledLineHeight - gap;
        float modeY = efficiencyY - scaledLineHeight - gap;

        drawScaledText(g, font, modeLine, x, modeY, scale, 0xFFFFAA00); // orange (gold)
        drawScaledText(g, font, efficiencyLine, x, efficiencyY, scale, 0xFF55FFFF); // turquoise (diamond)
        drawScaledText(g, font, energyLine, x, energyY, scale, 0xFFFF5555); // red (redstone)
    }

    private static void drawScaledText(GuiGraphicsExtractor g, Font font, Component text,
                                       float x, float y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(font, text, 0, 0, color, true);
        g.pose().popMatrix();
    }
}
