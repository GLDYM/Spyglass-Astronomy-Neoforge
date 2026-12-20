package com.nettakrim.spyglass_astronomy;

import com.nettakrim.spyglass_astronomy.commands.SpyglassAstronomyCommands;
import com.nettakrim.spyglass_astronomy.sync.SyncClient;
import com.nettakrim.spyglass_astronomy.sync.SyncConfig;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

@Mod(SpyglassAstronomyClient.MODID)
public final class SpyglassAstronomyNeoForge {
    public SpyglassAstronomyNeoForge(ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, SyncConfig.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            SpyglassAstronomyClient.initializeClient();
        }
    }

    @EventBusSubscriber(modid = SpyglassAstronomyClient.MODID, value = Dist.CLIENT)
    public static final class ClientEvents {
        private ClientEvents() {
        }

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            SpyglassAstronomyClient.update();
            SyncClient.tick(Minecraft.getInstance());
        }

        @SubscribeEvent
        public static void onClientLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null) {
                return;
            }

            SpyglassAstronomyClient.loadSpace(client.level, true);
        }

        @SubscribeEvent
        public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            SpyglassAstronomyClient.saveSpace();
            SpyglassAstronomyClient.clearSpace();
            SyncClient.reset();
        }

        @SubscribeEvent
        public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
            SpyglassAstronomyCommands.register(event.getDispatcher());
        }
    }

    public static boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
