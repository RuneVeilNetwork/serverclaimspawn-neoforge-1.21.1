package com.serverclaimspawn.player;

import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import com.serverclaimspawn.integration.LegendarySurvivalOverhaulIntegration;
import com.serverclaimspawn.zone.SpawnZoneChecker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class ServerClaimPlayerProtectionHandler {
    @SubscribeEvent
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && isProtected(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!isProtected(player)) {
            return;
        }

        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0F);
        LegendarySurvivalOverhaulIntegration.keepTemperatureNeutral(player);
    }

    private static boolean isProtected(Player player) {
        if (!ServerClaimSpawnConfig.INSTANCE.enabled.get()) {
            return false;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        return SpawnZoneChecker.isPlayerProtectionZone(
                serverLevel.getServer(),
                serverLevel.dimension(),
                player.chunkPosition()
        );
    }
}
