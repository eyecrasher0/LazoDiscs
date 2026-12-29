package com.eyecrasher.lazodiscs.test;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.eyecrasher.lazodiscs.config.LazoDiscsConfig;
import com.eyecrasher.lazodiscs.data.CustomDiscData;
import com.eyecrasher.lazodiscs.data.DiscDataUtil;
import com.eyecrasher.lazodiscs.voice.LavaPcmFeeder;
import com.eyecrasher.lazodiscs.voice.LazoDiscsVoiceAddon;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackState;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.GameEvent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.Hopper;
import org.bukkit.block.Jukebox;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.GenericGameEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import su.plo.voice.api.server.audio.line.ServerSourceLine;
import su.plo.voice.api.server.audio.source.ServerStaticSource;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Runs inside a disposable real Paper server. Never shipped with LazoDiscs. */
public final class PaperIntegration extends JavaPlugin {
    private static final java.util.Map<String, Integer> VANILLA_SIGNALS = java.util.Map.ofEntries(
            java.util.Map.entry("music_disc_13", 1), java.util.Map.entry("music_disc_cat", 2),
            java.util.Map.entry("music_disc_blocks", 3), java.util.Map.entry("music_disc_chirp", 4),
            java.util.Map.entry("music_disc_far", 5), java.util.Map.entry("music_disc_mall", 6),
            java.util.Map.entry("music_disc_mellohi", 7), java.util.Map.entry("music_disc_flurry", 7),
            java.util.Map.entry("music_disc_stal", 8),
            java.util.Map.entry("music_disc_bounce", 8), java.util.Map.entry("music_disc_strad", 9),
            java.util.Map.entry("music_disc_lava_chicken", 9), java.util.Map.entry("music_disc_ward", 10),
            java.util.Map.entry("music_disc_tears", 10), java.util.Map.entry("music_disc_11", 11),
            java.util.Map.entry("music_disc_creator_music_box", 11), java.util.Map.entry("music_disc_wait", 12),
            java.util.Map.entry("music_disc_creator", 12), java.util.Map.entry("music_disc_pigstep", 13),
            java.util.Map.entry("music_disc_precipice", 13), java.util.Map.entry("music_disc_otherside", 14),
            java.util.Map.entry("music_disc_relic", 14), java.util.Map.entry("music_disc_5", 15));

    private final List<String> passed = new ArrayList<>();
    private LazoDiscs plugin;
    private LazoDiscsVoiceAddon voice;
    private World world;
    private World otherWorld;
    private String audio;
    private boolean finished;

    @Override
    public void onEnable() {
        later(20, this::start);
    }

    private void start() throws Exception {
        plugin = (LazoDiscs) Bukkit.getPluginManager().getPlugin("LazoDiscs");
        voice = (LazoDiscsVoiceAddon) field(plugin, "voice");
        world = Bukkit.getWorlds().getFirst();
        audio = System.getProperty("lazodiscs.testAudioUrl");
        check(audio != null && voice.isReady(), "Plasmo Voice source line initialized");
        check(com.eyecrasher.lazodiscs.paper.JukeboxPlaybackManager.class
                .getDeclaredMethod("sync", org.bukkit.block.Block.class, boolean.class) != null,
                "Jukebox Playlists playback hook is available");
        check(
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lazodisc burn " + audio),
                "command registered with Paper");
        check(
                Bukkit.getPluginManager().getPermission("lazodiscs.burn").getDefault()
                        == PermissionDefault.OP,
                "burn defaults to operators");
        check(
                Bukkit.getPluginManager().getPermission("lazodiscs.play").getDefault()
                        == PermissionDefault.TRUE,
                "play defaults to all players");
        itemRoundTrips();
        urlPolicy();
        persistedPolicy();
        var other =
                new WorldCreator("lazo_other")
                        .type(WorldType.FLAT)
                        .generateStructures(false)
                        .createWorld();
        otherWorld = other;
        check(other != null, "custom Bukkit world created");
        var source = voice.create(other.getSpawnLocation(), disc(audio), failure -> {});
        var pvSource = (ServerStaticSource) field(source, "source");
        check(
                pvSource.getPosition().getWorld().getName().equals(other.getName()),
                "source resolves the exact Bukkit world");
        source.stop();
        check(sourceCount() == 0, "unused source removed");
        world.setChunkForceLoaded(12, 0, true);
        later(2, () -> compareRedstone(0));
    }

    private void compareRedstone(int index) {
        var types =
                java.util.Arrays.stream(Material.values())
                        .filter(
                                t ->
                                        t.name().startsWith("MUSIC_DISC_")
                                                && t.isItem()
                                                && DiscDataUtil.isMusicDisc(new ItemStack(t)))
                        .toList();
        if (index == types.size()) {
            decodeAudio();
            return;
        }
        Material type = types.get(index);
        ItemStack plain = new ItemStack(type);
        ItemStack burned = plain.clone();
        DiscDataUtil.write(burned, disc(audio));
        comparatorFixture(0, plain);
        comparatorFixture(4, burned);
        int expected = VANILLA_SIGNALS.get(type.getKey().getKey());
        waitFor(
                "native comparator fixture settles for " + type,
                () -> wirePower(0) == expected && wirePower(4) == expected,
                100,
                () -> {
                    check(wirePower(0) == expected && wirePower(4) == expected,
                            "native comparator redstone retained for " + type + " (" + expected + ")");
                    compareRedstone(index + 1);
                });
    }

    private int wirePower(int z) {
        return ((org.bukkit.block.data.type.RedstoneWire) world.getBlockAt(202, 80, z).getBlockData()).getPower();
    }

    private void comparatorFixture(int z, ItemStack item) {
        // Every case needs new tile entities and an unpowered comparator, not the
        // previous disc's cached signal or scheduled block ticks.
        for (int x = 200; x <= 202; x++) world.getBlockAt(x, 80, z).setType(Material.AIR);
        for (int x = 200; x <= 202; x++) world.getBlockAt(x, 79, z).setType(Material.STONE);
        world.getBlockAt(200, 80, z).setType(Material.JUKEBOX);
        world.getBlockAt(201, 80, z).setType(Material.COMPARATOR);
        var comparator =
                (org.bukkit.block.data.type.Comparator) world.getBlockAt(201, 80, z).getBlockData();
        comparator.setFacing(org.bukkit.block.BlockFace.WEST);
        world.getBlockAt(201, 80, z).setBlockData(comparator);
        world.getBlockAt(202, 80, z).setType(Material.REDSTONE_WIRE);
        var jukebox = (Jukebox) world.getBlockAt(200, 80, z).getState();
        jukebox.setRecord(item);
        jukebox.update();
    }

    private void itemRoundTrips() {
        int count = 0;
        for (Material type : Material.values()) {
            if (!type.name().startsWith("MUSIC_DISC_") || !type.isItem()) continue;
            ItemStack original = new ItemStack(type);
            if (!DiscDataUtil.isMusicDisc(original)) continue;
            original.editMeta(
                    meta -> {
                        meta.displayName(Component.text("Owner's name"));
                        meta.lore(List.of(Component.text("Owner's lore")));
                        meta.getPersistentDataContainer()
                                .set(
                                        new NamespacedKey("other_plugin", "value"),
                                        PersistentDataType.INTEGER,
                                        42);
                    });
            ItemStack burned = original.clone();
            var expected = disc(audio);
            Integer comparator = VANILLA_SIGNALS.get(type.getKey().getKey());
            check(comparator != null, "vanilla comparator expectation for " + type);
            DiscDataUtil.write(burned, expected);
            check(DiscDataUtil.read(burned).orElseThrow().equals(expected), "record/read " + type);
            check(DiscDataUtil.comparatorOutput(burned) == comparator, "comparator " + type);
            ItemStack restored = ItemStack.deserializeBytes(burned.serializeAsBytes());
            check(
                    DiscDataUtil.read(restored).orElseThrow().equals(expected),
                    "world serialization " + type);
            DiscDataUtil.write(
                    restored, new CustomDiscData(audio, "Second title", 64, 1, UUID.randomUUID()));
            DiscDataUtil.clear(restored);
            check(restored.equals(original), "erase restores name, lore, data and song " + type);
            count++;
        }
        check(count >= 19, "all vanilla music discs covered (" + count + ")");
        check(!DiscDataUtil.isMusicDisc(new ItemStack(Material.STONE)), "ordinary items rejected");
        ItemStack malformed = new ItemStack(Material.MUSIC_DISC_CAT);
        DiscDataUtil.write(malformed, disc(audio));
        malformed.editMeta(
                meta -> {
                    var root = new NamespacedKey("lazodiscs", "disc");
                    var data =
                            meta.getPersistentDataContainer()
                                    .get(root, PersistentDataType.TAG_CONTAINER);
                    data.set(
                            new NamespacedKey("lazodiscs", "volume"),
                            PersistentDataType.FLOAT,
                            Float.NaN);
                    meta.getPersistentDataContainer()
                            .set(root, PersistentDataType.TAG_CONTAINER, data);
                });
        check(DiscDataUtil.read(malformed).isEmpty(), "malformed non-finite volume ignored");
    }

    private void persistedPolicy() throws Exception {
        Object previous = plugin.getConfig().get("playback.maxRange");
        try {
            plugin.getConfig().set("playback.maxRange", 128);
            LazoDiscsConfig.load(plugin);
            String signed = audio + "?token=portable%2Bsignature";
            ItemStack portable = new ItemStack(Material.MUSIC_DISC_CAT);
            DiscDataUtil.write(portable, new CustomDiscData(signed, "Portable fixture", 128, 1, UUID.randomUUID()));
            var encoded = new org.bukkit.configuration.file.YamlConfiguration();
            encoded.set("disc", portable);
            String saved = encoded.saveToString();
            plugin.getConfig().set("playback.maxRange", 32);
            LazoDiscsConfig.load(plugin);
            var decoded = new org.bukkit.configuration.file.YamlConfiguration();
            decoded.loadFromString(saved);
            CustomDiscData read = DiscDataUtil.read(decoded.getItemStack("disc")).orElseThrow();
            check(read.range() == 32, "persisted recording obeys the current hearing cap");
            check(read.url().equals(signed), "portable signed URL retains its complete signature");
        } finally {
            plugin.getConfig().set("playback.maxRange", previous);
            LazoDiscsConfig.load(plugin);
        }
    }

    private void urlPolicy() {
        check(
                DiscDataUtil.validateUrl("spotify:track:4uLU6hMCjMI75M1A2tKUQC")
                        .startsWith("https://open.spotify.com/track/"),
                "Spotify URI canonicalized");
        reject("file:///etc/passwd", "local file scheme rejected");
        reject("https://open.spotify.com/album/4uLU6hMCjMI75M1A2tKUQC", "Spotify albums rejected");
        reject("https://user:password@example.com/a.mp3", "URL credentials rejected");
        plugin.getConfig().set("security.allowedDomains", List.of("youtube.com"));
        LazoDiscsConfig.load(plugin);
        check(
                DiscDataUtil.validateUrl("https://music.youtube.com/watch?v=fixture")
                        .contains("youtube.com"),
                "allowlist permits subdomains");
        reject("https://youtube.com.evil.example/a.mp3", "allowlist rejects misleading hostname");
        plugin.getConfig().set("security.allowedDomains", List.of());
        plugin.getConfig().set("security.allowHttp", false);
        LazoDiscsConfig.load(plugin);
        reject(audio, "HTTP disabled by policy");
        plugin.getConfig().set("security.allowHttp", true);
        LazoDiscsConfig.load(plugin);
    }

    private void decodeAudio() {
        plugin.markAudioUsed();
        Thread.startVirtualThread(
                () -> {
                    try (var stream = LavaPcmFeeder.openStream(audio, 1)) {
                        int frames = 0;
                        long deadline = System.nanoTime() + 15_000_000_000L;
                        while (System.nanoTime() < deadline) {
                            var frame = stream.player().provide();
                            if (frame != null) {
                                if (frame.getData().length == 0)
                                    throw new AssertionError("empty Opus frame");
                                frames++;
                            } else if (stream.track().getState() == AudioTrackState.FINISHED
                                    || (stream.track().getState() == AudioTrackState.INACTIVE
                                            && frames > 0)) break;
                            else Thread.sleep(5);
                        }
                        int decoded = frames;
                        plugin.onMain(
                                () ->
                                        guarded(
                                                () -> {
                                                    check(
                                                            decoded >= 145,
                                                            "real HTTP WAV decoded and encoded to"
                                                                    + " Opus ("
                                                                    + decoded
                                                                    + " frames)");
                                                    hopperPlayback();
                                                }));
                    } catch (Throwable error) {
                        plugin.onMain(() -> finish(error));
                    }
                });
    }

    private void hopperPlayback() {
        world.setChunkForceLoaded(0, 0, true);
        world.getBlockAt(8, 80, 8).setType(Material.JUKEBOX);
        world.getBlockAt(8, 81, 8).setType(Material.HOPPER);
        world.getBlockAt(8, 79, 8).setType(Material.HOPPER);
        ItemStack item = new ItemStack(Material.MUSIC_DISC_CAT);
        var expected = disc(audio);
        DiscDataUtil.write(item, expected);
        ((Hopper) world.getBlockAt(8, 81, 8).getState()).getInventory().setItem(0, item);
        waitFor(
                "real hopper insertion starts positional source",
                () -> activeCount() == 1,
                160,
                () -> {
                    check(sourceCount() == 1, "one Plasmo source for one jukebox");
                    check(
                            ((Jukebox) world.getBlockAt(8, 80, 8).getState()).isPlaying(),
                            "jukebox keeps native playing state");
                    Hopper lower = (Hopper) world.getBlockAt(8, 79, 8).getState();
                    lower.setTransferCooldown(100);
                    lower.update();
                    waitFor(
                            "audio ends and bottom hopper with a longer cooldown extracts the disc",
                            () -> {
                                var inventory =
                                        ((Hopper) world.getBlockAt(8, 79, 8).getState())
                                                .getInventory();
                                for (ItemStack extracted : inventory.getContents())
                                    if (DiscDataUtil.read(extracted)
                                            .filter(expected::equals)
                                            .isPresent()) return true;
                                return false;
                            },
                            260,
                            () -> {
                                check(
                                        activeCount() == 0 && sourceCount() == 0,
                                        "natural finish cleans all audio sources");
                                repeatRecording();
                            });
                });
    }

    private void repeatRecording() {
        Block block = world.getBlockAt(12, 80, 12);
        put(12, audio + "?signature=lazodiscs-fixture-signed-token");
        var recorded = DiscDataUtil.read(((Jukebox) block.getState()).getRecord()).orElseThrow();
        waitFor("recorded disc starts", () -> currentPlayback() != null, 100, () -> {
            Object first = currentPlayback();
            waitFor("recording starts a new session at EOF",
                    () -> currentPlayback() != first && providedFrame(currentPlayback()), 200, () -> {
                check(DiscDataUtil.read(((Jukebox) block.getState()).getRecord())
                                .filter(recorded::equals).isPresent() && sourceCount() == 1,
                        "replay keeps the same disc and sends from one source");
                check(((Jukebox) block.getState()).eject(), "eject repeated disc");
                later(20, () -> {
                    check(activeCount() == 0 && sourceCount() == 0, "ejected disc cannot start another replay");
                    if (Bukkit.getMinecraftVersion().startsWith("26.4")) nativePlaylist();
                    else cancellation();
                });
            });
        });
    }

    private void nativePlaylist() {
        Block block = world.getBlockAt(14, 80, 14);
        Block chest = block.getRelative(0, 1, 0);
        Block hopper = block.getRelative(0, -1, 0);
        block.setType(Material.JUKEBOX);
        chest.setType(Material.CHEST);
        hopper.setType(Material.HOPPER);
        Bukkit.getPluginManager().registerEvent(GenericGameEvent.class, new Listener() {},
                EventPriority.NORMAL, (listener, event) -> {
                    var vibration = (GenericGameEvent) event;
                    if (GameEvent.JUKEBOX_PLAY.equals(vibration.getEvent())
                            && vibration.getLocation().getBlock().equals(block)) {
                        vibration.setCancelled(true);
                    }
                }, this);
        var inventory = ((Chest) chest.getState()).getBlockInventory();
        var first = disc(audio);
        var second = disc(audio);
        var firstItem = new ItemStack(Material.MUSIC_DISC_CAT);
        var secondItem = new ItemStack(Material.MUSIC_DISC_BLOCKS);
        var vanilla = new ItemStack(Material.MUSIC_DISC_13);
        DiscDataUtil.write(firstItem, first);
        DiscDataUtil.write(secondItem, second);
        inventory.setItem(0, firstItem);
        inventory.setItem(4, secondItem);
        inventory.setItem(8, vanilla);
        waitFor("native chest starts first recording even with vibrations cancelled", () -> isPlaying(block, first), 100, () ->
                waitFor("native playlist advances to the second recording after EOF",
                        () -> isPlaying(block, second), 200, () -> {
                    check(firstItem.equals(inventory.getItem(4)), "first recording returns to the swapped chest slot");
                    waitFor("native playlist advances from a recording to a vanilla disc",
                            () -> ((Jukebox) block.getState()).getRecord().equals(vanilla)
                                    && activeCount() == 0 && sourceCount() == 0, 200, () -> {
                        check(secondItem.equals(inventory.getItem(8)), "second recording returns to its chest slot");
                        check(((Jukebox) block.getState()).isPlaying(), "vanilla disc plays natively");
                        // A vanilla song's natural end uses the same native stop transition.
                        ((Jukebox) block.getState()).stopPlaying();
                        waitFor("native transition from vanilla resumes LazoDiscs", () -> isPlaying(block, first),
                                100, () -> playlistReplay(block, inventory, hopper, first));
                    });
                }));
    }

    private void playlistReplay(Block block, org.bukkit.inventory.Inventory inventory, Block hopper, CustomDiscData recording) {
        inventory.clear();
        Object first = currentPlayback();
        waitFor("empty playlist repeats the current recording", () -> isPlaying(block, recording)
                        && currentPlayback() != first, 200, () -> {
            check(((Hopper) hopper.getState()).getInventory().isEmpty(), "playlist keeps the lower hopper locked");
            var box = (Jukebox) block.getState();
            inventory.setItem(0, box.getRecord().clone());
            Object outgoing = currentPlayback();
            check(box.eject() && activeCount() == 0 && sourceCount() == 0,
                    "native ejection immediately stops the old stream with an identical copy queued");
            waitFor("the native chest starts a new stream for the identical disc",
                    () -> currentPlayback() != outgoing && isPlaying(block, recording), 100, () -> {
                block.getRelative(0, 1, 0).setType(Material.AIR);
                waitFor("removing the chest restores normal hopper extraction", () ->
                                !((Hopper) hopper.getState()).getInventory().isEmpty()
                                        && activeCount() == 0 && sourceCount() == 0,
                        200, this::failedPlaylist);
            });
        });
    }

    private void failedPlaylist() {
        Block block = world.getBlockAt(10, 80, 14);
        Block chest = block.getRelative(0, 1, 0);
        Block hopper = block.getRelative(0, -1, 0);
        block.setType(Material.JUKEBOX);
        chest.setType(Material.CHEST);
        hopper.setType(Material.HOPPER);
        var item = new ItemStack(Material.MUSIC_DISC_CAT);
        DiscDataUtil.write(item, disc(audio.replace("test.wav", "missing.wav")));
        ((Chest) chest.getState()).getBlockInventory().setItem(0, item);
        waitFor("native playlist attempts to load an unavailable recording", () -> activeCount() == 1, 100, () ->
                waitFor("failed recording releases its Voice source", () -> activeCount() == 0 && sourceCount() == 0,
                        160, () -> {
                    chest.setType(Material.AIR);
                    waitFor("removing the chest releases a failed disc to the lower hopper",
                            () -> !((Hopper) hopper.getState()).getInventory().isEmpty(),
                            160, this::cancellation);
                }));
    }

    private boolean isPlaying(Block block, CustomDiscData disc) {
        return providedFrame(currentPlayback()) && sourceCount() == 1
                && DiscDataUtil.read(((Jukebox) block.getState()).getRecord()).filter(disc::equals).isPresent();
    }

    private void cancellation() {
        put(80, audio.replace("test.wav", "slow.wav"));
        waitFor(
                "slow audio load tracked",
                () -> activeCount() == 1,
                40,
                () -> {
                    ((Jukebox) world.getBlockAt(80, 80, 80).getState()).eject();
                    waitFor(
                            "ejection cancels pending load",
                            () -> activeCount() == 0,
                            40,
                            () ->
                                    later(
                                            85,
                                            () -> {
                                                check(
                                                        sourceCount() == 0,
                                                        "late load cannot recreate removed source");
                                                chunkUnload();
                                            }));
                });
    }

    private void chunkUnload() {
        put(160, audio.replace("test.wav", "stall.wav"));
        waitFor(
                "unload fixture starts",
                () -> activeCount() == 1,
                40,
                () -> {
                    world.unloadChunk(10, 10, false);
                    waitFor(
                            "fixture chunk unloads",
                            () -> !world.isChunkLoaded(10, 10),
                            300,
                            () -> {
                                check(
                                        activeCount() == 0 && sourceCount() == 0,
                                        "chunk unload stops audio immediately");
                                loadFailure();
                            });
                });
    }

    private void loadFailure() {
        put(16, audio.replace("test.wav", "missing.wav"));
        waitFor(
                "invalid audio begins resolving",
                () -> activeCount() == 1,
                40,
                () ->
                        waitFor(
                                "failed load releases its source",
                                () -> activeCount() == 0 && sourceCount() == 0,
                                180,
                                () -> {
                                    Jukebox jukebox =
                                            (Jukebox) world.getBlockAt(16, 80, 16).getState();
                                    check(
                                            !jukebox.isPlaying()
                                                    && DiscDataUtil.read(jukebox.getRecord())
                                                            .isPresent(),
                                            "failed track stops redstone without deleting disc");
                                    cancelledHopper();
                                }));
    }

    private void cancelledHopper() {
        Jukebox jukebox = box(24, audio);
        var source = Bukkit.createInventory(null, 9);
        var event =
                new InventoryMoveItemEvent(
                        source, jukebox.getRecord(), jukebox.getInventory(), true);
        event.setCancelled(true);
        Bukkit.getPluginManager().callEvent(event);
        later(
                3,
                () -> {
                    check(
                            activeCount() == 0 && sourceCount() == 0,
                            "cancelled hopper event cannot start playback");
                    worldUnload();
                });
    }

    private void worldUnload() {
        World original = world;
        world = otherWorld;
        put(0, audio.replace("test.wav", "stall.wav"));
        waitFor(
                "custom world track starts",
                () -> activeCount() == 1,
                40,
                () -> {
                    check(Bukkit.unloadWorld(otherWorld, false), "custom world unloads");
                    check(
                            activeCount() == 0 && sourceCount() == 0,
                            "world unload releases all its audio");
                    world = original;
                    disable();
                });
    }

    private void disable() {
        put(48, audio.replace("test.wav", "slow.wav?phase=shutdown"));
        waitFor(
                "disable fixture starts",
                () -> activeCount() == 1 && Files.isRegularFile(Path.of(System.getProperty("lazodiscs.testShutdownRequest"))),
                200,
                () -> {
                    ServerSourceLine line = (ServerSourceLine) field(voice, "line");
                    Bukkit.getPluginManager().disablePlugin(plugin);
                    check(
                            activeCount() == 0 && line.getSources().isEmpty(),
                            "plugin disable releases all audio sources");
                    check(
                            getServer().getCommandMap().getCommand("lazodisc") == null,
                            "disable unregisters command aliases");
                    check(
                            ((Map<?, ?>) field(field(plugin, "commands"), "pending")).isEmpty(),
                            "plugin disable clears pending commands");
                    waitFor(
                            "plugin disable stops loader workers",
                            () -> Thread.getAllStackTraces().keySet().stream().noneMatch(
                                    thread -> thread.isAlive() && thread.getName().startsWith("LazoDiscs-Audio-Loader-")),
                            200,
                            () -> {
                                check(activeCount() == 0 && line.getSources().isEmpty(), "retired loaders cannot recreate a source");
                                finish(null);
                            });
                });
    }

    private Jukebox box(int coordinate, String url) {
        world.getChunkAt(coordinate >> 4, coordinate >> 4).load();
        var block = world.getBlockAt(coordinate, 80, coordinate);
        block.setType(Material.JUKEBOX);
        var jukebox = (Jukebox) block.getState();
        ItemStack item = new ItemStack(Material.MUSIC_DISC_CAT);
        DiscDataUtil.write(item, disc(url));
        jukebox.setRecord(item);
        jukebox.update();
        return (Jukebox) block.getState();
    }

    private void put(int coordinate, String url) {
        Jukebox jukebox = box(coordinate, url);
        Bukkit.getPluginManager()
                .callEvent(
                        new InventoryMoveItemEvent(
                                Bukkit.createInventory(null, 9),
                                jukebox.getRecord(),
                                jukebox.getInventory(),
                                true));
    }

    private CustomDiscData disc(String url) {
        return new CustomDiscData(url, "Fixture", 64, 1, UUID.randomUUID());
    }

    private int activeCount() {
        return ((Map<?, ?>) field(field(plugin, "playback"), "active")).size();
    }

    private Object currentPlayback() {
        var active = (Map<?, ?>) field(field(plugin, "playback"), "active");
        return active.values().stream().findFirst().orElse(null);
    }

    private boolean providedFrame(Object playback) {
        return playback != null && (Boolean) field(field(playback, "session"), "providedFrame");
    }

    private int sourceCount() {
        return ((ServerSourceLine) field(voice, "line")).getSources().size();
    }

    private static Object field(Object object, String name) {
        try {
            Field field = object.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(object);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void reject(String url, String label) {
        try {
            DiscDataUtil.validateUrl(url);
            throw new AssertionError(label + ": accepted " + url);
        } catch (IllegalArgumentException expected) {
            check(true, label);
        }
    }

    private void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        passed.add(message);
        getLogger().info("PASS " + message);
    }

    private void waitFor(
            String description, BooleanSupplier condition, int remaining, Checked next) {
        if (condition.getAsBoolean()) {
            check(true, description);
            guarded(next);
        } else if (remaining == 0) finish(new AssertionError("Timed out: " + description));
        else later(1, () -> waitFor(description, condition, remaining - 1, next));
    }

    private void later(long ticks, Checked action) {
        Bukkit.getScheduler().runTaskLater(this, () -> guarded(action), ticks);
    }

    private void guarded(Checked action) {
        if (!finished)
            try {
                action.run();
            } catch (Throwable error) {
                finish(error);
            }
    }

    private void finish(Throwable error) {
        if (finished) return;
        finished = true;
        if (error != null)
            getLogger().log(java.util.logging.Level.SEVERE, "Integration failed", error);
        try {
            Path output = Path.of(System.getProperty("lazodiscs.testResult"));
            String failure =
                    error == null
                            ? "null"
                            : "\""
                                    + error.toString()
                                            .replace("\\", "\\\\")
                                            .replace("\"", "\\\"")
                                            .replace("\n", " ")
                                    + "\"";
            Files.writeString(
                    output, "{\"passed\":" + passed.size() + ",\"failure\":" + failure + "}\n");
        } catch (Exception reportError) {
            getLogger()
                    .log(java.util.logging.Level.SEVERE, "Cannot write test result", reportError);
        }
        Bukkit.shutdown();
    }

    @FunctionalInterface
    private interface Checked {
        void run() throws Exception;
    }
}
