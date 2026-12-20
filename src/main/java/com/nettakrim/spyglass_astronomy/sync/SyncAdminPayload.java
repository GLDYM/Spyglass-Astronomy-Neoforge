package com.nettakrim.spyglass_astronomy.sync;

import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Tells the client whether it may use admin commands while the server is forcing sync.
 */
public record SyncAdminPayload(boolean allowAdminPrivileges) implements CustomPacketPayload {
    public static final Type<SyncAdminPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpyglassAstronomyClient.MODID, "sync_admin")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncAdminPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        SyncAdminPayload::allowAdminPrivileges,
        SyncAdminPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
