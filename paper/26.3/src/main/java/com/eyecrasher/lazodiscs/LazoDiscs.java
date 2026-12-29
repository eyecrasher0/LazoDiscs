package com.eyecrasher.lazodiscs;

import com.eyecrasher.lazodiscs.command.LazoDiscsCommands;
import com.eyecrasher.lazodiscs.config.LazoDiscsConfig;
import com.eyecrasher.lazodiscs.paper.JukeboxPlaybackManager;
import com.eyecrasher.lazodiscs.text.LazoDiscsText;
import com.eyecrasher.lazodiscs.voice.AudioLoadExecutor;
import com.eyecrasher.lazodiscs.voice.LavaPcmFeeder;
import com.eyecrasher.lazodiscs.voice.LazoDiscsVoiceAddon;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.java.JavaPlugin;
import org.slf4j.Logger;

import su.plo.voice.api.server.PlasmoVoiceServer;

import java.util.List;

public final class LazoDiscs extends JavaPlugin {
    public static final Logger LOGGER = com.eyecrasher.lazodiscs.voice.AudioLogs.getLogger("LazoDiscs");
    private final LazoDiscsVoiceAddon voice = new LazoDiscsVoiceAddon(this);
    private JukeboxPlaybackManager playback;
    private LazoDiscsCommands commands;
    private volatile boolean stopping;
    private Command rootCommand;

    @Override
    public void onLoad() {
        LazoDiscsConfig.load(this);
        LazoDiscsText.reload();
        PlasmoVoiceServer.getAddonsLoader().load(voice);
    }

    @Override
    public void onEnable() {
        playback = new JukeboxPlaybackManager(this, voice);
        commands = new LazoDiscsCommands(this);
        getServer().getPluginManager().registerEvents(playback, this);
        getServer().getPluginManager().registerEvents(commands, this);
        String alias = LazoDiscsConfig.COMMAND_ALIAS.get();
        rootCommand =
                new Command(
                        alias,
                        "Record music discs",
                        "/" + alias,
                        alias.equals("lazodisc") ? List.of() : List.of("lazodisc")) {
                    @Override
                    public boolean execute(CommandSender sender, String label, String[] args) {
                        if (stopping) return false;
                        commands.execute(sender, args);
                        return true;
                    }

                    @Override
                    public List<String> tabComplete(
                            CommandSender sender, String label, String[] args) {
                        if (stopping) return List.of();
                        return List.copyOf(commands.suggest(sender, args));
                    }
                };
        getServer().getCommandMap().register("lazodiscs", rootCommand);
        getServer().getScheduler().runTask(this, playback::resumeLoadedChunks);
        int interval = LazoDiscsConfig.VALIDATION_INTERVAL_TICKS.get();
        getServer().getScheduler().runTaskTimer(this, playback::validate, interval, interval);
        LOGGER.info("LazoDiscs Paper enabled; command /{}", LazoDiscsConfig.COMMAND_ALIAS.get());
    }

    @Override
    public void onDisable() {
        stopping = true;
        if (rootCommand != null) {
            var map = getServer().getCommandMap();
            var known = map.getKnownCommands();
            // Paper's Brigadier-backed map supports remove(key), but not iterator.remove().
            var aliases =
                    known.entrySet().stream()
                            .filter(entry -> entry.getValue() == rootCommand)
                            .map(java.util.Map.Entry::getKey)
                            .toList();
            aliases.forEach(known::remove);
            rootCommand.unregister(map);
        }
        if (commands != null) commands.shutdown();
        if (playback != null) playback.close();
        AudioLoadExecutor.shutdownNow();
        // Do not initialize the audio engine just to stop an unused plugin.
        if (voice.hasLoadedAudio()) LavaPcmFeeder.shutdown();
        PlasmoVoiceServer.getAddonsLoader().unload(voice);
    }

    /** Network/audio callbacks never inspect or mutate Bukkit state off the server thread. */
    public void onMain(Runnable action) {
        onMain(1, action);
    }

    public void onRegion(Location location, long ticks, Runnable action) {
        onMain(ticks, action);
    }

    private void onMain(long ticks, Runnable action) {
        if (stopping || !isEnabled()) return;
        try {
            getServer()
                    .getScheduler()
                    .runTaskLater(
                            this,
                            () -> {
                                if (!stopping) action.run();
                            },
                            ticks);
        } catch (IllegalPluginAccessException ignored) {
            // Plugin was disabled between the enabled check and scheduling.
        }
    }

    public void markAudioUsed() {
        voice.markAudioUsed();
    }

    public void voiceStopped() {
        onMain(
                () -> {
                    if (playback != null) playback.stopAll();
                });
    }
}
