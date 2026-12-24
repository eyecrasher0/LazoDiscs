package com.eyecrasher.lazodiscs.event;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.eyecrasher.lazodiscs.LazoDiscsServerBootstrap;

import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class LazoDiscsLifecycleEvents {
    private LazoDiscsLifecycleEvents() {}

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        // This fires for the integrated singleplayer server too.
        LazoDiscs.setCurrentServer(event.getServer());
        LazoDiscsServerBootstrap.loadPlasmoAddon();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        if (event.getServer().isDedicatedServer()) stopConfigWatcherAfter(Thread.currentThread());
        com.eyecrasher.lazodiscs.voice.AudioLoadExecutor.shutdownNow();
        // Allows starting another singleplayer world in the same client session.
        LazoDiscsServerBootstrap.resetForIntegratedServer();
        LazoDiscs.setCurrentServer(null);
    }

    /**
     * Forge 51 ships NightConfig 3.7.3, whose config watcher starts a non-daemon thread. It keeps
     * the process alive after the server stops. Wait for Forge to finish with its own configs.
     */
    private static void stopConfigWatcherAfter(Thread serverThread) {
        Thread thread =
                new Thread(
                        () -> {
                            try {
                                serverThread.join();
                                com.electronwill.nightconfig.core.file.FileWatcher.defaultInstance()
                                        .stop();
                            } catch (InterruptedException stopped) {
                                Thread.currentThread().interrupt();
                            }
                        },
                        "LazoDiscs-Config-Watcher-Stop");
        thread.start();
    }
}
