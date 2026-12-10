package com.eyecrasher.lazodiscs.server;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.eyecrasher.lazodiscs.access.LazoDiscJukeboxAccess;
import com.eyecrasher.lazodiscs.compat.SablePositionCompat;
import com.eyecrasher.lazodiscs.config.LazoDiscsConfig;
import com.eyecrasher.lazodiscs.data.CustomDiscData;
import com.eyecrasher.lazodiscs.data.DiscDataUtil;
import com.eyecrasher.lazodiscs.voice.PlasmoVoiceBridge;
import com.eyecrasher.lazodiscs.voice.PlayingVoiceSource;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class JukeboxPlaybackManager {
    public static final JukeboxPlaybackManager INSTANCE = new JukeboxPlaybackManager();

    private final Map<SourceKey, ActiveJukeboxSource> active = new ConcurrentHashMap<>();

    private final Map<SourceKey, PendingLoop> pendingLoops = new ConcurrentHashMap<>();

    private record PendingLoop(UUID recording, long readyAt) {}

    private JukeboxPlaybackManager() {}

    public void onJukeboxItemChanged(
            ServerLevel level, BlockPos pos, ItemStack newStack, String reason) {
        onJukeboxItemChanged(level, pos, newStack, reason, false);
    }

    public void onPlayerInserted(ServerLevel level, BlockPos pos, ItemStack newStack) {
        onJukeboxItemChanged(level, pos, newStack, "lazodiscsInsert", true);
    }

    private void onJukeboxItemChanged(
            ServerLevel level, BlockPos pos, ItemStack newStack, String reason, boolean playerAuthorized) {
        ActiveJukeboxSource retired = retireAt(level, pos, reason + ":before-change");
        if (retired != null && newStack.isEmpty()) {
            // Setter callbacks run after vanilla has stored the new item.
            com.eyecrasher.lazodiscs.voice.PlaybackProbe.emptySlot(retired.disc().id());
        }

        DiscDataUtil.read(newStack)
                .ifPresent(
                        disc -> {
                            if (!isValidJukebox(level, pos)) return;
                            if (playerAuthorized) {
                                startPlayback(level, pos, disc, reason);
                            } else {
                                start(level, pos, disc, reason);
                            }
                        });
    }

    public void resyncFromBlockEntity(ServerLevel level, BlockPos pos, String reason) {
        if (!(level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukebox)) {
            stopAt(level, pos, reason + ":no-be");
            return;
        }

        ItemStack stack = jukebox.getTheItem();
        if (DiscDataUtil.hasCustomDisc(stack)) {
            onJukeboxItemChanged(level, pos, stack, reason);
        } else {
            ActiveJukeboxSource retired = retireAt(level, pos, reason + ":not-custom-disc");
            if (retired != null && stack.isEmpty()) {
                com.eyecrasher.lazodiscs.voice.PlaybackProbe.emptySlot(retired.disc().id());
            }
        }
    }

    public void start(ServerLevel level, BlockPos pos, CustomDiscData disc, String reason) {
        if (LazoDiscsConfig.REQUIRE_PERMISSION_FOR_PLAY.get()) {
            if (!isPlayingAt(level, pos)) {
                clearCarrier(level, pos);
                VanillaRecordStopper.stopAt(level, pos);
            }
            return;
        }
        startPlayback(level, pos, disc, reason);
    }

    public boolean isPlayingAt(ServerLevel level, BlockPos pos) {
        return active.containsKey(new SourceKey(level.dimension(), pos));
    }

    private void startPlayback(ServerLevel level, BlockPos pos, CustomDiscData disc, String reason) {
        SourceKey sourceKey = new SourceKey(level.dimension(), pos.immutable());
        ActiveJukeboxSource existing = active.get(sourceKey);

        // Sable sub-level safety gate: admins can disable playback on moving platforms.
        if (SablePositionCompat.isProbablySubLevel(pos)
                && !LazoDiscsConfig.ALLOW_PLAYBACK_ON_SABLE_PLATFORMS.get()) {
            LazoDiscs.LOGGER.info(
                    "Refusing to start LazoDisc '{}' at {} — block is on a Sable sub-level "
                            + "and allowPlaybackOnSablePlatforms is disabled in config.",
                    disc.title(),
                    pos.toShortString());
            VanillaRecordStopper.stopAt(level, pos);
            return;
        }

        if (existing != null && existing.disc().equals(disc)) {
            LazoDiscs.LOGGER.debug(
                    "Ignoring duplicate LazoDisc start for '{}' at {} ({})",
                    disc.title(),
                    pos.toShortString(),
                    reason);
            VanillaRecordStopper.stopAt(level, pos);
            return;
        }

        ActiveJukeboxSource old = active.remove(sourceKey);
        if (old != null) {
            try {
                old.stop();
            } catch (Throwable e) {
                LazoDiscs.LOGGER.warn(
                        "Failed to stop old LazoDisc at {}: {}", pos.toShortString(), e.toString());
            }
        }

        clearCarrier(level, pos);
        try {
            Vec3 center = Vec3.atCenterOf(pos);
            Vec3 projected = SablePositionCompat.projectJukeboxCenter(level, pos);
            boolean dynamicPosition =
                    SablePositionCompat.isProbablySubLevel(pos)
                            || projected.distanceToSqr(center) > 0.0001D;

            var sourceRef = new java.util.concurrent.atomic.AtomicReference<PlayingVoiceSource>();
            var earlyCompletion = new java.util.concurrent.atomic.AtomicReference<Boolean>();
            var source =
                    PlasmoVoiceBridge.INSTANCE.startObservedStaticSource(
                            level,
                            pos,
                            disc,
                            completed -> {
                                PlayingVoiceSource registered = sourceRef.get();
                                if (registered == null) {
                                    earlyCompletion.set(completed);
                                } else {
                                    finishAt(level, pos, registered, completed);
                                }
                            });
            sourceRef.set(source);
            active.put(
                    sourceKey,
                    new ActiveJukeboxSource(
                            disc,
                            source,
                            new java.util.concurrent.atomic.AtomicBoolean(dynamicPosition)));
            Boolean completed = earlyCompletion.get();
            if (completed != null) {
                finishAt(level, pos, source, completed);
                return;
            }
            // Stop vanilla record sound that may have started from the original music disc.
            VanillaRecordStopper.stopAt(level, pos);
            LazoDiscs.LOGGER.info(
                    "Started LazoDisc '{}' at {} ({}, dynamicPosition={})",
                    disc.title(),
                    pos.toShortString(),
                    reason,
                    dynamicPosition);
        } catch (Throwable e) {
            LazoDiscs.LOGGER.warn(
                    "Failed to start LazoDisc at {}: {}", pos.toShortString(), e.toString());
        }
    }

    private void finishAt(
            ServerLevel level, BlockPos pos, PlayingVoiceSource source, boolean completed) {
        SourceKey sourceKey = new SourceKey(level.dimension(), pos.immutable());
        ActiveJukeboxSource current = active.get(sourceKey);
        if (current == null || current.source() != source) {
            return;
        }
        if (active.remove(sourceKey, current)) {
            LazoDiscs.LOGGER.info(
                    "Finished LazoDisc '{}' at {} ({})",
                    current.disc().title(),
                    pos.toShortString(),
                    completed ? "track-ended" : "playback-failed");
            if (!completed || LazoDiscsConfig.REQUIRE_PERMISSION_FOR_PLAY.get()) return;
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos.below()) instanceof HopperBlockEntity) {
                // A just-used hopper can wait up to eight ticks before its next transfer.
                pendingLoops.put(sourceKey, new PendingLoop(current.disc().id(), level.getGameTime() + 9));
            } else {
                resumeRecording(level, pos, current.disc().id());
            }
        }
    }

    private void resumeRecording(ServerLevel level, BlockPos pos, UUID recording) {
        if (!level.hasChunkAt(pos) || isPlayingAt(level, pos)) return;
        if (!isValidJukebox(level, pos)
                || !(level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukebox)) return;
        DiscDataUtil.read(jukebox.getTheItem())
                .filter(disc -> disc.id().equals(recording))
                .ifPresent(disc -> start(level, pos, disc, "track-loop"));
    }

    private void clearCarrier(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof LazoDiscJukeboxAccess access) {
            access.lazodiscs$clearCarrier();
        }
    }

    private void resumePendingLoops(ServerLevel level) {
        var iterator = pendingLoops.entrySet().iterator();
        long now = level.getGameTime();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            SourceKey key = entry.getKey();
            PendingLoop loop = entry.getValue();
            if (!key.dimension().equals(level.dimension()) || loop.readyAt() > now) continue;
            iterator.remove();
            resumeRecording(level, key.pos(), loop.recording());
        }
    }

    public void stopAt(ServerLevel level, BlockPos pos, String reason) {
        retireAt(level, pos, reason);
    }

    private ActiveJukeboxSource retireAt(ServerLevel level, BlockPos pos, String reason) {
        SourceKey key = new SourceKey(level.dimension(), pos.immutable());
        pendingLoops.remove(key);
        ActiveJukeboxSource old = active.remove(key);
        if (old == null) return null;
        try {
            old.stop();
        } catch (Throwable error) {
            LazoDiscs.LOGGER.warn("Failed to stop LazoDisc at {}", pos.toShortString(), error);
            return null;
        }
        LazoDiscs.LOGGER.info("Stopped LazoDisc at {} ({})", pos.toShortString(), reason);
        return old;
    }

    public void stopChunk(ServerLevel level, ChunkPos chunkPos, String reason) {
        pendingLoops.keySet().removeIf(key -> key.dimension().equals(level.dimension())
                && ChunkPos.containing(key.pos()).equals(chunkPos));
        Iterator<Map.Entry<SourceKey, ActiveJukeboxSource>> it = active.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<SourceKey, ActiveJukeboxSource> e = it.next();
            SourceKey key = e.getKey();
            if (key.dimension().equals(level.dimension())
                    && ChunkPos.containing(key.pos()).equals(chunkPos)) {
                it.remove();
                try {
                    e.getValue().stop();
                } catch (Throwable ex) {
                    LazoDiscs.LOGGER.warn(
                            "Failed to stop LazoDisc during chunk unload: {}", ex.toString());
                }
            }
        }
    }

    public void tickLevel(ServerLevel level) {
        if (!pendingLoops.isEmpty()) resumePendingLoops(level);
        // Not a world scan: only already-playing LazoDiscs are updated.
        // Normal world jukeboxes are static; only Sable/sub-level sources need repeated position
        // updates.
        long gameTime = level.getGameTime();
        int validationInterval = Math.max(1, LazoDiscsConfig.VALIDATION_INTERVAL_TICKS.get());
        boolean validate = gameTime % validationInterval == 0;

        Iterator<Map.Entry<SourceKey, ActiveJukeboxSource>> it = active.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<SourceKey, ActiveJukeboxSource> e = it.next();
            SourceKey key = e.getKey();
            if (!key.dimension().equals(level.dimension())) continue;

            if (validate && !isStillValidCustomJukebox(level, key.pos())) {
                it.remove();
                e.getValue().stop();
                continue;
            }

            ActiveJukeboxSource activeSource = e.getValue();
            // Re-check sub-level status: a jukebox that started as a normal block may have
            // been swept into a Sable sub-level by the Physics Assembler.
            if (!activeSource.dynamicPosition().get()
                    && SablePositionCompat.isProbablySubLevel(key.pos())) {
                activeSource.markDynamicPosition();
            }
            if (activeSource.isDynamicPosition()) {
                // Moving Sable / Create Aeronautics assemblies must update every tick, otherwise
                // the Plasmo source audibly lags behind the flying platform.
                Vec3 projected = SablePositionCompat.projectJukeboxCenter(level, key.pos());
                activeSource.updatePosition(level, projected);
            }
        }
    }

    /**
     * Called from SablePhysicsEvents after every Sable physics step (~60 Hz) for low-latency
     * position updates on moving platforms.
     */
    public void onSablePostPhysicsTick(ServerLevel level) {
        if (active.isEmpty()) return;
        for (Map.Entry<SourceKey, ActiveJukeboxSource> e : active.entrySet()) {
            SourceKey key = e.getKey();
            if (!key.dimension().equals(level.dimension())) continue;
            ActiveJukeboxSource activeSource = e.getValue();
            if (!activeSource.isDynamicPosition()) {
                if (!SablePositionCompat.isProbablySubLevel(key.pos())) continue;
                activeSource.markDynamicPosition();
            }
            try {
                Vec3 projected = SablePositionCompat.projectJukeboxCenter(level, key.pos());
                activeSource.updatePosition(level, projected);
            } catch (Throwable t) {
                LazoDiscs.LOGGER.debug(
                        "SablePostPhysicsTick position update failed: {}", t.toString());
            }
        }
    }

    public void stopAll(String reason) {
        pendingLoops.clear();
        for (ActiveJukeboxSource source : active.values()) {
            try {
                source.stop();
            } catch (Throwable e) {
                LazoDiscs.LOGGER.warn("Failed to stop LazoDisc during stopAll: {}", e.toString());
            }
        }
        active.clear();
        LazoDiscs.LOGGER.info("Stopped all LazoDisc sources ({})", reason);
    }

    public void pruneInvalid(ServerLevel level) {
        // This is NOT a world scan. It only validates already-active sources.
        Iterator<Map.Entry<SourceKey, ActiveJukeboxSource>> it = active.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<SourceKey, ActiveJukeboxSource> e = it.next();
            SourceKey key = e.getKey();
            if (!key.dimension().equals(level.dimension())) continue;
            if (!isStillValidCustomJukebox(level, key.pos())) {
                it.remove();
                e.getValue().stop();
            }
        }
    }

    private boolean isStillValidCustomJukebox(ServerLevel level, BlockPos pos) {
        if (!isValidJukebox(level, pos)) return false;
        return level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukebox
                && DiscDataUtil.hasCustomDisc(jukebox.getTheItem());
    }

    private boolean isValidJukebox(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof JukeboxBlock
                && level.getBlockEntity(pos) instanceof JukeboxBlockEntity;
    }
}
