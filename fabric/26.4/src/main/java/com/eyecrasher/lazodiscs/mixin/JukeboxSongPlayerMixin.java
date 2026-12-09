package com.eyecrasher.lazodiscs.mixin;

import com.eyecrasher.lazodiscs.data.DiscDataUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(JukeboxSongPlayer.class)
public abstract class JukeboxSongPlayerMixin {
    @Shadow @Final private BlockPos blockPos;

    @Redirect(method = "play", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/LevelAccessor;levelEvent(Lnet/minecraft/world/entity/Entity;ILnet/minecraft/core/BlockPos;I)V"),
            require = 1)
    private void lazodiscs$omitCarrierSound(
            LevelAccessor level, Entity player, int event, BlockPos pos, int data) {
        // Keep the native song state, redstone output and change notification.
        if (!lazodiscs$hasRecording(level)) {
            level.levelEvent(player, event, pos, data);
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/JukeboxSong;hasFinished(J)Z"), require = 1)
    private boolean lazodiscs$useRecordingDuration(
            JukeboxSong song, long ticks, LevelAccessor level) {
        return song.hasFinished(ticks) && !lazodiscs$hasRecording(level);
    }

    @Unique
    private boolean lazodiscs$hasRecording(LevelAccessor level) {
        return level instanceof ServerLevel server
                && server.getBlockEntity(blockPos) instanceof JukeboxBlockEntity jukebox
                && DiscDataUtil.hasCustomDisc(jukebox.getTheItem());
    }
}
