package com.xslrdv.xintech.disintegrator.network;

import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.item.DisintegratorEfficiency;
import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetEfficiencyPayload(DisintegratorEfficiency efficiency) implements CustomPacketPayload {

    public static final Type<SetEfficiencyPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Disintegrator.MODID, "set_efficiency"));

    public static final StreamCodec<ByteBuf, SetEfficiencyPayload> STREAM_CODEC = StreamCodec.composite(
            DisintegratorEfficiency.STREAM_CODEC,
            payload -> payload.efficiency(),
            SetEfficiencyPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetEfficiencyPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            Player player = ctx.player();
            ItemStack main = player.getMainHandItem();
            if (main.getItem() instanceof DisintegratorItem) {
                DisintegratorItem.setEfficiency(main, payload.efficiency());
                DisintegratorEfficiency appliedEfficiency = DisintegratorItem.getEfficiency(main);
                player.sendOverlayMessage(
                    Component.translatable(
                        "tooltip." + Disintegrator.MODID + ".efficiency",
                        appliedEfficiency.getMultiplierDisplayName()
                    )
                );
            }
        });
    }
}
