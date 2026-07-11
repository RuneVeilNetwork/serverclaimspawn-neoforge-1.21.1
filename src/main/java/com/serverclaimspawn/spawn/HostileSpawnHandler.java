package com.serverclaimspawn.spawn;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import com.serverclaimspawn.zone.SpawnZoneChecker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HostileSpawnHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(HostileSpawnHandler.class);

    @SubscribeEvent
    public void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!ServerClaimSpawnConfig.INSTANCE.enabled.get()) {
            return;
        }

        var entity = event.getEntity();
        if (!(entity instanceof Enemy)) {
            return;
        }

        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        MinecraftServer server = serverLevel.getServer();
        ChunkPos chunkPos = entity.chunkPosition();
        var spawnType = event.getSpawnType();

        if (SpawnZoneChecker.isNoHostileSpawnZone(server, serverLevel.dimension(), chunkPos)) {
            if (SpawnTypePolicy.shouldBlockServerClaimSpawn(spawnType)) {
                cancelSpawn(event, chunkPos, serverLevel, "server claim");
            }
            return;
        }

        if (SpawnZoneChecker.isPlayerClaimNoHostileSpawnZone(server, serverLevel.dimension(), chunkPos)) {
            if (SpawnTypePolicy.shouldBlockPlayerClaimSpawn(spawnType)) {
                cancelSpawn(event, chunkPos, serverLevel, "player claim");
            }
        }
    }

    private static void cancelSpawn(FinalizeSpawnEvent event, ChunkPos chunkPos, ServerLevel serverLevel, String zoneType) {
        event.setSpawnCancelled(true);

        if (ServerClaimSpawnConfig.INSTANCE.logBlockedSpawns.get()) {
            LOGGER.info("Blocked hostile spawn ({}) at {} in {} (spawnType={})",
                    zoneType,
                    chunkPos,
                    serverLevel.dimension().location(),
                    event.getSpawnType());
        }
    }
}
