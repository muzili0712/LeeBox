package com.fongmi.android.tv.player;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PlayerVideoStateTest {

    @Test
    public void hasRenderableVideoWhenTrackExistsWithoutSize() {
        assertTrue(PlayerVideoState.hasRenderableVideo(true, 0, 0));
    }

    @Test
    public void hasRenderableVideoWhenSizeExistsWithoutTrack() {
        assertTrue(PlayerVideoState.hasRenderableVideo(false, 1920, 1080));
    }

    @Test
    public void hasRenderableVideoRejectsMissingTrackAndInvalidSize() {
        assertFalse(PlayerVideoState.hasRenderableVideo(false, 0, 1080));
        assertFalse(PlayerVideoState.hasRenderableVideo(false, 1920, 0));
        assertFalse(PlayerVideoState.hasRenderableVideo(false, 0, 0));
    }
}
