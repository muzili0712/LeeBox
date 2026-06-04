package com.fongmi.android.tv.player;

public final class PlayerVideoState {

    private PlayerVideoState() {
    }

    public static boolean hasRenderableVideo(boolean hasVideoTrack, int videoWidth, int videoHeight) {
        return hasVideoTrack || (videoWidth > 0 && videoHeight > 0);
    }
}
