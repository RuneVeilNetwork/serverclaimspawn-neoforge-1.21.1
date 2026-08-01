package com.serverclaimspawn.integration;

import net.minecraft.server.MinecraftServer;

import java.lang.reflect.Method;

public final class OpacPvpIntegration {
    private static final String MAIN = "main";
    private static final String API_CLASS = "xaero.pac.common.server.api.OpenPACServerAPI";
    private static final String MANAGER_API = "xaero.pac.common.server.player.config.api.IPlayerConfigManagerAPI";
    private static final String CONFIG_API = "xaero.pac.common.server.player.config.api.IPlayerConfigAPI";
    private static final String OPTION_API = "xaero.pac.common.server.player.config.api.IPlayerConfigOptionSpecAPI";
    private static final String OPTIONS_CLASS = "xaero.pac.common.server.player.config.api.PlayerConfigOptions";
    private static final String PVP_PROTECTION_OPTION = "PROTECT_CLAIMED_CHUNKS_PLAYERS_FROM_PLAYERS";

    private OpacPvpIntegration() {}

    public static Result setPvpAllowed(MinecraftServer server, String subclaimId, boolean allowed) {
        try {
            Bindings bindings = bindings(server, subclaimId);
            Object result = bindings.tryToSet.invoke(bindings.config, bindings.option, !allowed);
            String resultName = String.valueOf(result);
            if (!"SUCCESS".equals(resultName) && !"DEFAULTED".equals(resultName)) {
                return Result.failure("OPAC rejected the PvP setting: " + resultName);
            }
            return Result.success(allowed);
        } catch (ClassNotFoundException e) {
            return Result.failure("Open Parties and Claims is not installed.");
        } catch (IllegalArgumentException e) {
            return Result.failure(e.getMessage());
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return Result.failure("Could not update the OPAC PvP setting: " + e.getClass().getSimpleName());
        }
    }

    public static Result getPvpAllowed(MinecraftServer server, String subclaimId) {
        try {
            Bindings bindings = bindings(server, subclaimId);
            Object protectedFromPlayers = bindings.getFromEffectiveConfig.invoke(bindings.config, bindings.option);
            if (!(protectedFromPlayers instanceof Boolean value)) {
                return Result.failure("OPAC returned an invalid PvP setting.");
            }
            return Result.success(!value);
        } catch (ClassNotFoundException e) {
            return Result.failure("Open Parties and Claims is not installed.");
        } catch (IllegalArgumentException e) {
            return Result.failure(e.getMessage());
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return Result.failure("Could not read the OPAC PvP setting: " + e.getClass().getSimpleName());
        }
    }

    private static Bindings bindings(MinecraftServer server, String subclaimId) throws ReflectiveOperationException {
        Class<?> apiClass = Class.forName(API_CLASS);
        Class<?> managerApi = Class.forName(MANAGER_API);
        Class<?> configApi = Class.forName(CONFIG_API);
        Class<?> optionApi = Class.forName(OPTION_API);
        Class<?> optionsClass = Class.forName(OPTIONS_CLASS);

        Object api = apiClass.getMethod("get", MinecraftServer.class).invoke(null, server);
        Object manager = apiClass.getMethod("getPlayerConfigs").invoke(api);
        Object mainConfig = managerApi.getMethod("getServerClaimConfig").invoke(manager);
        String id = normalize(subclaimId);
        Object config = mainConfig;
        if (!MAIN.equals(id)) {
            boolean exists = (boolean) configApi.getMethod("subConfigExists", String.class).invoke(mainConfig, id);
            if (!exists) throw new IllegalArgumentException("OPAC server subclaim '" + id + "' does not exist.");
            config = configApi.getMethod("getEffectiveSubConfig", String.class).invoke(mainConfig, id);
        }

        Object option = optionsClass.getField(PVP_PROTECTION_OPTION).get(null);
        Method tryToSet = configApi.getMethod("tryToSet", optionApi, Comparable.class);
        Method getFromEffectiveConfig = configApi.getMethod("getFromEffectiveConfig", optionApi);
        return new Bindings(config, option, tryToSet, getFromEffectiveConfig);
    }

    private static String normalize(String id) {
        return id == null || id.isBlank() || MAIN.equalsIgnoreCase(id.trim())
                ? MAIN : id.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private record Bindings(Object config, Object option, Method tryToSet, Method getFromEffectiveConfig) {}

    public record Result(boolean success, boolean pvpAllowed, String error) {
        private static Result success(boolean pvpAllowed) {
            return new Result(true, pvpAllowed, "");
        }

        private static Result failure(String error) {
            return new Result(false, false, error);
        }
    }
}
