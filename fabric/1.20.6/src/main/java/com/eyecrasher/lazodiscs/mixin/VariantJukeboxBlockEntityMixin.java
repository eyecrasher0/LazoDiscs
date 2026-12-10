package com.eyecrasher.lazodiscs.mixin;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.eyecrasher.lazodiscs.access.LazoDiscJukeboxAccess;
import com.eyecrasher.lazodiscs.data.DiscDataUtil;

import de.pnku.mjnv.block.MoreJukeboxVariantBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(MoreJukeboxVariantBlockEntity.class)
public abstract class VariantJukeboxBlockEntityMixin implements LazoDiscJukeboxAccess {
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

    @Shadow(remap = false)
    public abstract void setRecordWithoutPlaying(ItemStack stack);

    @Inject(method = "setTheItem", at = @At("HEAD"), cancellable = true)
    private void lazodiscs$insert(ItemStack stack, CallbackInfo ci) {
        if (!DiscDataUtil.hasCustomDisc(stack)
                || !(((BlockEntity) (Object) this).getLevel() instanceof ServerLevel)) return;
        lazodiscs$setLazoDiscItem(stack);
        lazodiscs$resync("variant-insertion");
        ci.cancel();
    }

    @Inject(method = "setTheItem", at = @At("RETURN"))
    private void lazodiscs$changed(ItemStack stack, CallbackInfo ci) {
        lazodiscs$resync("variant-slot-change");
    }

    @Inject(method = "splitTheItem", at = @At("RETURN"))
    private void lazodiscs$removed(int count, CallbackInfoReturnable<ItemStack> cir) {
        if (!cir.getReturnValue().isEmpty()) lazodiscs$resync("variant-extraction");
    }

    @Inject(method = "loadAdditional", at = @At("RETURN"))
    private void lazodiscs$loaded(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        lazodiscs$resync("variant-load");
    }

    @Override
    public void lazodiscs$setLazoDiscItem(ItemStack stack) {
        BlockEntity jukebox = (BlockEntity) (Object) this;
        if (!(jukebox.getLevel() instanceof ServerLevel level)) return;
        setRecordWithoutPlaying(stack.copyWithCount(1));
        var pos = jukebox.getBlockPos();
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof JukeboxBlock && !state.getValue(JukeboxBlock.HAS_RECORD)) {
            level.setBlock(pos, state.setValue(JukeboxBlock.HAS_RECORD, true), 3);
        }
    }

    @Unique
    private void lazodiscs$resync(String reason) {
        BlockEntity jukebox = (BlockEntity) (Object) this;
        if (jukebox.getLevel() instanceof ServerLevel level) {
            LazoDiscs.playback().resyncFromBlockEntity(level, jukebox.getBlockPos(), reason);
        }
    }
}
