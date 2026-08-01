package com.serverclaimspawn.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.serverclaimspawn.integration.OpacPvpIntegration;
import com.serverclaimspawn.rules.ServerClaimRules;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.io.IOException;

public final class SafeSpawnCommands {
    private SafeSpawnCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("safespawn")
                .requires(PermissionChecker::hasAny)
                .then(Commands.literal("status")
                        .requires(source -> PermissionChecker.has(source, PermissionChecker.STATUS))
                        .executes(context -> status(context.getSource(), ServerClaimRules.MAIN))
                        .then(Commands.literal("subclaim")
                                .requires(source -> PermissionChecker.has(source, PermissionChecker.SUBCLAIM))
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(context -> status(context.getSource(), StringArgumentType.getString(context, "id"))))))
                .then(toggle("mobspawn", true, PermissionChecker.MOB_SPAWN))
                .then(toggle("protection", false, PermissionChecker.PROTECTION))
                .then(pvpBranch()));
        dispatcher.register(pvpBranch());
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> pvpBranch() {
        return Commands.literal("pvp")
                .requires(source -> PermissionChecker.has(source, PermissionChecker.PVP))
                .then(Commands.literal("on")
                        .executes(context -> setPvp(context.getSource(), ServerClaimRules.MAIN, true))
                        .then(pvpSubclaim(true)))
                .then(Commands.literal("off")
                        .executes(context -> setPvp(context.getSource(), ServerClaimRules.MAIN, false))
                        .then(pvpSubclaim(false)))
                .then(Commands.literal("status")
                        .executes(context -> pvpStatus(context.getSource(), ServerClaimRules.MAIN))
                        .then(Commands.literal("subclaim")
                                .requires(source -> PermissionChecker.has(source, PermissionChecker.SUBCLAIM))
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(context -> pvpStatus(context.getSource(), StringArgumentType.getString(context, "id"))))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> pvpSubclaim(boolean enabled) {
        return Commands.literal("subclaim")
                .requires(source -> PermissionChecker.has(source, PermissionChecker.SUBCLAIM))
                .then(Commands.argument("id", StringArgumentType.word())
                        .executes(context -> setPvp(context.getSource(), StringArgumentType.getString(context, "id"), enabled)));
    }

    private static int setPvp(CommandSourceStack source, String id, boolean enabled) {
        OpacPvpIntegration.Result previous = OpacPvpIntegration.getPvpAllowed(source.getServer(), id);
        if (!previous.success()) {
            source.sendFailure(Component.literal(previous.error()));
            return 0;
        }
        OpacPvpIntegration.Result opac = OpacPvpIntegration.setPvpAllowed(source.getServer(), id, enabled);
        if (!opac.success()) {
            source.sendFailure(Component.literal(opac.error()));
            return 0;
        }
        try {
            ServerClaimRules.setPlayerProtectionEnabled(source.getServer(), id, !enabled);
        } catch (IOException e) {
            OpacPvpIntegration.setPvpAllowed(source.getServer(), id, previous.pvpAllowed());
            source.sendFailure(Component.literal("Could not save Safe Spawn rules: " + e.getMessage()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("PvP is now " + (enabled ? "ON" : "OFF") + " for " + label(id)
                + ". OPAC and Safe Spawn were both updated."), true);
        return 1;
    }

    private static int pvpStatus(CommandSourceStack source, String id) {
        OpacPvpIntegration.Result opac = OpacPvpIntegration.getPvpAllowed(source.getServer(), id);
        if (!opac.success()) {
            source.sendFailure(Component.literal(opac.error()));
            return 0;
        }
        boolean safeSpawnProtection = ServerClaimRules.isPlayerProtectionEnabled(source.getServer(), id);
        boolean fullyEnabled = opac.pvpAllowed() && !safeSpawnProtection;
        source.sendSuccess(() -> Component.literal("PvP for " + label(id) + ": " + (fullyEnabled ? "ON" : "OFF")
                + " (OPAC allows PvP: " + yesNo(opac.pvpAllowed())
                + ", Safe Spawn protection: " + (safeSpawnProtection ? "ON" : "OFF") + ")."), false);
        return 1;
    }

    private static String yesNo(boolean value) {
        return value ? "YES" : "NO";
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> toggle(String name, boolean mobSpawn, String permission) {
        return Commands.literal(name)
                .requires(source -> PermissionChecker.has(source, permission))
                .then(value("on", true, mobSpawn))
                .then(value("off", false, mobSpawn));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> value(String literal, boolean enabled, boolean mobSpawn) {
        return Commands.literal(literal)
                .executes(context -> set(context.getSource(), ServerClaimRules.MAIN, enabled, mobSpawn))
                .then(Commands.literal("subclaim")
                        .requires(source -> PermissionChecker.has(source, PermissionChecker.SUBCLAIM))
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(context -> set(context.getSource(), StringArgumentType.getString(context, "id"), enabled, mobSpawn))));
    }

    private static int set(CommandSourceStack source, String id, boolean enabled, boolean mobSpawn) {
        try {
            if (mobSpawn) ServerClaimRules.setMobSpawnAllowed(source.getServer(), id, enabled);
            else ServerClaimRules.setPlayerProtectionEnabled(source.getServer(), id, enabled);
            String feature = mobSpawn ? "Mob spawning" : "Damage/hunger/temperature protection";
            source.sendSuccess(() -> Component.literal(feature + " is now " + (enabled ? "ON" : "OFF") + " for " + label(id) + "."), true);
            return 1;
        } catch (IOException e) {
            source.sendFailure(Component.literal("Could not save Safe Spawn rules: " + e.getMessage()));
            return 0;
        }
    }

    private static int status(CommandSourceStack source, String id) {
        boolean mobs = ServerClaimRules.isMobSpawnAllowed(source.getServer(), id);
        boolean protection = ServerClaimRules.isPlayerProtectionEnabled(source.getServer(), id);
        source.sendSuccess(() -> Component.literal("Safe Spawn " + label(id) + ": mob spawning "
                + (mobs ? "ON" : "OFF") + ", damage/hunger/temperature protection " + (protection ? "ON" : "OFF") + "."), false);
        return 1;
    }

    private static String label(String id) {
        return ServerClaimRules.MAIN.equalsIgnoreCase(id) ? "main server claims" : "OPAC subclaim '" + id + "'";
    }
}
