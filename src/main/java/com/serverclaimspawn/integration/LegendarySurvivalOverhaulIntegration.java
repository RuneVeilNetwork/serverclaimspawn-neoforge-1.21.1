package com.serverclaimspawn.integration;

import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

public final class LegendarySurvivalOverhaulIntegration {
    private static final Logger LOGGER = LoggerFactory.getLogger(LegendarySurvivalOverhaulIntegration.class);
    private static final float NEUTRAL_TEMPERATURE = 20.0F;
    private static Method getTemperatureData;
    private static Method setTemperatureLevel;
    private static Method setTargetTemperatureLevel;
    private static boolean initializationAttempted;

    private LegendarySurvivalOverhaulIntegration() {}

    public static void keepTemperatureNeutral(Player player) {
        if (!initialize()) return;
        try {
            Object data = getTemperatureData.invoke(null, player);
            setTemperatureLevel.invoke(data, NEUTRAL_TEMPERATURE);
            setTargetTemperatureLevel.invoke(data, NEUTRAL_TEMPERATURE);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Could not neutralize Legendary Survival Overhaul temperature", e);
            clearBindings();
        }
    }

    private static synchronized boolean initialize() {
        if (getTemperatureData != null) return true;
        if (initializationAttempted) return false;
        initializationAttempted = true;
        for (String utilityClass : new String[] {
                "sfiomn.legendarysurvivaloverhaul.util.CapabilityUtil",
                "sfiomn.legendarysurvivaloverhaul.util.AttachmentUtil"
        }) {
            try {
                Class<?> utility = Class.forName(utilityClass);
                String getter = utilityClass.endsWith("CapabilityUtil") ? "getTempCapability" : "getTempAttachment";
                Method candidate = utility.getMethod(getter, Player.class);
                Object sampleType = candidate.getReturnType();
                Method setCurrent = ((Class<?>) sampleType).getMethod("setTemperatureLevel", float.class);
                Method setTarget = ((Class<?>) sampleType).getMethod("setTargetTemperatureLevel", float.class);
                getTemperatureData = candidate;
                setTemperatureLevel = setCurrent;
                setTargetTemperatureLevel = setTarget;
                return true;
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return false;
    }

    private static synchronized void clearBindings() {
        getTemperatureData = null;
        setTemperatureLevel = null;
        setTargetTemperatureLevel = null;
        initializationAttempted = true;
    }
}
