package com.xslrdv.xintech.disintegrator.datagen;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.Holder;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.stream.Stream;

import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.registry.ModItems;

public class ModModelProvider extends ModelProvider {

    public ModModelProvider(PackOutput output) {
        super(output, Disintegrator.MODID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        for (DeferredHolder<Item, ? extends Item> entry : ModItems.ITEMS.getEntries()) {
            Item item = entry.get();

            // Skip DISINTEGRATOR, he have custom mode and .json file
            if (item == ModItems.DISINTEGRATOR.get()) {
                continue;
            }

            itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
        }
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return ModItems.ITEMS.getEntries().stream()
                .filter(entry -> entry.get() != ModItems.DISINTEGRATOR.get());
    }
}