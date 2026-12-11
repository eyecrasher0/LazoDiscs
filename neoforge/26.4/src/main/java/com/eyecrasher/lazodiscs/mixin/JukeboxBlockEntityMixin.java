package com.eyecrasher.lazodiscs.mixin;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.eyecrasher.lazodiscs.access.LazoDiscJukeboxAccess;
import com.eyecrasher.lazodiscs.config.LazoDiscsConfig;
import com.eyecrasher.lazodiscs.data.DiscDataUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxBlockEntityMixin implements LazoDiscJukeboxAccess {
    @Unique private boolean lazodiscs$recordingFailed;
    @Unique private boolean lazodiscs$playerInsertion;
    @Unique private UUID lazodiscs$repeatRecording;
    @Unique private long lazodiscs$repeatAt;

    @Override
    public void lazodiscs$repeatAfter(UUID recording, long tick) {
        lazodiscs$repeatRecording = recording;
        lazodiscs$repeatAt = tick;
    }

    @Override
    public void lazodiscs$markRecordingFailed() {
        lazodiscs$recordingFailed = true;
        lazodiscs$repeatRecording = null;
    }

    @Override
    public boolean lazodiscs$handleRecordingTick(ServerLevel level) {
        if (lazodiscs$recordingFailed) return true;

        JukeboxBlockEntity jukebox = (JukeboxBlockEntity) (Object) this;
        BlockPos pos = jukebox.getBlockPos();
        if (lazodiscs$repeatRecording != null) {
            if (level.getGameTime() < lazodiscs$repeatAt) return true;
            UUID recording = lazodiscs$repeatRecording;
            lazodiscs$repeatRecording = null;
            if (level.getBlockEntity(pos) == jukebox && level.getBlockState(pos).is(Blocks.JUKEBOX)
                    && !LazoDiscs.playback().isPlayingAt(level, pos)) {
                DiscDataUtil.read(jukebox.getTheItem())
                        .filter(disc -> disc.id().equals(recording))
                        .ifPresent(disc -> {
                            boolean allowRepeat = !LazoDiscsConfig.REQUIRE_PERMISSION_FOR_PLAY.get();
                            if (JukeboxBlockEntity.isInPlaylistMode(level, pos)) {
                                lazodiscs$advancePlaylist(allowRepeat);
                            } else if (allowRepeat) {
                                LazoDiscs.playback().start(level, pos, disc, "track-loop");
                            }
                        });
            }
            return true;
        }

        if (!jukebox.getSongPlayer().isPlaying() && LazoDiscsConfig.REQUIRE_PERMISSION_FOR_PLAY.get()
                && DiscDataUtil.hasCustomDisc(jukebox.getTheItem())
                && JukeboxBlockEntity.isInPlaylistMode(level, pos)) {
            lazodiscs$advancePlaylist(false);
            return true;
        }
        return false;
    }

    @Override
    @Invoker("tryToAdvancePlaylist")
    public abstract void lazodiscs$advancePlaylist(boolean replayCurrent);

    @Inject(method = "tickWithRecord", at = @At("HEAD"), cancellable = true)
    private static void lazodiscs$deferPlaylistUntilAudioEnds(
            Level level, BlockPos pos, BlockState state, JukeboxBlockEntity jukebox, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel && jukebox instanceof LazoDiscJukeboxAccess access
                && access.lazodiscs$handleRecordingTick(serverLevel)) {
            ci.cancel();
        }
    }

    @Redirect(method = "onSongChanged", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/entity/JukeboxBlockEntity;tryToAdvancePlaylist(Z)V"),
            require = 1)
    private void lazodiscs$deferPlaylistUntilRecordingEnds(
            JukeboxBlockEntity jukebox, boolean replayCurrent) {
        // The playback manager advances recordings only after natural audio completion.
        if (!DiscDataUtil.hasCustomDisc(jukebox.getTheItem())) {
            lazodiscs$advancePlaylist(replayCurrent);
        }
    }

    @Inject(method = "setTheItem", at = @At("RETURN"))
    private void lazodiscs$setTheItem(ItemStack stack, CallbackInfo ci) {
        lazodiscs$recordingFailed = false;
        lazodiscs$repeatRecording = null;
        JukeboxBlockEntity self = (JukeboxBlockEntity) (Object) this;
        if (lazodiscs$playerInsertion && self.getLevel() instanceof ServerLevel level) {
            LazoDiscs.playback().onPlayerInserted(level, self.getBlockPos(), self.getTheItem());
        } else {
            lazodiscs$changed(self.getTheItem(), "setTheItem");
        }
    }

    @Inject(method = "popOutTheItem", at = @At("HEAD"))
    private void lazodiscs$popOutTheItem(CallbackInfo ci) {
        lazodiscs$stop("popOutTheItem");
    }

    @Inject(method = "loadAdditional", at = @At("RETURN"))
    private void lazodiscs$loadAdditional(ValueInput input, CallbackInfo ci) {
        lazodiscs$recordingFailed = false;
        lazodiscs$repeatRecording = null;
        lazodiscs$resync("loadAdditional");
    }

    @Inject(method = "preRemoveSideEffects", at = @At("HEAD"))
    private void lazodiscs$preRemoveSideEffects(BlockPos pos, BlockState state, CallbackInfo ci) {
        lazodiscs$stop("preRemoveSideEffects");
    }

    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void lazodiscs$setRemoved(CallbackInfo ci) {
        lazodiscs$stop("setRemoved");
    }

    private void lazodiscs$resync(String reason) {
        JukeboxBlockEntity self = (JukeboxBlockEntity) (Object) this;
        Level level = self.getLevel();
        BlockPos pos = self.getBlockPos();
        if (level instanceof ServerLevel serverLevel) {
            LazoDiscs.playback().resyncFromBlockEntity(serverLevel, pos, reason);
        }
    }

    private void lazodiscs$changed(ItemStack stack, String reason) {
        JukeboxBlockEntity self = (JukeboxBlockEntity) (Object) this;
        Level level = self.getLevel();
        BlockPos pos = self.getBlockPos();
        if (level instanceof ServerLevel serverLevel) {
            LazoDiscs.playback().onJukeboxItemChanged(serverLevel, pos, stack, reason);
        }
    }

    private void lazodiscs$stop(String reason) {
        lazodiscs$repeatRecording = null;
        JukeboxBlockEntity self = (JukeboxBlockEntity) (Object) this;
        Level level = self.getLevel();
        BlockPos pos = self.getBlockPos();
        if (level instanceof ServerLevel serverLevel) {
            LazoDiscs.playback().stopAt(serverLevel, pos, reason);
        }
    }

    @Override
    @Unique
    public void lazodiscs$setLazoDiscItem(ItemStack stack) {
        JukeboxBlockEntity self = (JukeboxBlockEntity) (Object) this;
        lazodiscs$playerInsertion = true;
        try {
            self.setTheItem(stack.copyWithCount(1));
        } finally {
            lazodiscs$playerInsertion = false;
        }
    }
}
