package com.nettakrim.spyglass_astronomy.sync;

import com.nettakrim.spyglass_astronomy.mixin.BiomeManagerAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server-side authority for the shared sky. The data lives in the world folder, so it is
 * saved with the world and shared by every player who connects to the server.
 */
public final class ServerSyncData {
    public static final int SAVE_FORMAT = 1;
    private static final int DEFAULT_STAR_COUNT = 1024;
    private static final float DEFAULT_YEAR_LENGTH = 8.0F;
    private static final Logger LOGGER = LoggerFactory.getLogger("Spyglass Astronomy Sync");

    private ServerSyncData() {
    }

    public static void onPlayerLogin(ServerPlayer player) {
        if (sendData(player, getData(player))) {
            sendAdminPrivileges(player);
        }
    }

    public static void sendAdminPrivileges(ServerPlayer player) {
        if (!player.connection.hasChannel(SyncAdminPayload.TYPE)) {
            return;
        }
        boolean allowed = SyncConfig.allowAdminCommands() || player.hasPermissions(2);
        PacketDistributor.sendToPlayer(player, new SyncAdminPayload(allowed));
    }

    public static void receiveData(ServerPlayer player, String data) {
        if (data == null || !data.startsWith("Spyglass Astronomy - Format: ")) {
            LOGGER.warn("Ignoring invalid sky data from {}", player.getScoreboardName());
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        long seedHash = getSeedHash(player);
        saveData(server, seedHash, data);

        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other == player) {
                continue;
            }
            sendData(other, data);
        }
    }

    public static boolean sendData(ServerPlayer player, String data) {
        if (!player.connection.hasChannel(SyncDataPayload.TYPE)) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, new SyncDataPayload(data));
        return true;
    }

    public static String getData(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return createDefaultData(getSeedHash(player));
        }
        return getData(server, getSeedHash(player));
    }

    public static String getData(MinecraftServer server, long seedHash) {
        Path dataPath = getDataPath(server, seedHash);
        ensureDataFile(dataPath, seedHash);
        try {
            return Files.readString(dataPath);
        } catch (IOException e) {
            LOGGER.error("Failed to read shared sky data at {}", dataPath, e);
            return createDefaultData(seedHash);
        }
    }

    public static void saveData(MinecraftServer server, long seedHash, String data) {
        Path dataPath = getDataPath(server, seedHash);
        ensureDataFile(dataPath, seedHash);
        try {
            Files.writeString(dataPath, data);
        } catch (IOException e) {
            LOGGER.error("Failed to save shared sky data at {}", dataPath, e);
        }
    }

    private static void ensureDataFile(Path dataPath, long seedHash) {
        if (Files.exists(dataPath)) {
            return;
        }
        try {
            Files.createDirectories(dataPath.getParent());
            Files.writeString(dataPath, createDefaultData(seedHash));
        } catch (IOException e) {
            LOGGER.error("Failed to create shared sky data at {}", dataPath, e);
        }
    }

    private static String createDefaultData(long seedHash) {
        return "Spyglass Astronomy - Format: " + SAVE_FORMAT
            + "\n---\n"
            + seedHash
            + "\n---"
            + "\n---"
            + "\n---"
            + "\n---\n"
            + DEFAULT_STAR_COUNT + " " + DEFAULT_YEAR_LENGTH
            + "\n---";
    }

    public static Path getDataPath(MinecraftServer server, long seedHash) {
        return server.getWorldPath(LevelResource.ROOT)
            .resolve("data")
            .resolve("spyglass_astronomy")
            .resolve(seedHash + ".txt");
    }

    public static long getSeedHash(ServerPlayer player) {
        return ((BiomeManagerAccessor) player.level().getBiomeManager()).getBiomeZoomSeed();
    }
}
