package com.xslrdv.xintech.disintegrator.network;

import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;
import com.xslrdv.xintech.disintegrator.menu.DisintegratorModificationMenu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenModificationMenuPayload() implements CustomPacketPayload {

    public static final Type<OpenModificationMenuPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Disintegrator.MODID, "open_modification_menu"));

    public static final StreamCodec<ByteBuf, OpenModificationMenuPayload> STREAM_CODEC =
            StreamCodec.unit(new OpenModificationMenuPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenModificationMenuPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer serverPlayer) {
                InteractionHand hand = null;
                if (serverPlayer.getMainHandItem().getItem() instanceof DisintegratorItem) {
                    hand = InteractionHand.MAIN_HAND;
                } else if (serverPlayer.getOffhandItem().getItem() instanceof DisintegratorItem) {
                    hand = InteractionHand.OFF_HAND;
                }

                if (hand != null) {
                    final InteractionHand targetHand = hand;
                    serverPlayer.openMenu(
                            new SimpleMenuProvider(
                                    (id, inv, p) -> new DisintegratorModificationMenu(id, inv, targetHand),
                                    Component.translatable("container." + Disintegrator.MODID + ".modification")
                            ),
                            buf -> NeoForgeStreamCodecs.enumCodec(InteractionHand.class).encode(buf, targetHand)
                    );
                }
            }
        });
    }
}
