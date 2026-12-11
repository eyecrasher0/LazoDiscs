package com.eyecrasher.lazodiscs.mixin;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.eyecrasher.lazodiscs.access.LazoDiscJukeboxAccess;
import com.eyecrasher.lazodiscs.data.DiscDataUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxBlockEntityMixin implements LazoDiscJukeboxAccess {
    @Invoker("stopPlaying")
    public abstract void lazodiscs$stopPlaying();

    @Override
    public void lazodiscs$clearCarrier() {
        JukeboxBlockEntity jukebox = (JukeboxBlockEntity) (Object) this;
        if (jukebox.getLevel() instanceof ServerLevel && jukebox.isRecordPlaying()) {
            lazodiscs$stopPlaying();
        }
    }

    @Inject(method = "setItem", at = @At("HEAD"), cancellable = true, require = 1)
    private void lazodiscs$insertWithoutCarrier(int slot, ItemStack stack, CallbackInfo ci) {
        JukeboxBlockEntity jukebox = (JukeboxBlockEntity) (Object) this;
        if (slot != 0 || !(jukebox.getLevel() instanceof ServerLevel) || !DiscDataUtil.hasCustomDisc(stack)) return;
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

    @Inject(method = "setItem", at = @At("RETURN"))
    private void lazodiscs$setItem(int slot, ItemStack stack, CallbackInfo ci) {
        if (slot == 0) lazodiscs$changed(stack, "setItem");
    }

    @Inject(method = "popOutRecord", at = @At("HEAD"))
    private void lazodiscs$popOutRecord(CallbackInfo ci) {
        lazodiscs$stop("popOutRecord");
    }

    @Inject(method = "removeItem", at = @At("HEAD"))
    private void lazodiscs$removeItem(
            int slot,
            int count,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<ItemStack> cir) {
        lazodiscs$stop("removeItem");
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void lazodiscs$load(CompoundTag tag, CallbackInfo ci) {
        lazodiscs$resync("load");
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

        self.setRecordWithoutPlaying(stack.copyWithCount(1));

        if (level != null) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof JukeboxBlock
                    && !state.getValue(JukeboxBlock.HAS_RECORD)) {
                level.setBlock(pos, state.setValue(JukeboxBlock.HAS_RECORD, true), 3);
            }

            self.setChanged();
        }
    }
}
