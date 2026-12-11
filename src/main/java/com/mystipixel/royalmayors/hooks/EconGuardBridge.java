package com.mystipixel.royalmayors.hooks;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Reads EconGuard's young and flagged account checks by reflection, so EconGuard stays optional. Older
 * EconGuard builds without {@code isYoung} answer false, as if the check were off.
 */
public final class EconGuardBridge {

    private static final String API = "com.mystipixel.econguard.api.EconGuard";

    private final Logger logger;
    private Plugin resolvedFor;
    private Method isYoung;
    private Method isFlagged;
    private boolean warned;

    public EconGuardBridge(Logger logger) {
        this.logger = logger;
    }

    public boolean present() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("EconGuard");
        return plugin != null && plugin.isEnabled();
    }

    public boolean isYoung(UUID player) {
        return call(player, true);
    }

    public boolean isFlagged(UUID player) {
        return call(player, false);
    }

    private synchronized boolean call(UUID player, boolean young) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("EconGuard");
        if (plugin == null || !plugin.isEnabled()) {
            return false;
        }
        try {
            if (plugin != resolvedFor) {
                Class<?> api = Class.forName(API, true, plugin.getClass().getClassLoader());
                isYoung = find(api, "isYoung");
                isFlagged = find(api, "isFlagged");
                resolvedFor = plugin;
            }
            Method method = young ? isYoung : isFlagged;
            if (method == null) {
                return false;
            }
            Object result = method.invoke(null, player);
            return result instanceof Boolean b && b;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            if (!warned) {
                warned = true;
                logger.warning("Could not read EconGuard's account checks (" + e + "); ballots skip them.");
            }
            return false;
        }
    }

    private static Method find(Class<?> api, String name) {
        try {
            Method method = api.getMethod(name, UUID.class);
            return java.lang.reflect.Modifier.isStatic(method.getModifiers()) ? method : null;
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
