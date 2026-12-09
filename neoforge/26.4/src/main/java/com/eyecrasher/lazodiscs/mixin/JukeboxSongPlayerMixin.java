package com.eyecrasher.lazodiscs.mixin;

import com.eyecrasher.lazodiscs.data.DiscDataUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JukeboxSongPlayer.class)
public abstract class JukeboxSongPlayerMixin {
    @Shadow @Final private BlockPos blockPos;

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void lazodiscs$playRecordedDiscSilently(
            LevelAccessor world, Holder<JukeboxSong> song, CallbackInfo ci) {
        if (world instanceof ServerLevel level
                && level.getBlockEntity(blockPos) instanceof JukeboxBlockEntity jukebox
                && DiscDataUtil.hasCustomDisc(jukebox.getTheItem())) {
            ((JukeboxSongPlayer) (Object) this).stop(level, jukebox.getBlockState());
            ci.cancel();
        }
    }
}
