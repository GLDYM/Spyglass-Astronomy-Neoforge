package com.nettakrim.spyglass_astronomy.sync;

import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Carries the complete shared sky data. Sent by the server when a modded client joins
 * (forcing synchronization) and by the client whenever the shared sky is modified.
 */
public record SyncDataPayload(String data) implements CustomPacketPayload {
    public static final Type<SyncDataPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpyglassAstronomyClient.MODID, "sync_data")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncDataPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8,
        SyncDataPayload::data,
        SyncDataPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
