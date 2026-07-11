package com.serverclaimspawn.zone;

import com.serverclaimspawn.integration.FtbIntegration;
import com.serverclaimspawn.integration.OpacIntegration;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public final class SpawnZoneChecker {
    private SpawnZoneChecker() {
    }

    public static boolean isNoHostileSpawnZone(MinecraftServer server, ResourceKey<Level> dimension, ChunkPos chunkPos) {
        if (OpacIntegration.isOpacServerClaim(server, dimension.location(), chunkPos)) {
            return true;
        }

        return FtbIntegration.isFtbServerTeamClaim(dimension, chunkPos);
    }
}
