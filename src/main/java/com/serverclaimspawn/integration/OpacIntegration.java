package com.serverclaimspawn.integration;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class OpacIntegration {
    private static final Logger LOGGER = LoggerFactory.getLogger(OpacIntegration.class);
    private static final String MOD_ID = "openpartiesandclaims";

    @Nullable
    private static Method getOpenPacServerApi;
    @Nullable
    private static Method getServerClaimsManager;
    @Nullable
    private static Method getClaimAtChunk;
    @Nullable
    private static Method getClaimPlayerId;
    @Nullable
    private static Method getClaimSubConfigIndex;
    @Nullable
    private static Method getPlayerConfigs;
    @Nullable
    private static Method getServerClaimConfig;
    @Nullable
    private static Method getEffectiveSubConfig;
    @Nullable
    private static Method getSubId;
    @Nullable
    private static UUID serverClaimUuid;

    private OpacIntegration() {
    }

    public static boolean isAvailable() {
        return ModList.get().isLoaded(MOD_ID) && getOpenPacServerApi != null;
    }

    public static void logAvailability() {
        if (initialize()) {
            LOGGER.info("[{}] Open Parties and Claims integration enabled.", MOD_ID);
        } else if (ModList.get().isLoaded(MOD_ID)) {
            LOGGER.error("[{}] Open Parties and Claims is loaded but API reflection failed.", MOD_ID);
        } else {
            LOGGER.warn("[{}] Open Parties and Claims not found; OPAC server claim checks disabled.", MOD_ID);
        }
    }

    public static boolean isOpacServerClaim(MinecraftServer server, ResourceLocation dimension, ChunkPos chunkPos) {
        if (!initialize() || !ServerClaimSpawnConfig.INSTANCE.enableOpacServerClaims.get()) {
            return false;
        }

        try {
            Object api = getOpenPacServerApi.invoke(null, server);
            Object claimsManager = getServerClaimsManager.invoke(api);
            Object claim = getClaimAtChunk.invoke(claimsManager, dimension, chunkPos.x, chunkPos.z);
            if (claim == null || serverClaimUuid == null) {
                return false;
            }

            UUID ownerId = (UUID) getClaimPlayerId.invoke(claim);
            if (!serverClaimUuid.equals(ownerId)) {
                return false;
            }

            List<? extends String> allowlist = ServerClaimSpawnConfig.INSTANCE.opacSubConfigAllowlist.get();
            if (allowlist == null || allowlist.isEmpty()) {
                return true;
            }

            Set<String> allowed = new HashSet<>();
            for (String id : allowlist) {
                if (id != null && !id.isBlank()) {
                    allowed.add(id.trim().toLowerCase(Locale.ROOT));
                }
            }
            if (allowed.isEmpty()) {
                return true;
            }

            int subConfigIndex = (int) getClaimSubConfigIndex.invoke(claim);
            String subId = resolveSubConfigId(server, subConfigIndex);
            return subId != null && allowed.contains(subId.toLowerCase(Locale.ROOT));
        } catch (ReflectiveOperationException e) {
            LOGGER.error("Failed to check OPAC server claim at {} {}", dimension, chunkPos, e);
            return false;
        }
    }

    public static Optional<String> getOpacServerClaimSubConfigId(MinecraftServer server, ResourceLocation dimension, ChunkPos chunkPos) {
        if (!initialize() || !ServerClaimSpawnConfig.INSTANCE.enableOpacServerClaims.get()) {
            return Optional.empty();
        }

        try {
            Object api = getOpenPacServerApi.invoke(null, server);
            Object claimsManager = getServerClaimsManager.invoke(api);
            Object claim = getClaimAtChunk.invoke(claimsManager, dimension, chunkPos.x, chunkPos.z);
            if (claim == null || serverClaimUuid == null) {
                return Optional.empty();
            }
            UUID ownerId = (UUID) getClaimPlayerId.invoke(claim);
            if (!serverClaimUuid.equals(ownerId)) {
                return Optional.empty();
            }

            int subConfigIndex = (int) getClaimSubConfigIndex.invoke(claim);
            String subId = resolveSubConfigId(server, subConfigIndex);
            if (subId == null) subId = "main";

            List<? extends String> allowlist = ServerClaimSpawnConfig.INSTANCE.opacSubConfigAllowlist.get();
            if (allowlist != null && !allowlist.isEmpty()) {
                boolean matched = false;
                for (String allowed : allowlist) {
                    if (allowed != null && allowed.trim().equalsIgnoreCase(subId)) {
                        matched = true;
                        break;
                    }
                }
                if (!matched) return Optional.empty();
            }
            return Optional.of(subId.toLowerCase(Locale.ROOT));
        } catch (ReflectiveOperationException e) {
            LOGGER.error("Failed to resolve OPAC server subclaim at {} {}", dimension, chunkPos, e);
            return Optional.empty();
        }
    }
    public static boolean isOpacPlayerClaim(MinecraftServer server, ResourceLocation dimension, ChunkPos chunkPos) {
        if (!initialize() || !ServerClaimSpawnConfig.INSTANCE.enableOpacPlayerClaims.get()) {
            return false;
        }

        try {
            Object api = getOpenPacServerApi.invoke(null, server);
            Object claimsManager = getServerClaimsManager.invoke(api);
            Object claim = getClaimAtChunk.invoke(claimsManager, dimension, chunkPos.x, chunkPos.z);
            if (claim == null || serverClaimUuid == null) {
                return false;
            }

            UUID ownerId = (UUID) getClaimPlayerId.invoke(claim);
            return !serverClaimUuid.equals(ownerId);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("Failed to check OPAC player claim at {} {}", dimension, chunkPos, e);
            return false;
        }
    }

    private static boolean initialize() {
        if (getOpenPacServerApi != null) {
            return true;
        }
        if (!ModList.get().isLoaded(MOD_ID)) {
            return false;
        }

        try {
            Class<?> openPacServerApiClass = Class.forName("xaero.pac.common.server.api.OpenPACServerAPI");
            Class<?> playerConfigClass = Class.forName("xaero.pac.common.server.player.config.PlayerConfig");

            getOpenPacServerApi = openPacServerApiClass.getMethod("get", MinecraftServer.class);
            getServerClaimsManager = openPacServerApiClass.getMethod("getServerClaimsManager");
            getPlayerConfigs = openPacServerApiClass.getMethod("getPlayerConfigs");

            Class<?> claimsManagerClass = Class.forName("xaero.pac.common.server.claims.api.IServerClaimsManagerAPI");
            getClaimAtChunk = claimsManagerClass.getMethod("get", ResourceLocation.class, int.class, int.class);

            Class<?> claimClass = Class.forName("xaero.pac.common.claims.player.api.IPlayerChunkClaimAPI");
            getClaimPlayerId = claimClass.getMethod("getPlayerId");
            getClaimSubConfigIndex = claimClass.getMethod("getSubConfigIndex");

            Class<?> configManagerClass = Class.forName("xaero.pac.common.server.player.config.api.IPlayerConfigManagerAPI");
            getServerClaimConfig = configManagerClass.getMethod("getServerClaimConfig");

            Class<?> playerConfigApiClass = Class.forName("xaero.pac.common.server.player.config.api.IPlayerConfigAPI");
            getEffectiveSubConfig = playerConfigApiClass.getMethod("getEffectiveSubConfig", int.class);
            getSubId = playerConfigApiClass.getMethod("getSubId");

            serverClaimUuid = (UUID) playerConfigClass.getField("SERVER_CLAIM_UUID").get(null);
            return true;
        } catch (ReflectiveOperationException e) {
            LOGGER.error("Failed to initialize OPAC reflection bindings", e);
            return false;
        }
    }

    @Nullable
    private static String resolveSubConfigId(MinecraftServer server, int subConfigIndex) throws ReflectiveOperationException {
        if (subConfigIndex < 0) {
            return "main";
        }

        Object api = getOpenPacServerApi.invoke(null, server);
        Object configManager = getPlayerConfigs.invoke(api);
        Object serverConfig = getServerClaimConfig.invoke(configManager);
        Object subConfig = getEffectiveSubConfig.invoke(serverConfig, subConfigIndex);
        String subId = (String) getSubId.invoke(subConfig);
        return subId == null ? "main" : subId;
    }
}
