package com.serverclaimspawn.spawn;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import net.minecraft.world.entity.MobSpawnType;

import java.util.List;
import java.util.Locale;

public final class SpawnTypePolicy {
    private SpawnTypePolicy() {
    }

    public static boolean shouldBlockServerClaimSpawn(MobSpawnType spawnType) {
        return shouldBlockSpawn(
                spawnType,
                ServerClaimSpawnConfig.INSTANCE.blockNaturalHostileSpawn.get(),
                ServerClaimSpawnConfig.INSTANCE.blockSpawnerHostileSpawn.get()
        );
    }

    public static boolean shouldBlockPlayerClaimSpawn(MobSpawnType spawnType) {
        if (isAllowedSpawnType(spawnType, ServerClaimSpawnConfig.INSTANCE.allowedSpawnTypesInPlayerClaims.get())) {
            return false;
        }

        return shouldBlockSpawn(
                spawnType,
                ServerClaimSpawnConfig.INSTANCE.blockNaturalHostileSpawnInPlayerClaims.get(),
                ServerClaimSpawnConfig.INSTANCE.blockSpawnerHostileSpawnInPlayerClaims.get()
        );
    }

    private static boolean shouldBlockSpawn(MobSpawnType spawnType, boolean blockNatural, boolean blockSpawner) {
        if (spawnType == null) {
            return blockNatural;
        }

        if (spawnType == MobSpawnType.SPAWNER) {
            return blockSpawner;
        }

        if (isNaturalLike(spawnType)) {
            return blockNatural;
        }

        return false;
    }

    private static boolean isNaturalLike(MobSpawnType spawnType) {
        return spawnType == MobSpawnType.NATURAL
                || spawnType == MobSpawnType.PATROL
                || spawnType == MobSpawnType.REINFORCEMENT
                || spawnType == MobSpawnType.STRUCTURE
                || spawnType == MobSpawnType.JOCKEY
                || spawnType == MobSpawnType.CHUNK_GENERATION
                || spawnType == MobSpawnType.EVENT;
    }

    private static boolean isAllowedSpawnType(MobSpawnType spawnType, List<? extends String> allowedTypes) {
        if (spawnType == null || allowedTypes == null || allowedTypes.isEmpty()) {
            return false;
        }

        String spawnTypeName = spawnType.name().toLowerCase(Locale.ROOT);
        for (String entry : allowedTypes) {
            if (entry != null && entry.trim().equalsIgnoreCase(spawnTypeName)) {
                return true;
            }
        }

        return false;
    }
}
