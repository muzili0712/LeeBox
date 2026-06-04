package com.fongmi.android.tv.player.my;

import static org.junit.Assert.assertEquals;

import androidx.media3.common.Player;

import org.junit.Test;

public class MyPlayerBridgeTest {

    @Test
    public void media3CompatiblePlaybackStateKeepsNonEmptyPlaylistStates() {
        assertEquals(Player.STATE_BUFFERING, MyPlayerBridgeState.media3CompatiblePlaybackState(Player.STATE_BUFFERING, true));
        assertEquals(Player.STATE_READY, MyPlayerBridgeState.media3CompatiblePlaybackState(Player.STATE_READY, true));
    }

    @Test
    public void media3CompatiblePlaybackStateUsesIdleForEmptyPlaylistActiveStates() {
        assertEquals(Player.STATE_IDLE, MyPlayerBridgeState.media3CompatiblePlaybackState(Player.STATE_BUFFERING, false));
        assertEquals(Player.STATE_IDLE, MyPlayerBridgeState.media3CompatiblePlaybackState(Player.STATE_READY, false));
    }

    @Test
    public void media3CompatiblePlaybackStateKeepsEmptyPlaylistTerminalStates() {
        assertEquals(Player.STATE_IDLE, MyPlayerBridgeState.media3CompatiblePlaybackState(Player.STATE_IDLE, false));
        assertEquals(Player.STATE_ENDED, MyPlayerBridgeState.media3CompatiblePlaybackState(Player.STATE_ENDED, false));
    }

    @Test
    public void canStartPendingRequestOnlyWhenRequestAndSurfaceAreReady() {
        assertEquals(false, MyPlayerBridgeState.canStartPendingRequest(false, true, true));
        assertEquals(false, MyPlayerBridgeState.canStartPendingRequest(true, false, true));
        assertEquals(false, MyPlayerBridgeState.canStartPendingRequest(true, true, false));
        assertEquals(true, MyPlayerBridgeState.canStartPendingRequest(true, true, true));
    }

    @Test
    public void hasUsableSurfaceSizeRequiresSurfaceAndPositiveDimensions() {
        assertEquals(false, MyPlayerBridgeState.hasUsableSurfaceSize(false, 1920, 1080));
        assertEquals(false, MyPlayerBridgeState.hasUsableSurfaceSize(true, 0, 1080));
        assertEquals(false, MyPlayerBridgeState.hasUsableSurfaceSize(true, 1920, 0));
        assertEquals(true, MyPlayerBridgeState.hasUsableSurfaceSize(true, 1920, 1080));
    }

    @Test
    public void switchingFromIjkToMpvOrVlcRequiresFreshRenderSurface() {
        assertEquals(true, PlayerKernelUtil.requiresFreshRenderSurface(PlayerKernelUtil.IJK, PlayerKernelUtil.MPV));
        assertEquals(true, PlayerKernelUtil.requiresFreshRenderSurface(PlayerKernelUtil.IJK, PlayerKernelUtil.VLC));
        assertEquals(false, PlayerKernelUtil.requiresFreshRenderSurface(PlayerKernelUtil.EXO, PlayerKernelUtil.MPV));
        assertEquals(false, PlayerKernelUtil.requiresFreshRenderSurface(PlayerKernelUtil.EXO, PlayerKernelUtil.VLC));
    }

    @Test
    public void externalAspectTransformOnlyAppliesToStretchingKernels() {
        assertEquals(true, PlayerKernelUtil.requiresExternalAspectTransform(PlayerKernelUtil.SYSTEM));
        assertEquals(true, PlayerKernelUtil.requiresExternalAspectTransform(PlayerKernelUtil.IJK));
        assertEquals(false, PlayerKernelUtil.requiresExternalAspectTransform(PlayerKernelUtil.EXO));
        assertEquals(false, PlayerKernelUtil.requiresExternalAspectTransform(PlayerKernelUtil.MPV));
        assertEquals(false, PlayerKernelUtil.requiresExternalAspectTransform(PlayerKernelUtil.VLC));
    }

    @Test
    public void videoSizeUsesSampleAspectRatioForDisplayWidth() {
        assertEquals(768, MyPlayerVideoSize.displayWidth(MyPlayerVideoSize.from(720, 576, 16, 15)));
        assertEquals(576, MyPlayerVideoSize.displayHeight(MyPlayerVideoSize.from(720, 576, 16, 15)));
        assertEquals(640, MyPlayerVideoSize.displayWidth(MyPlayerVideoSize.from(720, 480, 8, 9)));
        assertEquals(480, MyPlayerVideoSize.displayHeight(MyPlayerVideoSize.from(720, 480, 8, 9)));
    }

    @Test
    public void videoSizeUsesVlcRotationForDisplayOrientation() {
        assertEquals(1920, MyPlayerVideoSize.displayWidth(MyPlayerVideoSize.fromVlc(1920, 1080, 1, 1, 0)));
        assertEquals(1080, MyPlayerVideoSize.displayHeight(MyPlayerVideoSize.fromVlc(1920, 1080, 1, 1, 0)));
        assertEquals(1080, MyPlayerVideoSize.displayWidth(MyPlayerVideoSize.fromVlc(1920, 1080, 1, 1, 4)));
        assertEquals(1920, MyPlayerVideoSize.displayHeight(MyPlayerVideoSize.fromVlc(1920, 1080, 1, 1, 4)));
        assertEquals(1080, MyPlayerVideoSize.displayWidth(MyPlayerVideoSize.fromVlc(1920, 1080, 1, 1, 7)));
        assertEquals(1920, MyPlayerVideoSize.displayHeight(MyPlayerVideoSize.fromVlc(1920, 1080, 1, 1, 7)));
    }

    @Test
    public void nextUntestedKernelSkipsFailedKernelsInPlayerOrder() {
        boolean[] failed = new boolean[PlayerKernelUtil.kernelCount()];
        boolean[] available = new boolean[PlayerKernelUtil.kernelCount()];
        for (int i = 0; i < available.length; i++) available[i] = true;
        failed[PlayerKernelUtil.EXO] = true;
        failed[PlayerKernelUtil.IJK] = true;

        assertEquals(PlayerKernelUtil.MPV, PlayerKernelUtil.nextUntestedKernel(PlayerKernelUtil.IJK, failed, available));

        failed[PlayerKernelUtil.MPV] = true;
        failed[PlayerKernelUtil.VLC] = true;
        assertEquals(PlayerKernelUtil.SYSTEM, PlayerKernelUtil.nextUntestedKernel(PlayerKernelUtil.VLC, failed, available));

        failed[PlayerKernelUtil.SYSTEM] = true;
        assertEquals(-1, PlayerKernelUtil.nextUntestedKernel(PlayerKernelUtil.SYSTEM, failed, available));
    }

    @Test
    public void nextUntestedKernelSkipsUnavailableKernels() {
        boolean[] failed = new boolean[PlayerKernelUtil.kernelCount()];
        boolean[] available = new boolean[PlayerKernelUtil.kernelCount()];
        available[PlayerKernelUtil.EXO] = true;
        available[PlayerKernelUtil.MPV] = true;

        failed[PlayerKernelUtil.EXO] = true;

        assertEquals(PlayerKernelUtil.MPV, PlayerKernelUtil.nextUntestedKernel(PlayerKernelUtil.EXO, failed, available));
    }

    @Test
    public void availableKernelsPreserveOriginalKernelIds() {
        boolean[] available = new boolean[PlayerKernelUtil.kernelCount()];
        available[PlayerKernelUtil.EXO] = true;
        available[PlayerKernelUtil.VLC] = true;

        int[] kernels = PlayerKernelUtil.availableKernels(available);

        assertEquals(2, kernels.length);
        assertEquals(PlayerKernelUtil.EXO, kernels[0]);
        assertEquals(PlayerKernelUtil.VLC, kernels[1]);
    }
}
