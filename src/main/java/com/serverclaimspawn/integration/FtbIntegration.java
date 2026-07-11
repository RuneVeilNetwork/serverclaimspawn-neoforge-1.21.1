package com.serverclaimspawn.integration;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class FtbIntegration {
    private static final Logger LOGGER = LoggerFactory.getLogger(FtbIntegration.class);

    @Nullable
    private static UUID cachedServerTeamId;

    @Nullable
    private static Method ftbTeamsApiMethod;
    @Nullable
    private static Method getTeamManager;
    @Nullable
    private static Method getTeamByName;
    @Nullable
    private static Method getTeams;
    @Nullable
    private static Method teamGetId;
    @Nullable
    private static Method teamIsServerTeam;
    @Nullable
    private static Method teamIsValid;
    @Nullable
    private static Method teamGetShortName;
    @Nullable
    private static Method teamGetProperty;
    @Nullable
    private static Object displayNameProperty;

    @Nullable
    private static Method ftbChunksApiMethod;
    @Nullable
    private static Method getClaimedChunk;
    @Nullable
    private static Method claimedChunkGetTeamData;
    @Nullable
    private static Method chunkTeamDataGetTeam;
    @Nullable
    private static Constructor<?> chunkDimPosConstructor;

    private FtbIntegration() {
    }

    public static boolean isAvailable() {
        return ModList.get().isLoaded("ftbteams")
                && ModList.get().isLoaded("ftbchunks")
                && ftbTeamsApiMethod != null
                && ftbChunksApiMethod != null;
    }

    public static void logAvailability() {
        if (initialize()) {
            LOGGER.info("[ftb] FTB Teams + FTB Chunks integration enabled.");
        } else if (ModList.get().isLoaded("ftbteams") || ModList.get().isLoaded("ftbchunks")) {
            LOGGER.error("[ftb] FTB mods are partially loaded but API reflection failed.");
        } else {
            LOGGER.warn("[ftb] FTB Teams or FTB Chunks not found; FTB chunk checks disabled.");
        }
    }

    public static void refreshServerTeam(MinecraftServer server) {
        cachedServerTeamId = null;
        if (!initialize()) {
            return;
        }

        String configuredName = ServerClaimSpawnConfig.INSTANCE.serverTeamName.get();
        if (configuredName == null || configuredName.isBlank()) {
            LOGGER.warn("[ftb] serverTeamName is empty; FTB server team matching disabled.");
            return;
        }

        boolean requireServerTeam = ServerClaimSpawnConfig.INSTANCE.requireServerTeamType.get();
        Optional<UUID> resolved = resolveTeam(configuredName.trim(), requireServerTeam);
        if (resolved.isEmpty()) {
            LOGGER.warn("[ftb] No FTB team matched serverTeamName='{}'. Create a server team or adjust config.", configuredName);
            return;
        }

        cachedServerTeamId = resolved.get();
        LOGGER.info("[ftb] Resolved server team '{}' (id={}).", configuredName, cachedServerTeamId);
    }

    public static boolean isFtbServerTeamClaim(ResourceKey<Level> dimension, ChunkPos chunkPos) {
        if (!initialize() || !ServerClaimSpawnConfig.INSTANCE.enableFtbChunksClaims.get()) {
            return false;
        }

        UUID serverTeamId = cachedServerTeamId;
        if (serverTeamId == null) {
            return false;
        }

        try {
            Object chunksApi = ftbChunksApiMethod.invoke(null);
            Object manager = chunksApi.getClass().getMethod("getManager").invoke(chunksApi);
            Object chunkDimPos = chunkDimPosConstructor.newInstance(dimension, chunkPos.x, chunkPos.z);
            Object claimedChunk = getClaimedChunk.invoke(manager, chunkDimPos);
            if (claimedChunk == null) {
                return false;
            }

            Object teamData = claimedChunkGetTeamData.invoke(claimedChunk);
            Object owner = chunkTeamDataGetTeam.invoke(teamData);
            if (!(boolean) teamIsValid.invoke(owner)) {
                return false;
            }

            if (ServerClaimSpawnConfig.INSTANCE.requireServerTeamType.get() && !(boolean) teamIsServerTeam.invoke(owner)) {
                return false;
            }

            UUID ownerId = (UUID) teamGetId.invoke(owner);
            return serverTeamId.equals(ownerId);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("[ftb] Failed to check FTB claim at {} {}", dimension.location(), chunkPos, e);
            return false;
        }
    }

    public static boolean isFtbPlayerTeamClaim(ResourceKey<Level> dimension, ChunkPos chunkPos) {
        if (!initialize() || !ServerClaimSpawnConfig.INSTANCE.enableFtbPlayerClaims.get()) {
            return false;
        }

        try {
            Object chunksApi = ftbChunksApiMethod.invoke(null);
            Object manager = chunksApi.getClass().getMethod("getManager").invoke(chunksApi);
            Object chunkDimPos = chunkDimPosConstructor.newInstance(dimension, chunkPos.x, chunkPos.z);
            Object claimedChunk = getClaimedChunk.invoke(manager, chunkDimPos);
            if (claimedChunk == null) {
                return false;
            }

            Object teamData = claimedChunkGetTeamData.invoke(claimedChunk);
            Object owner = chunkTeamDataGetTeam.invoke(teamData);
            if (!(boolean) teamIsValid.invoke(owner)) {
                return false;
            }

            UUID ownerId = (UUID) teamGetId.invoke(owner);
            UUID serverTeamId = cachedServerTeamId;
            if (serverTeamId != null && serverTeamId.equals(ownerId)) {
                return false;
            }

            return true;
        } catch (ReflectiveOperationException e) {
            LOGGER.error("[ftb] Failed to check FTB player claim at {} {}", dimension.location(), chunkPos, e);
            return false;
        }
    }

    private static boolean initialize() {
        if (ftbTeamsApiMethod != null && ftbChunksApiMethod != null) {
            return true;
        }
        if (!ModList.get().isLoaded("ftbteams") || !ModList.get().isLoaded("ftbchunks")) {
            return false;
        }

        try {
            Class<?> ftbTeamsApiClass = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI");
            Class<?> teamClass = Class.forName("dev.ftb.mods.ftbteams.api.Team");
            Class<?> teamManagerClass = Class.forName("dev.ftb.mods.ftbteams.api.TeamManager");
            Class<?> teamPropertiesClass = Class.forName("dev.ftb.mods.ftbteams.api.property.TeamProperties");

            ftbTeamsApiMethod = ftbTeamsApiClass.getMethod("api");
            Object teamsApi = ftbTeamsApiMethod.invoke(null);
            getTeamManager = teamsApi.getClass().getMethod("getManager");
            getTeamByName = teamManagerClass.getMethod("getTeamByName", String.class);
            getTeams = teamManagerClass.getMethod("getTeams");
            teamGetId = teamClass.getMethod("getId");
            teamIsServerTeam = teamClass.getMethod("isServerTeam");
            teamIsValid = teamClass.getMethod("isValid");
            teamGetShortName = teamClass.getMethod("getShortName");
            teamGetProperty = teamClass.getMethod("getProperty", Class.forName("dev.ftb.mods.ftbteams.api.property.TeamProperty"));
            displayNameProperty = teamPropertiesClass.getField("DISPLAY_NAME").get(null);

            Class<?> ftbChunksApiClass = Class.forName("dev.ftb.mods.ftbchunks.api.FTBChunksAPI");
            ftbChunksApiMethod = ftbChunksApiClass.getMethod("api");
            Class<?> claimedChunkManagerClass = Class.forName("dev.ftb.mods.ftbchunks.api.ClaimedChunkManager");
            Class<?> claimedChunkClass = Class.forName("dev.ftb.mods.ftbchunks.api.ClaimedChunk");
            Class<?> chunkTeamDataClass = Class.forName("dev.ftb.mods.ftbchunks.api.ChunkTeamData");

            getClaimedChunk = claimedChunkManagerClass.getMethod("getChunk", Class.forName("dev.ftb.mods.ftblibrary.math.ChunkDimPos"));
            claimedChunkGetTeamData = claimedChunkClass.getMethod("getTeamData");
            chunkTeamDataGetTeam = chunkTeamDataClass.getMethod("getTeam");
            chunkDimPosConstructor = Class.forName("dev.ftb.mods.ftblibrary.math.ChunkDimPos")
                    .getConstructor(ResourceKey.class, int.class, int.class);

            return true;
        } catch (ReflectiveOperationException e) {
            LOGGER.error("Failed to initialize FTB reflection bindings", e);
            return false;
        }
    }

    private static Optional<UUID> resolveTeam(String configuredName, boolean requireServerTeam) {
        try {
            Object teamsApi = ftbTeamsApiMethod.invoke(null);
            Object manager = getTeamManager.invoke(teamsApi);

            Object byShortName = getTeamByName.invoke(manager, configuredName);
            if (byShortName instanceof Optional<?> optional && optional.isPresent()) {
                Object team = optional.get();
                if (matchesTeam(team, configuredName, requireServerTeam)) {
                    return Optional.of((UUID) teamGetId.invoke(team));
                }
            }

            String lower = configuredName.toLowerCase(Locale.ROOT);
            for (Object team : (Collection<?>) getTeams.invoke(manager)) {
                if (!(boolean) teamIsValid.invoke(team)) {
                    continue;
                }
                if (matchesTeam(team, lower, requireServerTeam)) {
                    return Optional.of((UUID) teamGetId.invoke(team));
                }
            }
        } catch (ReflectiveOperationException e) {
            LOGGER.error("[ftb] Failed to resolve server team '{}'", configuredName, e);
        }

        return Optional.empty();
    }

    private static boolean matchesTeam(Object team, String configuredName, boolean requireServerTeam) throws ReflectiveOperationException {
        if (requireServerTeam && !(boolean) teamIsServerTeam.invoke(team)) {
            return false;
        }

        String lowerConfigured = configuredName.toLowerCase(Locale.ROOT);
        String displayName = (String) teamGetProperty.invoke(team, displayNameProperty);
        if (displayName != null && displayName.equalsIgnoreCase(configuredName)) {
            return true;
        }

        String shortName = (String) teamGetShortName.invoke(team);
        if (shortName != null && shortName.toLowerCase(Locale.ROOT).startsWith(lowerConfigured)) {
            return true;
        }

        return shortName != null && shortName.equalsIgnoreCase(configuredName);
    }
}
