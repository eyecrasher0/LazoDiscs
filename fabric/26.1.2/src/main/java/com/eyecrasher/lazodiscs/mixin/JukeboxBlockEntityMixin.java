package com.eyecrasher.lazodiscs.mixin;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.eyecrasher.lazodiscs.access.LazoDiscJukeboxAccess;
import com.eyecrasher.lazodiscs.data.DiscDataUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxBlockEntityMixin implements LazoDiscJukeboxAccess {
    @Override
    public void lazodiscs$clearCarrier() {
        JukeboxBlockEntity jukebox = (JukeboxBlockEntity) (Object) this;
        if (jukebox.getLevel() instanceof ServerLevel level) {
            jukebox.getSongPlayer().stop(level, jukebox.getBlockState());
        }
    }

    @Inject(method = "setTheItem", at = @At("HEAD"), cancellable = true, require = 1)
    private void lazodiscs$insertWithoutCarrier(ItemStack stack, CallbackInfo ci) {
        JukeboxBlockEntity jukebox = (JukeboxBlockEntity) (Object) this;
        if (!(jukebox.getLevel() instanceof ServerLevel) || !DiscDataUtil.hasCustomDisc(stack)) return;
        lazodiscs$setLazoDiscItem(stack);
        lazodiscs$changed(jukebox.getItem(0), "silent-insertion");
        ci.cancel();
    }

    @Inject(method = "canTakeItem", at = @At("HEAD"), cancellable = true, require = 1)
    private void lazodiscs$holdPlayingDisc(
            Container target, int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        BlockEntity jukebox = (BlockEntity) (Object) this;
        if (jukebox.getLevel() instanceof ServerLevel level
                && DiscDataUtil.hasCustomDisc(stack)
                && LazoDiscs.playback().isPlayingAt(level, jukebox.getBlockPos())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setTheItem", at = @At("RETURN"))
    private void lazodiscs$setTheItem(ItemStack stack, CallbackInfo ci) {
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
        Level level = self.getLevel();
        BlockPos pos = self.getBlockPos();

        if (level != null) {
            // This version has a vanilla silent setter; do not invoke startPlaying().
            self.setSongItemWithoutPlaying(stack.copyWithCount(1));
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof JukeboxBlock
                    && !state.getValue(JukeboxBlock.HAS_RECORD)) {
                level.setBlock(pos, state.setValue(JukeboxBlock.HAS_RECORD, true), 3);
            }

            self.setChanged();
        }
    }
}
