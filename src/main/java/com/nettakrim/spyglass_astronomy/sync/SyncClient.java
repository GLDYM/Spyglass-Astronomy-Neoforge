package com.nettakrim.spyglass_astronomy.sync;

import com.nettakrim.spyglass_astronomy.Constellation;
import com.nettakrim.spyglass_astronomy.OrbitingBody;
import com.nettakrim.spyglass_astronomy.SpaceDataManager;
import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import com.nettakrim.spyglass_astronomy.Star;
import com.nettakrim.spyglass_astronomy.commands.admin_subcommands.StarCountCommand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;

/**
 * Client-side state of the server-forced sky sync. Only loaded on the physical client.
 */
public final class SyncClient {
    private static final Logger LOGGER = LoggerFactory.getLogger("Spyglass Astronomy Sync");

    public static boolean shouldSync;
    public static boolean adminPrivileges;

    private static String pendingData;
    private static ClientLevel lastLevel;

    private SyncClient() {
    }

    public static void reset() {
        shouldSync = false;
        adminPrivileges = false;
        pendingData = null;
        lastLevel = null;
    }

    public static void receiveData(String data) {
        if (!shouldSync) {
            shouldSync = true;
            LOGGER.info("Spyglass Astronomy Sync detected on the server. Enabling sync.");
        }

        if (!isSpaceReady()) {
            pendingData = data;
            return;
        }
        applyData(data);
    }

    public static void receiveAdminPrivileges(boolean allowed) {
        adminPrivileges = allowed;
    }

    public static void tick(Minecraft client) {
        if (client.level != lastLevel) {
            lastLevel = client.level;
            if (shouldSync && client.player != null) {
                requestData();
            }
        }

        if (pendingData != null && isSpaceReady()) {
            String data = pendingData;
            pendingData = null;
            applyData(data);
        }
    }

    private static boolean isSpaceReady() {
        return SpyglassAstronomyClient.world != null
            && SpyglassAstronomyClient.spaceDataManager != null
            && SpyglassAstronomyClient.spaceRenderingManager != null;
    }

    private static void applyData(String data) {
        if (!isSpaceReady()) {
            pendingData = data;
            return;
        }

        pendingData = null;

        Constellation.deselect();
        Star.deselect();
        OrbitingBody.deselect();
        SpyglassAstronomyClient.isDrawingConstellation = false;
        SpyglassAstronomyClient.drawingConstellation = null;

        SpyglassAstronomyClient.constellations = new ArrayList<>();
        SpaceDataManager manager = SpyglassAstronomyClient.spaceDataManager;
        manager.loadDataFromString(data);

        // Keep the constellations that were just parsed; the stars they reference are regenerated.
        SpyglassAstronomyClient.generateStars(null, true, false);
        SpyglassAstronomyClient.generatePlanets(null, true);

        for (Constellation constellation : SpyglassAstronomyClient.constellations) {
            constellation.initaliseStarLines();
        }

        SpyglassAstronomyClient.spaceRenderingManager.scheduleConstellationsUpdate();
        SpyglassAstronomyClient.spaceRenderingManager.updateSpace(0);

        StarCountCommand.invalidatedConstellations.clear();

        if (SpyglassAstronomyClient.knowledge != null) {
            SpyglassAstronomyClient.updateKnowledge();
        }
    }

    public static void sendCurrentData() {
        if (!shouldSync) {
            return;
        }
        SpaceDataManager manager = SpyglassAstronomyClient.spaceDataManager;
        if (manager == null) {
            return;
        }
        sendData(manager.dataToString());
    }

    private static void sendData(String data) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null || !connection.hasChannel(SyncDataPayload.TYPE)) {
            return;
        }
        PacketDistributor.sendToServer(new SyncDataPayload(data));
    }

    public static void requestData() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null || !connection.hasChannel(SyncRequestPayload.TYPE)) {
            return;
        }
        PacketDistributor.sendToServer(new SyncRequestPayload());
    }

    /**
     * @param adminCommand true for /sga:admin commands, false for commands that only make sense
     *                     when every player has their own sky (sharing codes, change management)
     * @return true if the command may run
     */
    public static boolean checkCommand(boolean adminCommand) {
        if (!shouldSync) {
            return true;
        }
        // Singleplayer (integrated server) has no multiplayer permission rules to enforce.
        if (Minecraft.getInstance().getSingleplayerServer() != null) {
            return true;
        }
        if (adminCommand) {
            if (adminPrivileges) {
                return true;
            }
            SpyglassAstronomyClient.say("commands.sync.no_permission");
            return false;
        }
        SpyglassAstronomyClient.say("commands.sync.disabled");
        return false;
    }
}
