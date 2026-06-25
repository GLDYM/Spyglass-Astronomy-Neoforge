package com.nettakrim.spyglass_astronomy;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class SpaceRenderingManager {
    private final VertexBuffer starsBuffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
    private boolean starsReady = false;

    private final VertexBuffer constellationsBuffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
    private boolean constellationsReady = false;

    private final VertexBuffer drawingConstellationsBuffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
    private boolean drawingReady = false;

    private final VertexBuffer planetsBuffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
    private boolean planetsReady = false;

    private static float heightScale = 1;
    private static Boolean shaderModLoaded;

    public static boolean constellationsVisible;
	public static boolean starsVisible;
    public static boolean orbitingBodiesVisible;
    public static boolean oldStarsVisible;
    public static boolean starsAlwaysVisible;

    private float starVisibility;

    private boolean constellationsNeedsUpdate = true;

    private File data = null;
    private final Path storagePath;
    private final String fileName;

    public SpaceRenderingManager() {
        storagePath = SpyglassAstronomyClient.client.gameDirectory.toPath().resolve(".spyglass_astronomy");

        fileName = storagePath +"/rendering.txt";

        constellationsVisible = true;
        starsVisible = true;
        orbitingBodiesVisible = true;
        oldStarsVisible = false;
        starsAlwaysVisible = false;

        if (Files.exists(storagePath)) {
            data = new File(fileName);
            if (data.exists()) {
                loadData();
            }
        }
    }

    private void loadData() {
        try {
            if (data.exists()) {
                Scanner scanner = new Scanner(data);
                String s = scanner.nextLine();
                scanner.close();
                constellationsVisible = charTrue(s, 0);
                starsVisible = charTrue(s, 1);
                orbitingBodiesVisible = charTrue(s, 2);
                oldStarsVisible = charTrue(s, 3);
                starsAlwaysVisible = charTrue(s, 4);
            }
        } catch (IOException e) {
            SpyglassAstronomyClient.LOGGER.info("Failed to load data");
        }
    }

    private boolean charTrue(String s, int index) {
        return index < s.length() && s.charAt(index) == '1';
    }

    public void saveData() {
        try {
            if (data == null) {
                data = new File(fileName);
                storagePath.toFile().mkdirs();
                data.createNewFile();
            }
            FileWriter writer = new FileWriter(data);
            String s = (constellationsVisible ? "1" : "0") + (starsVisible ? "1" : "0") + (orbitingBodiesVisible ? "1" : "0") + (oldStarsVisible ? "1" : "0") + (starsAlwaysVisible ? "1" : "0");
            writer.write(s);
            writer.close();

        } catch (IOException e) {
            SpyglassAstronomyClient.LOGGER.info("Failed to save data");
        }
    }

    public void updateSpace(int ticks) {
        updateHeightScale();
        if (Constellation.selected != null && !SpyglassAstronomyClient.isHoldingSpyglass()) {
            Constellation.deselect();
            constellationsNeedsUpdate = true;
        }
        if (constellationsNeedsUpdate) {
            updateConstellationsState();
            constellationsNeedsUpdate = false;
        }

        if (Star.selected != null && !SpyglassAstronomyClient.isHoldingSpyglass()) {
            Star.deselect();
        }
        if (OrbitingBody.selected != null && !SpyglassAstronomyClient.isHoldingSpyglass()) {
            OrbitingBody.deselect();
        }

        updateStars(ticks);
        updateOrbits(ticks);
    }

    public void scheduleConstellationsUpdate() {
        constellationsNeedsUpdate = true;
    }

    public void cancelDrawing() {
    }

    private void updateConstellationsState() {
        if (SpyglassAstronomyClient.constellations.isEmpty()) {
            constellationsReady = false;
            return;
        }

        BufferBuilder bufferBuilder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Constellation constellation : SpyglassAstronomyClient.constellations) {
            constellation.setVertices(bufferBuilder, false);
        }

        constellationsBuffer.bind();
        constellationsBuffer.upload(bufferBuilder.buildOrThrow());
        VertexBuffer.unbind();
        constellationsReady = true;
    }

    private void updateStars(int ticks) {
        if (SpyglassAstronomyClient.stars.isEmpty()) {
            starsReady = false;
            return;
        }
        for (Star star : SpyglassAstronomyClient.stars) {
            star.update(ticks);
        }

        BufferBuilder bufferBuilder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Star star : SpyglassAstronomyClient.stars) {
            star.setVertices(bufferBuilder);
        }

        starsBuffer.bind();
        starsBuffer.upload(bufferBuilder.buildOrThrow());
        VertexBuffer.unbind();
        starsReady = true;
    }

    private void updateOrbits(int ticks) {
        if (!SpyglassAstronomyClient.orbitingBodies.isEmpty()) {
            Long day = SpyglassAstronomyClient.getDay();
            float dayFraction = SpyglassAstronomyClient.getDayFraction();
            Vector3f referencePosition = SpyglassAstronomyClient.earthOrbit.getRotatedPositionAtGlobalTime(day, dayFraction, true);
            Vector3f normalisedReferencePosition = new Vector3f(referencePosition);
            normalisedReferencePosition.normalize();

            for (OrbitingBody orbitingBody : SpyglassAstronomyClient.orbitingBodies) {
                orbitingBody.update(ticks, referencePosition, normalisedReferencePosition, day, dayFraction);
            }

            BufferBuilder bufferBuilder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (OrbitingBody orbitingBody : SpyglassAstronomyClient.orbitingBodies) {
                orbitingBody.setVertices(bufferBuilder);
            }

            planetsBuffer.bind();
            planetsBuffer.upload(bufferBuilder.buildOrThrow());
            VertexBuffer.unbind();
            planetsReady = true;
        } else {
            planetsReady = false;
        }
    }

    private void updateDrawingConstellation() {
        if (SpyglassAstronomyClient.drawingConstellation == null) {
            drawingReady = false;
            return;
        }

        BufferBuilder bufferBuilder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        SpyglassAstronomyClient.drawingConstellation.setVertices(bufferBuilder, true);
        drawingConstellationsBuffer.bind();
        drawingConstellationsBuffer.upload(bufferBuilder.buildOrThrow());
        VertexBuffer.unbind();
        drawingReady = true;
    }

    public void render(PoseStack poseStack, Matrix4f projectionMatrix, float tickDelta, Camera camera, boolean isFoggy, Runnable runnable) {
        if (SpyglassAstronomyClient.world == null || isFoggy) {
            return;
        }

        FogType fogType = camera.getFluidInCamera();
        if (fogType == FogType.POWDER_SNOW || fogType == FogType.LAVA) {
            return;
        }

        if (SpyglassAstronomyClient.world.effects().skyType() != DimensionSpecialEffects.SkyType.NORMAL) {
            return;
        }

        starVisibility = starsAlwaysVisible ? 1 : SpyglassAstronomyClient.world.getStarBrightness(tickDelta) * (1.0f - SpyglassAstronomyClient.world.getRainLevel(tickDelta));
        if (starVisibility <= 0) {
            return;
        }

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        FogRenderer.setupNoFog();

        poseStack.popPose();
        poseStack.pushPose();
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-90.0f));
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(SpyglassAstronomyClient.getStarAngle()));
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(45f));

        float colorScale = starVisibility + Math.min(heightScale, 0.5f);
        RenderSystem.setShaderColor(colorScale, colorScale, colorScale, starVisibility);

        if (starsVisible && starsReady) {
            starsBuffer.bind();
            starsBuffer.drawWithShader(poseStack.last().pose(), projectionMatrix, GameRenderer.getPositionColorShader());
            VertexBuffer.unbind();
        }

        if (constellationsVisible) {
            if (constellationsReady) {
                constellationsBuffer.bind();
                constellationsBuffer.drawWithShader(poseStack.last().pose(), projectionMatrix, GameRenderer.getPositionColorShader());
                VertexBuffer.unbind();
            }
            if (SpyglassAstronomyClient.isDrawingConstellation || drawingReady) {
                updateDrawingConstellation();
                if (drawingReady) {
                    drawingConstellationsBuffer.bind();
                    drawingConstellationsBuffer.drawWithShader(poseStack.last().pose(), projectionMatrix, GameRenderer.getPositionColorShader());
                    VertexBuffer.unbind();
                }
            }
        }

        if (orbitingBodiesVisible && planetsReady) {
            poseStack.popPose();
            poseStack.pushPose();
            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(SpyglassAstronomyClient.getPositionInOrbit(360f) * (1 - 1 / SpyglassAstronomyClient.earthOrbit.period) + 180));

            planetsBuffer.bind();
            planetsBuffer.drawWithShader(poseStack.last().pose(), projectionMatrix, GameRenderer.getPositionColorShader());
            VertexBuffer.unbind();
        }

        runnable.run();
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static boolean isShaderModLoaded() {
        if (shaderModLoaded == null) {
            shaderModLoaded = SpyglassAstronomyNeoForge.isModLoaded("iris") || SpyglassAstronomyNeoForge.isModLoaded("oculus");
        }
        return shaderModLoaded;
    }

    private static boolean queryIrisBoolean(String methodName) {
        if (!isShaderModLoaded()) {
            return false;
        }

        try {
            Class<?> irisApiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = irisApiClass.getMethod("getInstance").invoke(null);
            return (boolean) irisApiClass.getMethod(methodName).invoke(instance);
        } catch (Exception exception) {
            SpyglassAstronomyClient.LOGGER.debug("Failed to query Iris API method {} reflectively.", methodName, exception);
            return false;
        }
    }

    public static boolean isShadersActive() {
        return queryIrisBoolean("isShaderPackInUse");
    }

    public static boolean isRenderingShadowPass() {
        return queryIrisBoolean("isRenderingShadowPass");
    }

    public static void updateHeightScale() {
        heightScale = Mth.clamp((SpyglassAstronomyClient.getHeight()-32f)/256f, 0f, 1f);
    }

    public static float getHeightScale() {
        return heightScale;
    }

    public boolean starsCurrentlyVisible() {
        return starVisibility > 0;
    }
}
