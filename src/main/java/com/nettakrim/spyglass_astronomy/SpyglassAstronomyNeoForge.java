package com.nettakrim.spyglass_astronomy;

import com.nettakrim.spyglass_astronomy.commands.SpyglassAstronomyCommands;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@Mod(SpyglassAstronomyClient.MODID)
public final class SpyglassAstronomyNeoForge {
    public SpyglassAstronomyNeoForge() {
        SpyglassAstronomyClient.initializeClient();
    }

    @EventBusSubscriber(modid = SpyglassAstronomyClient.MODID, value = Dist.CLIENT)
    public static final class ClientEvents {
        private ClientEvents() {
        }

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            SpyglassAstronomyClient.update();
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
        }

        @SubscribeEvent
        public static void onRenderLevelStage(RenderLevelStageEvent event) {
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                return;
            }

            if (!SpaceRenderingManager.isShadersActive()) {
                return;
            }

            if (SpaceRenderingManager.isRenderingShadowPass()) {
                return;
            }

            if (SpyglassAstronomyClient.spaceRenderingManager == null || SpyglassAstronomyClient.world == null) {
                return;
            }

            PoseStack poseStack = new PoseStack();
            poseStack.mulPose(event.getModelViewMatrix());
            SpyglassAstronomyClient.spaceRenderingManager.render(
                    poseStack,
                    event.getProjectionMatrix(),
                    event.getPartialTick().getGameTimeDeltaPartialTick(true)
            );
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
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
