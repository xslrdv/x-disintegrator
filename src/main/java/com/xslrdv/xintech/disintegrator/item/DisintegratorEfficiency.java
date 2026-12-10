package com.xslrdv.xintech.disintegrator.item;

import com.mojang.serialization.Codec;
import com.xslrdv.xintech.disintegrator.Disintegrator;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

public enum DisintegratorEfficiency implements StringRepresentable {
    OFF(0, "off", 0.0F, "0", 0),       // off, nothing to break
    SLOW(1, "slow", 8.0F, "8", 0),     // how in Diamond (8)
    NORMAL(2, "normal", 160.0F, "20", 1), // x20 compare to Diamond (8 * 20)
    FAST(3, "fast", 600.0F, "100", 2); // x100 compare to Diamond (8 * 75)

    public static final int COLOR = 0xFF55FFFF; // turquoise (diamond)

    public static final IntFunction<DisintegratorEfficiency> BY_ID =
            ByIdMap.continuous(efficiency -> efficiency.getId(), values(), ByIdMap.OutOfBoundsStrategy.WRAP);

    public static final Codec<DisintegratorEfficiency> CODEC = StringRepresentable.fromEnum(DisintegratorEfficiency::values);
    public static final StreamCodec<ByteBuf, DisintegratorEfficiency> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, efficiency -> efficiency.getId());

    private final int id;
    private final String name;
    private final float miningEfficiency;
    private final String multiplier;
    private final int requiredModules;

    DisintegratorEfficiency(int id, String name, float miningEfficiency, String multiplier, int requiredModules) {
        this.id = id;
        this.name = name;
        this.miningEfficiency = miningEfficiency;
        this.multiplier = multiplier;
        this.requiredModules = requiredModules;
    }


    public int getId() { return id; }
    public int getColor() { return COLOR; }
    
    public float getMiningEfficiency() { return miningEfficiency; }
    public int getRequiredModules() { return requiredModules; }

    public Component getDisplayName() {
        return Component.translatable("efficiency." + Disintegrator.MODID + "." + name);
    }

    public Component getMultiplierDisplayName() {
        return getDisplayName().copy().append(" x" + multiplier);
    }

    public DisintegratorEfficiency next(int installedModules) {
        DisintegratorEfficiency[] values = values();
        int nextIndex = (this.ordinal() + 1) % values.length;

        while (values[nextIndex].requiredModules > installedModules) {
            nextIndex = (nextIndex + 1) % values.length;
        }
        return values[nextIndex];
    }

    public DisintegratorEfficiency clampToModules(int installedModules) {
        if (this.requiredModules <= installedModules) {
            return this;
        }
        DisintegratorEfficiency[] values = values();
        for (int i = values.length - 1; i >= 0; i--) {
            if (values[i].requiredModules <= installedModules) {
                return values[i];
            }
        }
        return OFF;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
