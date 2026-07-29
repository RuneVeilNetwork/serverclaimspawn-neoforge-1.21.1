package com.serverclaimspawn.zone;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import com.serverclaimspawn.integration.FtbIntegration;
import com.serverclaimspawn.integration.OpacIntegration;
import com.serverclaimspawn.rules.ServerClaimRules;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.Optional;

public final class SpawnZoneChecker {
    private SpawnZoneChecker() {}

    public static boolean isNoHostileSpawnZone(MinecraftServer server, ResourceKey<Level> dimension, ChunkPos chunkPos) {
        return shouldBlockHostileSpawns(server, dimension, chunkPos);
    }

    public static boolean shouldBlockHostileSpawns(MinecraftServer server, ResourceKey<Level> dimension, ChunkPos chunkPos) {
        Optional<String> opacId = OpacIntegration.getOpacServerClaimSubConfigId(server, dimension.location(), chunkPos);
        if (opacId.isPresent()) {
            return !ServerClaimRules.isMobSpawnAllowed(server, opacId.get());
        }
        return FtbIntegration.isFtbServerTeamClaim(dimension, chunkPos)
                && !ServerClaimRules.isMobSpawnAllowed(server, ServerClaimRules.MAIN);
    }

    public static boolean isPlayerProtectionZone(MinecraftServer server, ResourceKey<Level> dimension, ChunkPos chunkPos) {
        Optional<String> opacId = OpacIntegration.getOpacServerClaimSubConfigId(server, dimension.location(), chunkPos);
        if (opacId.isPresent()) {
            return ServerClaimRules.isPlayerProtectionEnabled(server, opacId.get());
        }
        return FtbIntegration.isFtbServerTeamClaim(dimension, chunkPos)
                && ServerClaimRules.isPlayerProtectionEnabled(server, ServerClaimRules.MAIN);
    }

    public static boolean isPlayerClaimNoHostileSpawnZone(MinecraftServer server, ResourceKey<Level> dimension, ChunkPos chunkPos) {
        if (!ServerClaimSpawnConfig.INSTANCE.enablePlayerClaimSpawnBlocking.get()) return false;
        if (OpacIntegration.isOpacPlayerClaim(server, dimension.location(), chunkPos)) return true;
        return FtbIntegration.isFtbPlayerTeamClaim(dimension, chunkPos);
    }
}
