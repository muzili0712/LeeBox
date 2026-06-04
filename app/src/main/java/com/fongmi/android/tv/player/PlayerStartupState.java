package com.fongmi.android.tv.player;

import androidx.media3.common.Player;

final class PlayerStartupState {

    private PlayerStartupState() {
    }

    static boolean shouldKeepTimeout(int playbackState) {
        return playbackState == Player.STATE_IDLE || playbackState == Player.STATE_BUFFERING;
    }
}
