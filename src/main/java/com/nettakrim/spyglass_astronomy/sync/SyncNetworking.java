package com.nettakrim.spyglass_astronomy.sync;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class SyncNetworking {
    private static final String PROTOCOL_VERSION = "1";

    private SyncNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        // Optional so clients without this mod can still join a server running this mod,
        // and clients with this mod can still join servers without it.
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION).optional();

        registrar.playBidirectional(SyncDataPayload.TYPE, SyncDataPayload.STREAM_CODEC, SyncNetworking::handleData);
        registrar.playToServer(SyncRequestPayload.TYPE, SyncRequestPayload.STREAM_CODEC, SyncNetworking::handleRequest);
        registrar.playToClient(SyncAdminPayload.TYPE, SyncAdminPayload.STREAM_CODEC, SyncNetworking::handleAdminPrivileges);
    }

    private static void handleData(SyncDataPayload payload, IPayloadContext context) {
        if (context.flow().isClientbound()) {
            SyncClient.receiveData(payload.data());
        } else if (context.player() instanceof ServerPlayer player) {
            ServerSyncData.receiveData(player, payload.data());
        }
    }

    private static void handleRequest(SyncRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            ServerSyncData.sendData(player, ServerSyncData.getData(player));
        }
    }

    private static void handleAdminPrivileges(SyncAdminPayload payload, IPayloadContext context) {
        if (context.flow().isClientbound()) {
            SyncClient.receiveAdminPrivileges(payload.allowAdminPrivileges());
        }
    }
}
