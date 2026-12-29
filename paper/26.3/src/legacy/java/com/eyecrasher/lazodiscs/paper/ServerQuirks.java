package com.eyecrasher.lazodiscs.paper;

import com.eyecrasher.lazodiscs.LazoDiscs;
import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.block.Jukebox;
import org.bukkit.event.inventory.InventoryMoveItemEvent;

/** Workarounds for jukebox bugs of single server versions. */
final class ServerQuirks {
    private static final String VERSION = Bukkit.getBukkitVersion();
    private static final boolean SKIPS_HOPPER_EVENTS =
            VERSION.startsWith("1.20.5-") && present("io.papermc.paper.event.inventory.PaperInventoryMoveItemEvent");
    private static final boolean KEEPS_PLAYING =
            VERSION.startsWith("1.19.4-") && present("io.papermc.paper.threadedregions.RegionizedServer");
    private static boolean reported;

    private ServerQuirks() {}

    /**
     * Paper 1.20.5 stops firing hopper events for good after one whose item no listener has read.
     * Hoppers then take a playing disc without asking.
     */
    static void keepHopperEvents(InventoryMoveItemEvent event) {
        if (SKIPS_HOPPER_EVENTS) event.getItem();
    }

    /**
     * Folia 1.19.4 ends only the sound in stopPlaying(). The block entity keeps its playing flag,
     * whose redstone signal locks the hopper below.
     */
    static void stopPlaying(Jukebox jukebox) {
        jukebox.stopPlaying();
        if (!KEEPS_PLAYING) return;
        try {
            Object tile = method(jukebox.getClass(), "getTileEntityFromWorld").invoke(jukebox);
            // Runtime names of JukeboxBlockEntity.isRecordPlaying() and stopPlaying().
            if (tile != null && (boolean) method(tile.getClass(), "f").invoke(tile)) {
                method(tile.getClass(), "v").invoke(tile);
            }
        } catch (ReflectiveOperationException | RuntimeException error) {
            if (reported) return;
            reported = true;
            LazoDiscs.LOGGER.warn("Hoppers below jukeboxes will not take finished discs: {}", error.toString());
        }
    }

    private static Method method(Class<?> type, String name) throws NoSuchMethodException {
        for (Class<?> owner = type; owner != null; owner = owner.getSuperclass()) {
            try {
                Method found = owner.getDeclaredMethod(name);
                found.setAccessible(true);
                return found;
            } catch (NoSuchMethodException inherited) {
                // Try the parent class.
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name);
    }

    private static boolean present(String name) {
        try {
            Class.forName(name, false, Bukkit.getServer().getClass().getClassLoader());
            return true;
        } catch (ClassNotFoundException absent) {
            return false;
        }
    }
}
