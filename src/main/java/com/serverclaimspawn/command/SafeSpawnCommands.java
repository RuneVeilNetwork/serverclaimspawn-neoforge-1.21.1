package com.serverclaimspawn.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.serverclaimspawn.rules.ServerClaimRules;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.io.IOException;

public final class SafeSpawnCommands {
    private SafeSpawnCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("safespawn")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status")
                        .executes(context -> status(context.getSource(), ServerClaimRules.MAIN))
                        .then(Commands.literal("subclaim")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(context -> status(context.getSource(), StringArgumentType.getString(context, "id"))))))
                .then(toggle("mobspawn", true))
                .then(toggle("protection", false)));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> toggle(String name, boolean mobSpawn) {
        return Commands.literal(name)
                .then(value("on", true, mobSpawn))
                .then(value("off", false, mobSpawn));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> value(String literal, boolean enabled, boolean mobSpawn) {
        return Commands.literal(literal)
                .executes(context -> set(context.getSource(), ServerClaimRules.MAIN, enabled, mobSpawn))
                .then(Commands.literal("subclaim")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(context -> set(context.getSource(), StringArgumentType.getString(context, "id"), enabled, mobSpawn))));
    }

    private static int set(CommandSourceStack source, String id, boolean enabled, boolean mobSpawn) {
        try {
            if (mobSpawn) {
                ServerClaimRules.setMobSpawnAllowed(source.getServer(), id, enabled);
            } else {
                ServerClaimRules.setPlayerProtectionEnabled(source.getServer(), id, enabled);
            }
            String feature = mobSpawn ? "Mob spawning" : "Damage/hunger protection";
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
                + (mobs ? "ON" : "OFF") + ", damage/hunger protection " + (protection ? "ON" : "OFF") + "."), false);
        return 1;
    }

    private static String label(String id) {
        return ServerClaimRules.MAIN.equalsIgnoreCase(id) ? "main server claims" : "OPAC subclaim '" + id + "'";
    }
}
