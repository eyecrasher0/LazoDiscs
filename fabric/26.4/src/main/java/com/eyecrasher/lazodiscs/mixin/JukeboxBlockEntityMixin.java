package com.eyecrasher.lazodiscs.mixin;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.eyecrasher.lazodiscs.access.LazoDiscJukeboxAccess;
import com.eyecrasher.lazodiscs.data.DiscDataUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxBlockEntityMixin implements LazoDiscJukeboxAccess {
    @Unique private boolean lazodiscs$recordingFailed;

    @Override
    public boolean lazodiscs$recordingFailed() {
        return lazodiscs$recordingFailed;
    }

    @Override
    public void lazodiscs$markRecordingFailed() {
        lazodiscs$recordingFailed = true;
    }

    @Override
    @Invoker("tryToAdvancePlaylist")
    public abstract void lazodiscs$advancePlaylist(boolean replayCurrent);

    @Inject(method = "tickWithRecord", at = @At("HEAD"), cancellable = true)
    private static void lazodiscs$deferPlaylistUntilAudioEnds(
            Level level, BlockPos pos, BlockState state, JukeboxBlockEntity jukebox, CallbackInfo ci) {
        // A failed recording stays idle, even in a playlist with an empty chest.
        if (level instanceof ServerLevel && jukebox instanceof LazoDiscJukeboxAccess access
                && access.lazodiscs$recordingFailed()) {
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
        JukeboxBlockEntity self = (JukeboxBlockEntity) (Object) this;
        lazodiscs$changed(self.getTheItem(), "setTheItem");
    }

    @Inject(method = "popOutTheItem", at = @At("HEAD"))
    private void lazodiscs$popOutTheItem(CallbackInfo ci) {
        lazodiscs$stop("popOutTheItem");
    }

    // ContainerSingleItem's inherited removal helpers delegate here.
    // A no-op removal must not stop or rewind an already-playing custom disc.
    @Inject(method = "splitTheItem", at = @At("RETURN"))
    private void lazodiscs$splitTheItem(int count, CallbackInfoReturnable<ItemStack> cir) {
        if (!cir.getReturnValue().isEmpty()) {
            JukeboxBlockEntity self = (JukeboxBlockEntity) (Object) this;
            lazodiscs$changed(self.getTheItem(), "splitTheItem");
        }
    }

    @Inject(method = "loadAdditional", at = @At("RETURN"))
    private void lazodiscs$loadAdditional(ValueInput input, CallbackInfo ci) {
        lazodiscs$recordingFailed = false;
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
        self.setTheItem(stack.copyWithCount(1));
    }
}
