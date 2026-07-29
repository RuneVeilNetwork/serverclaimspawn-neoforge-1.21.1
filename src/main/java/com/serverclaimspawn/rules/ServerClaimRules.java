package com.serverclaimspawn.rules;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Properties;

public final class ServerClaimRules {
    public static final String MAIN = "main";
    private static final String FILE_NAME = "safespawn-rules.properties";
    private static final Properties RULES = new Properties();
    private static Path loadedPath;

    private ServerClaimRules() {}

    public static synchronized boolean isMobSpawnAllowed(MinecraftServer server, String subclaimId) {
        load(server);
        return getBoolean(subclaimId, "mobSpawnAllowed", false);
    }

    public static synchronized boolean isPlayerProtectionEnabled(MinecraftServer server, String subclaimId) {
        load(server);
        return getBoolean(subclaimId, "playerProtection", true);
    }

    public static synchronized void setMobSpawnAllowed(MinecraftServer server, String subclaimId, boolean allowed) throws IOException {
        set(server, subclaimId, "mobSpawnAllowed", allowed);
    }

    public static synchronized void setPlayerProtectionEnabled(MinecraftServer server, String subclaimId, boolean enabled) throws IOException {
        set(server, subclaimId, "playerProtection", enabled);
    }

    private static boolean getBoolean(String subclaimId, String setting, boolean defaultValue) {
        String id = normalize(subclaimId);
        String value = RULES.getProperty(key(id, setting));
        if (value != null) return Boolean.parseBoolean(value);
        if (!MAIN.equals(id)) {
            String mainValue = RULES.getProperty(key(MAIN, setting));
            if (mainValue != null) return Boolean.parseBoolean(mainValue);
        }
        return defaultValue;
    }

    private static void set(MinecraftServer server, String subclaimId, String setting, boolean value) throws IOException {
        load(server);
        RULES.setProperty(key(normalize(subclaimId), setting), Boolean.toString(value));
        try (OutputStream output = Files.newOutputStream(loadedPath)) {
            RULES.store(output, "Safe Spawn runtime claim rules");
        }
    }

    private static void load(MinecraftServer server) {
        Path path = server.getWorldPath(LevelResource.ROOT).resolve(FILE_NAME);
        if (path.equals(loadedPath)) return;
        RULES.clear();
        loadedPath = path;
        if (!Files.isRegularFile(path)) return;
        try (InputStream input = Files.newInputStream(path)) {
            RULES.load(input);
        } catch (IOException ignored) {
            RULES.clear();
        }
    }

    private static String key(String id, String setting) {
        if (MAIN.equals(id)) return MAIN + "." + setting;
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(id.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return "subclaim." + encoded + "." + setting;
    }

    private static String normalize(String id) {
        return id == null || id.isBlank() || MAIN.equalsIgnoreCase(id.trim())
                ? MAIN : id.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
