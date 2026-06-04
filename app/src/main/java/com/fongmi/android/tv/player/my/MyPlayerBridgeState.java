package com.fongmi.android.tv.player.my;

import androidx.media3.common.Player;

final class MyPlayerBridgeState {

    private MyPlayerBridgeState() {
    }

    static int media3CompatiblePlaybackState(int playbackState, boolean hasMediaItem) {
        if (hasMediaItem) return playbackState;
        return playbackState == Player.STATE_ENDED ? Player.STATE_ENDED : Player.STATE_IDLE;
    }

    static boolean canStartPendingRequest(boolean startPending, boolean hasRequest, boolean hasSurface) {
        return startPending && hasRequest && hasSurface;
    }

    static boolean hasUsableSurfaceSize(boolean hasSurface, int width, int height) {
        return hasSurface && width > 0 && height > 0;
    }
}
