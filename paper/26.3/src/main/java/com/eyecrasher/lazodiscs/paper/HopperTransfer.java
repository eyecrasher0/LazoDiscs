package com.eyecrasher.lazodiscs.paper;

import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Hopper;
import org.bukkit.configuration.file.YamlConfiguration;

/** Allow the hopper below a jukebox to pull before another playback locks it. */
final class HopperTransfer {
    private static final int DEFAULT_TRANSFER_TICKS = 8;
    private static final Method COOLDOWN = method(Hopper.class, "getTransferCooldown");
    private static final Method SPIGOT_CONFIG = method(Server.Spigot.class, "getConfig");

    private HopperTransfer() {}

    static long replayDelay(Block jukebox) {
        Block lower = jukebox.getRelative(BlockFace.DOWN);
        if (lower.getType() != Material.HOPPER || !(lower.getState() instanceof Hopper hopper))
            return DEFAULT_TRANSFER_TICKS + 1L;
        try {
            if (COOLDOWN != null) {
                int cooldown = (int) COOLDOWN.invoke(hopper);
                return Math.max(DEFAULT_TRANSFER_TICKS, cooldown) + 1L;
            }
            if (SPIGOT_CONFIG != null
                    && SPIGOT_CONFIG.invoke(Bukkit.spigot()) instanceof YamlConfiguration config) {
                String overrides = "world-settings." + jukebox.getWorld().getName() + ".ticks-per.";
                String defaults = "world-settings.default.ticks-per.";
                int transfer = config.getInt(overrides + "hopper-transfer",
                        config.getInt(defaults + "hopper-transfer", DEFAULT_TRANSFER_TICKS));
                int check = config.getInt(overrides + "hopper-check",
                        config.getInt(defaults + "hopper-check", 1));
                return Math.max(DEFAULT_TRANSFER_TICKS, Math.max(transfer, check)) + 1L;
            }
        } catch (ReflectiveOperationException ignored) {
            // The cooldown and Spigot configuration APIs vary by server.
        }
        return DEFAULT_TRANSFER_TICKS + 1L;
    }

    private static Method method(Class<?> owner, String name) {
        try {
            return owner.getMethod(name);
        } catch (NoSuchMethodException unavailable) {
            return null;
        }
    }
}
