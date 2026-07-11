package com.serverclaimspawn.spawn;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import com.serverclaimspawn.zone.SpawnZoneChecker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ChunkPos;

public final class HostileMobHelper {
    private HostileMobHelper() {
    }

    public static boolean isHostileMob(Entity entity) {
        return entity instanceof Enemy;
    }

    public static boolean shouldRemoveHostile(Entity entity, ServerLevel level) {
        if (!ServerClaimSpawnConfig.INSTANCE.enabled.get()) {
            return false;
        }
        if (!ServerClaimSpawnConfig.INSTANCE.removeExistingHostileMobs.get()) {
            return false;
        }
        if (!isHostileMob(entity) || entity.isRemoved()) {
            return false;
        }

        ChunkPos chunkPos = entity.chunkPosition();
        return SpawnZoneChecker.isNoHostileSpawnZone(level.getServer(), level.dimension(), chunkPos);
    }
}
