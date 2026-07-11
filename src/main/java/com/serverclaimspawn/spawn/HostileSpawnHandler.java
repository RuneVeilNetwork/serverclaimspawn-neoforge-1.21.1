package com.serverclaimspawn.spawn;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import com.serverclaimspawn.zone.SpawnZoneChecker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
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

        if (!shouldBlockSpawnType(event.getSpawnType())) {
            return;
        }

        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        MinecraftServer server = serverLevel.getServer();
        ChunkPos chunkPos = entity.chunkPosition();

        if (!SpawnZoneChecker.isNoHostileSpawnZone(server, serverLevel.dimension(), chunkPos)) {
            return;
        }

        event.setSpawnCancelled(true);

        if (ServerClaimSpawnConfig.INSTANCE.logBlockedSpawns.get()) {
            LOGGER.info("Blocked hostile spawn at {} in {}",
                    chunkPos,
                    serverLevel.dimension().location());
        }
    }

    private static boolean shouldBlockSpawnType(MobSpawnType spawnType) {
        if (spawnType == null) {
            return ServerClaimSpawnConfig.INSTANCE.blockNaturalHostileSpawn.get();
        }

        if (spawnType == MobSpawnType.SPAWNER) {
            return ServerClaimSpawnConfig.INSTANCE.blockSpawnerHostileSpawn.get();
        }

        if (spawnType == MobSpawnType.NATURAL
                || spawnType == MobSpawnType.PATROL
                || spawnType == MobSpawnType.REINFORCEMENT
                || spawnType == MobSpawnType.STRUCTURE
                || spawnType == MobSpawnType.JOCKEY
                || spawnType == MobSpawnType.CHUNK_GENERATION
                || spawnType == MobSpawnType.EVENT) {
            return ServerClaimSpawnConfig.INSTANCE.blockNaturalHostileSpawn.get();
        }

        return false;
    }
}
