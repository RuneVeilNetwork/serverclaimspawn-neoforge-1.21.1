package com.serverclaimspawn.command;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;

public final class PermissionChecker {
    public static final String STATUS = "safespawn.command.status";
    public static final String MOB_SPAWN = "safespawn.command.mobspawn";
    public static final String PROTECTION = "safespawn.command.protection";
    public static final String SUBCLAIM = "safespawn.command.subclaim";
    public static final String PVP = "safespawn.command.pvp";

    private PermissionChecker() {}

    public static boolean has(CommandSourceStack source, String node) {
        if (source.hasPermission(2)) return true;
        if (!(source.getEntity() instanceof ServerPlayer player)) return false;
        try {
            Class<?> providerClass = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object luckPerms = providerClass.getMethod("get").invoke(null);
            Object userManager = luckPerms.getClass().getMethod("getUserManager").invoke(luckPerms);
            Method getUser = userManager.getClass().getMethod("getUser", java.util.UUID.class);
            Object user = getUser.invoke(userManager, player.getUUID());
            if (user == null) return false;
            Object cachedData = user.getClass().getMethod("getCachedData").invoke(user);
            Object permissionData = cachedData.getClass().getMethod("getPermissionData").invoke(cachedData);
            Object result = permissionData.getClass().getMethod("checkPermission", String.class).invoke(permissionData, node);
            return (boolean) result.getClass().getMethod("asBoolean").invoke(result);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return false;
        }
    }

    public static boolean hasAny(CommandSourceStack source) {
        return has(source, STATUS) || has(source, MOB_SPAWN) || has(source, PROTECTION)
                || has(source, SUBCLAIM) || has(source, PVP);
    }
}
