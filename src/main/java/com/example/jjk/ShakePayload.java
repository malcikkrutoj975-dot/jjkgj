package com.example.jjk;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Сервер -> клиент: потряси камеру. */
public record ShakePayload(float intensity, int ticks) implements CustomPacketPayload {
    public static final Type<ShakePayload> TYPE = new Type<>(Jjk.id("shake"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShakePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ShakePayload::intensity,
            ByteBufCodecs.VAR_INT, ShakePayload::ticks,
            ShakePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
