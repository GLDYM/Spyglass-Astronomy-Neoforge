package com.nettakrim.spyglass_astronomy.sync;

import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent by the client to ask the server for the current shared sky data
 * (for example after a dimension change).
 */
public record SyncRequestPayload() implements CustomPacketPayload {
    public static final Type<SyncRequestPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpyglassAstronomyClient.MODID, "sync_request")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncRequestPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {},
        buf -> new SyncRequestPayload()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
