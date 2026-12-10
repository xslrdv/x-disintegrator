package com.xslrdv.xintech.disintegrator.item;

import com.mojang.serialization.Codec;
import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.registry.ModItems;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntFunction;
import java.util.function.Supplier;

public enum DisintegratorMode implements StringRepresentable {
    DEFAULT(0, "default", null, () -> new ItemStack(ModItems.DISINTEGRATOR.get())),
    HOE(1, "hoe", () -> ModItems.HOE_MODULE.get(), () -> new ItemStack(Items.DIAMOND_HOE)),
    SHEARS(2, "shears", () -> ModItems.SHEARS_MODULE.get(), () -> new ItemStack(Items.SHEARS)),
    UTILITY(3, "utility", () -> ModItems.UTILITY_MODULE.get(), () -> new ItemStack(Items.DIAMOND_AXE)),
    SILK_TOUCH(4, "silk_touch", () -> ModItems.SILK_TOUCH_MODULE.get(), () -> new ItemStack(Items.ENCHANTED_BOOK));

    public static final int COLOR = 0xFFFFAA00; // Orange (gold)

    public static final IntFunction<DisintegratorMode> BY_ID =
            ByIdMap.continuous(mode -> mode.getId(), values(), ByIdMap.OutOfBoundsStrategy.WRAP);

    public static final Codec<DisintegratorMode> CODEC = StringRepresentable.fromEnum(DisintegratorMode::values);
    public static final StreamCodec<ByteBuf, DisintegratorMode> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, mode -> mode.getId());

    private final int id;
    private final String name;
    @Nullable
    private final Supplier<Item> requiredModule;
    private final Supplier<ItemStack> iconSupplier;

    DisintegratorMode(int id, String name, @Nullable Supplier<Item> requiredModule, Supplier<ItemStack> iconSupplier) {
        this.id = id;
        this.name = name;
        this.requiredModule = requiredModule;
        this.iconSupplier = iconSupplier;
    }

    public int getId() { return id; }
    public int getColor() { return COLOR; }

    @Nullable
    public Item getRequiredModule() {
        return requiredModule != null ? requiredModule.get() : null;
    }

    public ItemStack getIcon() {
        return iconSupplier.get();
    }

    public Component getDisplayName() {
        return Component.translatable("mode." + Disintegrator.MODID + "." + name);
    }

    public boolean isUnlocked(ItemStack disintegratorStack) {
        if (this.requiredModule == null) {
            return true; // Default mode always available
        }
        return DisintegratorItem.hasModule(disintegratorStack, this.requiredModule.get());
    }

    public DisintegratorMode next(ItemStack disintegratorStack) {
        DisintegratorMode[] values = values();
        int nextIndex = (this.ordinal() + 1) % values.length;

        while (!values[nextIndex].isUnlocked(disintegratorStack)) {
            nextIndex = (nextIndex + 1) % values.length;
        }
        return values[nextIndex];
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
