package com.fongmi.android.tv.player.my;

import androidx.media3.common.VideoSize;

public class MyPlayerVideoSize {

    private static final int VLC_ORIENTATION_LEFT_TOP = 4;
    private static final int VLC_ORIENTATION_RIGHT_BOTTOM = 7;

    private MyPlayerVideoSize() {
    }

    public static VideoSize from(int width, int height, int sarNum, int sarDen) {
        if (width <= 0 || height <= 0) return VideoSize.UNKNOWN;
        return new VideoSize(width, height, pixelWidthHeightRatio(sarNum, sarDen));
    }

    public static VideoSize fromVlc(int width, int height, int sarNum, int sarDen, int orientation) {
        if (width <= 0 || height <= 0) return VideoSize.UNKNOWN;
        float ratio = pixelWidthHeightRatio(sarNum, sarDen);
        if (!isVlcRotated(orientation)) return new VideoSize(width, height, ratio);
        return new VideoSize(height, width, ratio > 0 ? 1f / ratio : 1f);
    }

    public static int displayWidth(VideoSize size) {
        if (!isKnown(size)) return 0;
        return Math.max(1, Math.round(size.width * pixelWidthHeightRatio(size)));
    }

    public static int displayHeight(VideoSize size) {
        return isKnown(size) ? size.height : 0;
    }

    public static float displayAspectRatio(VideoSize size) {
        int width = displayWidth(size);
        int height = displayHeight(size);
        return width > 0 && height > 0 ? (float) width / height : 0f;
    }

    public static boolean isKnown(VideoSize size) {
        return size != null && size.width > 0 && size.height > 0;
    }

    private static float pixelWidthHeightRatio(int sarNum, int sarDen) {
        return sarNum > 0 && sarDen > 0 ? (float) sarNum / sarDen : 1f;
    }

    private static float pixelWidthHeightRatio(VideoSize size) {
        return size.pixelWidthHeightRatio > 0 ? size.pixelWidthHeightRatio : 1f;
    }

    private static boolean isVlcRotated(int orientation) {
        return orientation >= VLC_ORIENTATION_LEFT_TOP && orientation <= VLC_ORIENTATION_RIGHT_BOTTOM;
    }
}
