package com.serverclaimspawn.spawn;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HostileRemovalHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(HostileRemovalHandler.class);
    private int ticksUntilCleanup;

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!ServerClaimSpawnConfig.INSTANCE.removeExistingHostileMobs.get()) {
            return;
        }

        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (!HostileMobHelper.shouldRemoveHostile(entity, serverLevel)) {
            return;
        }

        event.setCanceled(true);

        if (ServerClaimSpawnConfig.INSTANCE.logBlockedSpawns.get()) {
            LOGGER.info("Removed hostile mob on join at {} in {}",
                    entity.chunkPosition(),
                    serverLevel.dimension().location());
        }
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (!ServerClaimSpawnConfig.INSTANCE.removeExistingHostileMobs.get()) {
            return;
        }

        int intervalSeconds = ServerClaimSpawnConfig.INSTANCE.cleanupIntervalSeconds.get();
        if (intervalSeconds <= 0) {
            return;
        }

        if (ticksUntilCleanup > 0) {
            ticksUntilCleanup--;
            return;
        }

        ticksUntilCleanup = intervalSeconds * 20;
        cleanupLoadedHostiles(event.getServer());
    }

    private static void cleanupLoadedHostiles(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            AABB worldBounds = new AABB(
                    level.getWorldBorder().getMinX(), level.getMinBuildHeight(), level.getWorldBorder().getMinZ(),
                    level.getWorldBorder().getMaxX(), level.getMaxBuildHeight(), level.getWorldBorder().getMaxZ()
            );

            List<LivingEntity> toRemove = new ArrayList<>();
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, worldBounds, HostileMobHelper::isHostileMob)) {
                if (HostileMobHelper.shouldRemoveHostile(entity, level)) {
                    toRemove.add(entity);
                }
            }

            for (LivingEntity entity : toRemove) {
                entity.discard();

                if (ServerClaimSpawnConfig.INSTANCE.logBlockedSpawns.get()) {
                    LOGGER.info("Removed existing hostile mob at {} in {}",
                            entity.chunkPosition(),
                            level.dimension().location());
                }
            }
        }
    }
}
