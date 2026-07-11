package com.serverclaimspawn.zone;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import com.serverclaimspawn.integration.FtbIntegration;
import com.serverclaimspawn.integration.OpacIntegration;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public final class SpawnZoneChecker {
    private SpawnZoneChecker() {
    }

    /** Server/admin protected zones (OPAC server claims and configured FTB server team). */
    public static boolean isNoHostileSpawnZone(MinecraftServer server, ResourceKey<Level> dimension, ChunkPos chunkPos) {
        if (OpacIntegration.isOpacServerClaim(server, dimension.location(), chunkPos)) {
            return true;
        }

        return FtbIntegration.isFtbServerTeamClaim(dimension, chunkPos);
    }

    /** Player-owned protected zones (OPAC player/party claims and non-server FTB team claims). */
    public static boolean isPlayerClaimNoHostileSpawnZone(MinecraftServer server, ResourceKey<Level> dimension, ChunkPos chunkPos) {
        if (!ServerClaimSpawnConfig.INSTANCE.enablePlayerClaimSpawnBlocking.get()) {
            return false;
        }

        if (OpacIntegration.isOpacPlayerClaim(server, dimension.location(), chunkPos)) {
            return true;
        }

        return FtbIntegration.isFtbPlayerTeamClaim(dimension, chunkPos);
    }
}
