package com.eyecrasher.lazodiscs.paper;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.eyecrasher.lazodiscs.data.CustomDiscData;
import com.eyecrasher.lazodiscs.data.DiscDataUtil;
import com.eyecrasher.lazodiscs.text.LazoDiscsText;
import com.eyecrasher.lazodiscs.voice.LazoDiscsVoiceAddon;

import net.kyori.adventure.text.format.NamedTextColor;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Jukebox;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.GenericGameEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.Inventory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** All world and inventory access in this class runs on the Paper server thread. */
public final class JukeboxPlaybackManager implements Listener {
    private final LazoDiscs plugin;
    private final LazoDiscsVoiceAddon voice;
    private final Map<Key, Entry> active = new HashMap<>();
    private final Map<Key, Entry> ended = new HashMap<>();
    private final BlockData playlistMode;

    public JukeboxPlaybackManager(LazoDiscs plugin, LazoDiscsVoiceAddon voice) {
        this.plugin = plugin;
        this.voice = voice;
        this.playlistMode = findPlaylistMode();
    }

    private static BlockData findPlaylistMode() {
        try {
            return Bukkit.createBlockData("minecraft:jukebox[playlist_mode=true]");
        } catch (IllegalArgumentException unsupportedBefore264) {
            return null;
        }
    }

    private boolean isPlaylist(Block block) {
        return playlistMode != null && block.getBlockData().matches(playlistMode);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void nativeSongChanged(GenericGameEvent event) {
        GameEvent type = event.getEvent();
        boolean stopped = GameEvent.JUKEBOX_STOP_PLAY.equals(type);
        boolean slotChanged = GameEvent.BLOCK_CHANGE.equals(type);
        boolean playing = playlistMode != null && GameEvent.JUKEBOX_PLAY.equals(type);
        if (event.isAsynchronous() || (!stopped && !slotChanged && !playing)) return;
        Block block = event.getLocation().getBlock();
        if (block.getType() != Material.JUKEBOX) return;
        // The native removal/stop event arrives before a chest can insert a copy of the same disc.
        if (stopped || (slotChanged && !((Jukebox) block.getState()).hasRecord())) stop(Key.of(block));
        // Cancelling the vibration has no effect on the stored disc or native playing state.
        if (playing && isPlaylist(block)) scheduleSync(block);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void checkPermission(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getClickedBlock() == null
                || event.getClickedBlock().getType() != Material.JUKEBOX
                || event.useInteractedBlock() == Event.Result.DENY
                || event.useItemInHand() == Event.Result.DENY) return;
        Jukebox jukebox = (Jukebox) event.getClickedBlock().getState();
        if (!jukebox.hasRecord()
                && DiscDataUtil.read(event.getItem()).isPresent()
                && !event.getPlayer().hasPermission("lazodiscs.play")) {
            event.setCancelled(true);
            event.getPlayer()
                    .sendMessage(LazoDiscsText.playNoPermission().color(NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void interact(PlayerInteractEvent event) {
        // Block use and item use can be denied separately by protection plugins.
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK
                && event.getClickedBlock() != null
                && event.getClickedBlock().getType() == Material.JUKEBOX
                && event.useInteractedBlock() != Event.Result.DENY)
            scheduleSync(event.getClickedBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void hopper(InventoryMoveItemEvent event) {
        scheduleInventory(event.getSource());
        scheduleInventory(event.getDestination());
    }

    private void scheduleInventory(Inventory inventory) {
        if (inventory.getHolder(false) instanceof Jukebox jukebox) scheduleSync(jukebox.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void breakBlock(BlockBreakEvent event) {
        stop(Key.of(event.getBlock()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void explode(BlockExplodeEvent event) {
        event.blockList().forEach(block -> stop(Key.of(block)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void explode(EntityExplodeEvent event) {
        event.blockList().forEach(block -> stop(Key.of(block)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void place(BlockPlaceEvent event) {
        if (event.getBlockPlaced().getType() == Material.JUKEBOX)
            scheduleSync(event.getBlockPlaced());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void load(ChunkLoadEvent event) {
        // The extra tick lets other plugins finish loading block entities first.
        Chunk chunk = event.getChunk();
        plugin.onMain(
                () -> {
                    if (chunk.isLoaded()) resume(chunk);
                });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void unload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();
        stopMatching(
                key ->
                        key.world.equals(chunk.getWorld().getUID())
                                && (key.x >> 4) == chunk.getX()
                                && (key.z >> 4) == chunk.getZ());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void unload(WorldUnloadEvent event) {
        stopMatching(key -> key.world.equals(event.getWorld().getUID()));
    }

    public void resumeLoadedChunks() {
        for (World world : Bukkit.getWorlds())
            for (Chunk chunk : world.getLoadedChunks()) resume(chunk);
    }

    private void resume(Chunk chunk) {
        if (!voice.isReady()) return;
        for (BlockState tile : chunk.getTileEntities()) {
            if (tile instanceof Jukebox jukebox
                    && DiscDataUtil.read(jukebox.getRecord()).isPresent())
                sync(jukebox.getBlock(), true);
        }
    }

    private void scheduleSync(Block block) {
        Key key = Key.of(block);
        plugin.onMain(
                () -> {
                    Block loaded = key.loadedBlock();
                    if (loaded != null) sync(loaded, false);
                });
    }

    private void sync(Block block, boolean resume) {
        Key key = Key.of(block);
        if (!(block.getState() instanceof Jukebox jukebox)) {
            stop(key);
            return;
        }
        CustomDiscData disc = DiscDataUtil.read(jukebox.getRecord()).orElse(null);
        Entry old = active.get(key);
        if (disc == null) {
            stop(key);
            return;
        }
        if (old != null && old.disc.equals(disc)) return;
        Entry retired = ended.get(key);
        if (!resume && retired != null && retired.disc.id().equals(disc.id())) return;
        stop(key);
        if (!resume && !jukebox.isPlaying()) return;
        if (!voice.isReady()) {
            stopStandalone(block, jukebox);
            if (isPlaylist(block)) ended.put(key, new Entry(disc));
            return;
        }
        try {
            DiscDataUtil.validateUrl(disc.url());
            if (!jukebox.isPlaying()) jukebox.startPlaying();
            Entry entry = new Entry(disc);
            entry.session =
                    voice.create(block.getLocation(), disc,
                            (completed, failure) -> finish(key, entry, completed, failure));
            active.put(key, entry);
            entry.session.start();
        } catch (Exception | LinkageError error) {
            stop(key);
            stopStandalone(block, jukebox);
            ended.put(key, new Entry(disc));
            notifyFailure(block.getLocation(), disc, LazoDiscsVoiceAddon.messageOf(error));
            LazoDiscs.LOGGER.warn(
                    "Could not start disc at {}: {}", block.getLocation(), error.toString());
        }
    }

    private void finish(Key key, Entry expected, boolean naturallyFinished, String failure) {
        if (!active.remove(key, expected)) return;
        Block block = key.loadedBlock();
        if (block != null
                && block.getState() instanceof Jukebox jukebox
                && DiscDataUtil.read(jukebox.getRecord())
                        .filter(disc -> disc.id().equals(expected.disc.id())).isPresent()) {
            if (failure != null || !naturallyFinished) {
                // On 26.4, stopping a playlist song immediately switches or repeats it.
                // Keep the failed recording idle until the current slot changes.
                stopStandalone(block, jukebox);
                ended.put(key, expected);
                if (failure != null) notifyFailure(block.getLocation(), expected.disc, failure);
                return;
            }
            boolean playlist = isPlaylist(block);
            // The native stop transition advances 26.4's playlist, including its slot order.
            jukebox.stopPlaying();
            if (playlist && jukebox.isPlaying()) {
                sync(block, false);
            } else {
                ended.put(key, expected);
                plugin.onRegion(block.getLocation(), HopperTransfer.replayDelay(block), () -> repeat(key, expected));
            }
        }
    }

    private void repeat(Key key, Entry expected) {
        if (!ended.remove(key, expected)) return;
        Block block = key.loadedBlock();
        if (block != null && block.getState() instanceof Jukebox jukebox
                && DiscDataUtil.read(jukebox.getRecord())
                        .filter(disc -> disc.id().equals(expected.disc.id())).isPresent()) {
            sync(block, true);
        }
    }

    private void stopStandalone(Block block, Jukebox jukebox) {
        if (!isPlaylist(block)) jukebox.stopPlaying();
    }

    private void notifyFailure(Location location, CustomDiscData disc, String reason) {
        double radius = Math.clamp(disc.range(), 32, 256);
        location.getWorld()
                .getNearbyPlayers(location.clone().add(0.5, 0.5, 0.5), radius)
                .forEach(
                        player ->
                                player.sendMessage(
                                        LazoDiscsText.audioLoadFailed(disc.title(), reason)
                                                .color(NamedTextColor.RED)));
    }

    /** Validate only active sources; never load chunks or scan the world on a timer. */
    public void validate() {
        var endedIterator = ended.entrySet().iterator();
        while (endedIterator.hasNext()) {
            var item = endedIterator.next();
            Block block = item.getKey().loadedBlock();
            if (block == null || !(block.getState() instanceof Jukebox jukebox)
                    || DiscDataUtil.read(jukebox.getRecord())
                            .filter(disc -> disc.id().equals(item.getValue().disc.id())).isEmpty()) {
                endedIterator.remove();
            } else if (playlistMode != null && !isPlaylist(block) && jukebox.isPlaying()) {
                // A failed playlist holds its silent carrier until the chest is removed.
                // Remove the entry before the synchronous native stop event.
                endedIterator.remove();
                jukebox.stopPlaying();
            }
        }
        var iterator = active.entrySet().iterator();
        while (iterator.hasNext()) {
            var item = iterator.next();
            Block block = item.getKey().loadedBlock();
            if (block == null
                    || !(block.getState() instanceof Jukebox jukebox)
                    || !jukebox.isPlaying()
                    || DiscDataUtil.read(jukebox.getRecord())
                            .filter(item.getValue().disc::equals)
                            .isEmpty()) {
                iterator.remove();
                item.getValue().session.stop();
            }
        }
    }

    private void stop(Key key) {
        ended.remove(key);
        Entry entry = active.remove(key);
        if (entry != null) entry.session.stop();
    }

    private void stopMatching(java.util.function.Predicate<Key> predicate) {
        ended.keySet().removeIf(predicate);
        var iterator = active.entrySet().iterator();
        while (iterator.hasNext()) {
            var item = iterator.next();
            if (predicate.test(item.getKey())) {
                iterator.remove();
                item.getValue().session.stop();
            }
        }
    }

    public void stopAll() {
        active.values().forEach(entry -> entry.session.stop());
        active.clear();
        ended.clear();
    }

    public void close() {
        stopAll();
    }

    private static final class Entry {
        private final CustomDiscData disc;
        private LazoDiscsVoiceAddon.Session session;

        private Entry(CustomDiscData disc) {
            this.disc = disc;
        }
    }

    private record Key(UUID world, int x, int y, int z) {
        static Key of(Block block) {
            return new Key(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
        }

        Block loadedBlock() {
            World loaded = Bukkit.getWorld(world);
            return loaded == null || !loaded.isChunkLoaded(x >> 4, z >> 4)
                    ? null
                    : loaded.getBlockAt(x, y, z);
        }
    }
}
