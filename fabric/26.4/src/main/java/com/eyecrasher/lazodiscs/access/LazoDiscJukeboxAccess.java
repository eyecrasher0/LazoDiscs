package com.eyecrasher.lazodiscs.access;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public interface LazoDiscJukeboxAccess {
    void lazodiscs$setLazoDiscItem(ItemStack stack);

    void lazodiscs$advancePlaylist(boolean replayCurrent);

    boolean lazodiscs$handleRecordingTick(ServerLevel level);

    void lazodiscs$repeatAfter(UUID recording, long tick);

    void lazodiscs$markRecordingFailed();
}
