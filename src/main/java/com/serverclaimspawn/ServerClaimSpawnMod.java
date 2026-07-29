package com.serverclaimspawn;

import com.serverclaimspawn.command.SafeSpawnCommands;
import com.serverclaimspawn.config.ServerClaimSpawnConfig;
import com.serverclaimspawn.integration.FtbIntegration;
import com.serverclaimspawn.integration.OpacIntegration;
import com.serverclaimspawn.player.ServerClaimPlayerProtectionHandler;
import com.serverclaimspawn.spawn.HostileRemovalHandler;
import com.serverclaimspawn.spawn.HostileSpawnHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ServerClaimSpawnMod.MOD_ID)
public class ServerClaimSpawnMod {
    public static final String MOD_ID = "safespawn";
    private static final Logger LOGGER = LoggerFactory.getLogger(ServerClaimSpawnMod.class);

    public ServerClaimSpawnMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerClaimSpawnConfig.SPEC);

        NeoForge.EVENT_BUS.register(new HostileSpawnHandler());
        NeoForge.EVENT_BUS.register(new HostileRemovalHandler());
        NeoForge.EVENT_BUS.register(new ServerClaimPlayerProtectionHandler());
        NeoForge.EVENT_BUS.register(this);

        modEventBus.addListener(this::onCommonSetup);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            OpacIntegration.logAvailability();
            FtbIntegration.logAvailability();
            LOGGER.info("Safe Spawn loaded (NeoForge 1.21.1, server-side only).");
        });
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        SafeSpawnCommands.register(event.getDispatcher());
    }
    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        FtbIntegration.refreshServerTeam(event.getServer());
    }
}
