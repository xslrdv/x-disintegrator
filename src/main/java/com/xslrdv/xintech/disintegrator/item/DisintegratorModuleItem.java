package com.xslrdv.xintech.disintegrator.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;

import com.xslrdv.xintech.disintegrator.Disintegrator;

public class DisintegratorModuleItem extends Item {
    private final int maxInstalledCount;

    public DisintegratorModuleItem(Properties properties, int maxInstalledCount) {
        super(properties.stacksTo(maxInstalledCount));
        this.maxInstalledCount = maxInstalledCount;
    }

    public int getMaxInstalledCount() {
        return this.maxInstalledCount;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(
            Component.translatable(
                "tooltip." + Disintegrator.MODID + ".module.target",
                Component.translatable("item." + Disintegrator.MODID + ".disintegrator")
            ).withStyle(ChatFormatting.DARK_AQUA)
        );

        tooltipAdder.accept(
            Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY)
        );
        
        // Max install limit, this from max item stack too
        tooltipAdder.accept(
            Component.translatable("tooltip." + Disintegrator.MODID + ".module.max", this.maxInstalledCount)
                .withStyle(ChatFormatting.GOLD)
        );
    }
}
