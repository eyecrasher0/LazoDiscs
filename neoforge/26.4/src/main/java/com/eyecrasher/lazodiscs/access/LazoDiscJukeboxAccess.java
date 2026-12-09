package com.eyecrasher.lazodiscs.access;

import net.minecraft.world.item.ItemStack;

public interface LazoDiscJukeboxAccess {
    void lazodiscs$setLazoDiscItem(ItemStack stack);

    void lazodiscs$advancePlaylist(boolean replayCurrent);

    boolean lazodiscs$recordingFailed();

    void lazodiscs$markRecordingFailed();
}
