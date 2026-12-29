package com.eyecrasher.lazodiscs.paper;

import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.Hopper;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.InventoryHolder;

/** Let a hopper or the Jukebox Playlists plugin take a finished disc before it repeats. */
final class HopperTransfer {
    private static final int DEFAULT_TRANSFER_TICKS = 8;
    // Jukebox Playlists swaps a finished recording after 20 ticks without playback.
    private static final int PLAYLIST_SWAP_TICKS = 30;
    private static final Method COOLDOWN = method(Hopper.class, "getTransferCooldown");
    private static final Method SPIGOT_CONFIG = method(Server.Spigot.class, "getConfig");

    private HopperTransfer() {}

    static long replayDelay(Block jukebox) {
        long delay = hopperDelay(jukebox);
        boolean playlist = Bukkit.getPluginManager().isPluginEnabled("JukeboxPlaylists")
                && jukebox.getY() + 1 < jukebox.getWorld().getMaxHeight()
                && jukebox.getRelative(BlockFace.UP).getState() instanceof Chest;
        return playlist ? Math.max(delay, PLAYLIST_SWAP_TICKS) : delay;
    }

    private static long hopperDelay(Block jukebox) {
        if (!(jukebox.getState() instanceof InventoryHolder)) return DEFAULT_TRANSFER_TICKS + 1L;
        Block lower = jukebox.getRelative(BlockFace.DOWN);
        if (lower.getType() != Material.HOPPER || !(lower.getState() instanceof Hopper hopper))
            return DEFAULT_TRANSFER_TICKS + 1L;
        int transfer = DEFAULT_TRANSFER_TICKS;
        int check = 1;
        try {
            if (SPIGOT_CONFIG != null
                    && SPIGOT_CONFIG.invoke(Bukkit.spigot()) instanceof YamlConfiguration config) {
                String overrides = "world-settings." + jukebox.getWorld().getName() + ".ticks-per.";
                String defaults = "world-settings.default.ticks-per.";
                transfer = config.getInt(overrides + "hopper-transfer",
                        config.getInt(defaults + "hopper-transfer", DEFAULT_TRANSFER_TICKS));
                check = config.getInt(overrides + "hopper-check",
                        config.getInt(defaults + "hopper-check", 1));
            }
        } catch (ReflectiveOperationException ignored) {
            // Servers without the Spigot configuration API use the vanilla intervals.
        }
        int remaining = Math.max(transfer, check);
        if (COOLDOWN != null) {
            try {
                remaining = (int) COOLDOWN.invoke(hopper);
            } catch (ReflectiveOperationException ignored) {
                // Use the configured maximum when the current cooldown is unavailable.
            }
        }
        // An unsuccessful check can rearm the hopper just after playback reaches EOF.
        return Math.max(DEFAULT_TRANSFER_TICKS, Math.max(0, remaining) + (long) Math.max(1, check)) + 1;
    }

    private static Method method(Class<?> owner, String name) {
        try {
            return owner.getMethod(name);
        } catch (NoSuchMethodException unavailable) {
            return null;
        }
    }
}
