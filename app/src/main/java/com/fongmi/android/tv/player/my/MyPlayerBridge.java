package com.fongmi.android.tv.player.my;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.os.Looper;
import android.util.Log;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.TextureView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.SimpleBasePlayer;
import androidx.media3.common.Tracks;
import androidx.media3.common.VideoSize;
import androidx.media3.common.util.UnstableApi;

import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.leeleo.player.base.player.IMediaPlayer;
import com.leeleo.player.base.player.KernelConfig;
import com.leeleo.player.base.player.OnPlayerEventListener;
import com.leeleo.player.base.player.PlayRequest;
import com.leeleo.player.base.player.PlayerFactory;
import com.leeleo.player.base.player.PlayerKernel;
import com.leeleo.player.base.player.PlayerState;
import com.leeleo.player.kernel.PlayerKernelRegistry;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

@UnstableApi
public class MyPlayerBridge extends SimpleBasePlayer implements OnPlayerEventListener {

    private static final String TAG_RENDER_SWITCH = "LB_RENDER_SWITCH";

    private static final Commands COMMANDS = new Commands.Builder()
            .add(Player.COMMAND_PLAY_PAUSE)
            .add(Player.COMMAND_PREPARE)
            .add(Player.COMMAND_STOP)
            .add(Player.COMMAND_RELEASE)
            .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_TO_DEFAULT_POSITION)
            .add(Player.COMMAND_SET_SPEED_AND_PITCH)
            .add(Player.COMMAND_SET_REPEAT_MODE)
            .add(Player.COMMAND_SET_VIDEO_SURFACE)
            .add(Player.COMMAND_SET_MEDIA_ITEM)
            .build();

    private final Context context;
    private final PlayerKernel kernel;
    private KernelConfig kernelConfig;
    private IMediaPlayer mediaPlayer;
    private PlayRequest request;
    private MediaItem mediaItem;
    private Surface surface;
    private Surface ownedSurface;
    private boolean playWhenReady = true;
    private boolean loading;
    private boolean mediaPrepared;
    private boolean startPending;
    private long pendingSeekPositionMs;
    private int surfaceWidth;
    private int surfaceHeight;
    private int playbackState = Player.STATE_IDLE;
    private int repeatMode = Player.REPEAT_MODE_OFF;
    private PlaybackParameters playbackParameters = PlaybackParameters.DEFAULT;
    private VideoSize videoSize = VideoSize.UNKNOWN;
    private PlaybackException error;

    public MyPlayerBridge(Context context, PlayerKernel kernel, KernelConfig kernelConfig, Player.Listener listener) {
        super(Looper.getMainLooper());
        this.context = context.getApplicationContext();
        this.kernel = kernel;
        this.kernelConfig = kernelConfig;
        createPlayer();
        addListener(listener);
    }

    public String getKernelName() {
        return mediaPlayer != null ? mediaPlayer.getKernelName() : kernel.getDisplayName();
    }

    public boolean requiresExternalAspectTransform() {
        return PlayerKernelUtil.requiresExternalAspectTransform(toSettingKernel());
    }

    public void setExternalSurface(@Nullable Surface surface, int width, int height) {
        Log.d(TAG_RENDER_SWITCH, "bridge setExternalSurface kernel=" + kernel + " surface=" + (surface != null) + " size=" + width + "x" + height);
        updateSurfaceSize(width, height);
        setSurface(surface);
    }

    public void setKernelConfig(KernelConfig kernelConfig) {
        this.kernelConfig = kernelConfig;
    }

    public void start(PlayRequest request) {
        Log.d(TAG_RENDER_SWITCH, "bridge start kernel=" + kernel + " surface=" + (surface != null) + " size=" + surfaceWidth + "x" + surfaceHeight);
        this.request = request;
        this.mediaItem = buildMediaItem(request);
        this.repeatMode = request.isLooping() ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF;
        this.error = null;
        this.loading = true;
        this.mediaPrepared = false;
        this.startPending = true;
        this.pendingSeekPositionMs = request.getStartPositionMs();
        this.playbackState = Player.STATE_BUFFERING;
        ensurePlayer();
        startPendingRequestIfReady();
        invalidateState();
    }

    public void rebuild(KernelConfig kernelConfig, Player.Listener listener) {
        releasePlayer();
        this.kernelConfig = kernelConfig;
        createPlayer();
        addListener(listener);
        if (request != null) start(request);
    }

    private void createPlayer() {
        PlayerFactory factory = PlayerKernelRegistry.getFactory(kernel);
        mediaPlayer = factory.create(context, kernelConfig);
        mediaPlayer.setOnPlayerEventListener(this);
        mediaPlayer.setLooping(repeatMode == Player.REPEAT_MODE_ONE);
        mediaPlayer.setSurface(surface);
    }

    private int toSettingKernel() {
        if (kernel == PlayerKernel.SYSTEM) return PlayerKernelUtil.SYSTEM;
        if (kernel == PlayerKernel.IJK) return PlayerKernelUtil.IJK;
        if (kernel == PlayerKernel.MPV) return PlayerKernelUtil.MPV;
        if (kernel == PlayerKernel.VLC) return PlayerKernelUtil.VLC;
        return PlayerKernelUtil.EXO;
    }

    private void ensurePlayer() {
        if (mediaPlayer == null) createPlayer();
    }

    private void startPendingRequestIfReady() {
        Log.d(TAG_RENDER_SWITCH, "bridge startPending ready=" + MyPlayerBridgeState.canStartPendingRequest(startPending, request != null, surface != null) + " pending=" + startPending + " request=" + (request != null) + " surface=" + (surface != null));
        if (!MyPlayerBridgeState.canStartPendingRequest(startPending, request != null, surface != null)) return;
        startPending = false;
        mediaPlayer.reset();
        mediaPlayer.setSurface(surface);
        notifySurfaceSizeChanged();
        mediaPlayer.setLooping(request.isLooping());
        mediaPlayer.setDataSource(request);
        mediaPlayer.prepareAsync();
    }

    private MediaItem buildMediaItem(PlayRequest request) {
        MediaItem.Builder builder = new MediaItem.Builder().setUri(request.getUri());
        if (request.getMediaId() != null) builder.setMediaId(request.getMediaId());
        if (request.getMimeType() != null) builder.setMimeType(request.getMimeType());
        return builder.build();
    }

    @Override
    protected State getState() {
        boolean hasMediaItem = mediaItem != null;
        int compatiblePlaybackState = MyPlayerBridgeState.media3CompatiblePlaybackState(playbackState, hasMediaItem);
        boolean stateAllowsLoading = compatiblePlaybackState != Player.STATE_IDLE && compatiblePlaybackState != Player.STATE_ENDED;
        State.Builder builder = new State.Builder()
                .setAvailableCommands(COMMANDS)
                .setPlayWhenReady(playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
                .setPlaybackState(compatiblePlaybackState)
                .setIsLoading(stateAllowsLoading && loading)
                .setRepeatMode(repeatMode)
                .setPlaybackParameters(playbackParameters)
                .setVideoSize(videoSize)
                .setPlayerError(error);
        if (hasMediaItem) {
            builder.setPlaylist(List.of(buildMediaItemData()))
                    .setCurrentMediaItemIndex(0)
                    .setContentPositionMs(getPositionSupplier())
                    .setContentBufferedPositionMs(getBufferedPositionSupplier())
                    .setTotalBufferedDurationMs(PositionSupplier.ZERO);
        }
        return builder.build();
    }

    private MediaItemData buildMediaItemData() {
        long duration = mediaPrepared && mediaPlayer != null ? mediaPlayer.getDuration() : C.TIME_UNSET;
        return new MediaItemData.Builder(mediaItem.mediaId == null || mediaItem.mediaId.isEmpty() ? mediaItem : mediaItem.mediaId)
                .setMediaItem(mediaItem)
                .setTracks(Tracks.EMPTY)
                .setIsSeekable(request == null || !request.isLive())
                .setIsDynamic(request != null && request.isLive())
                .setDurationUs(duration > 0 ? duration * 1000 : C.TIME_UNSET)
                .build();
    }

    private PositionSupplier getPositionSupplier() {
        long position = mediaPrepared && mediaPlayer != null ? mediaPlayer.getCurrentPosition() : Math.max(0, pendingSeekPositionMs);
        return isPlaying() ? PositionSupplier.getExtrapolating(position, playbackParameters.speed) : PositionSupplier.getConstant(position);
    }

    private PositionSupplier getBufferedPositionSupplier() {
        long duration = mediaPrepared && mediaPlayer != null ? mediaPlayer.getDuration() : C.TIME_UNSET;
        int percent = mediaPrepared && mediaPlayer != null ? mediaPlayer.getBufferedPercentage() : 0;
        long buffered = duration > 0 ? duration * percent / 100 : getCurrentPosition();
        return PositionSupplier.getConstant(Math.max(0, buffered));
    }

    @Override
    protected ListenableFuture<?> handleSetPlayWhenReady(boolean playWhenReady) {
        this.playWhenReady = playWhenReady;
        if (mediaPlayer != null) {
            if (playWhenReady) mediaPlayer.start();
            else mediaPlayer.pause();
        }
        return Futures.immediateVoidFuture();
    }

    @Override
    protected ListenableFuture<?> handlePrepare() {
        if (request != null) {
            start(request);
        }
        return Futures.immediateVoidFuture();
    }

    @Override
    protected ListenableFuture<?> handleStop() {
        startPending = false;
        if (mediaPrepared && mediaPlayer != null) mediaPlayer.stop();
        loading = false;
        mediaPrepared = false;
        playbackState = Player.STATE_IDLE;
        return Futures.immediateVoidFuture();
    }

    @Override
    protected ListenableFuture<?> handleRelease() {
        startPending = false;
        releasePlayer();
        releaseOwnedSurface();
        mediaPrepared = false;
        playbackState = Player.STATE_IDLE;
        return Futures.immediateVoidFuture();
    }

    @Override
    protected ListenableFuture<?> handleSetRepeatMode(int repeatMode) {
        this.repeatMode = repeatMode;
        if (mediaPlayer != null) mediaPlayer.setLooping(repeatMode == Player.REPEAT_MODE_ONE);
        return Futures.immediateVoidFuture();
    }

    @Override
    protected ListenableFuture<?> handleSetPlaybackParameters(PlaybackParameters playbackParameters) {
        this.playbackParameters = playbackParameters;
        applyPlaybackParameters();
        return Futures.immediateVoidFuture();
    }

    @Override
    protected ListenableFuture<?> handleSeek(int mediaItemIndex, long positionMs, int seekCommand) {
        long position = Math.max(0, positionMs);
        if (mediaPrepared && mediaPlayer != null) mediaPlayer.seekTo(position);
        else pendingSeekPositionMs = position;
        return Futures.immediateVoidFuture();
    }

    @Override
    protected ListenableFuture<?> handleSetVideoOutput(Object videoOutput) {
        setSurface(resolveSurface(videoOutput));
        return Futures.immediateVoidFuture();
    }

    @Override
    protected ListenableFuture<?> handleClearVideoOutput(@Nullable Object videoOutput) {
        setSurface(null);
        return Futures.immediateVoidFuture();
    }

    @Override
    protected ListenableFuture<?> handleSetMediaItems(List<MediaItem> mediaItems, int startIndex, long startPositionMs) {
        if (mediaItems.isEmpty() || mediaItems.get(0).localConfiguration == null) return Futures.immediateVoidFuture();
        MediaItem item = mediaItems.get(0);
        PlayRequest.Builder builder = new PlayRequest.Builder(item.localConfiguration.uri).setMediaId(item.mediaId);
        if (item.localConfiguration.mimeType != null) builder.setMimeType(item.localConfiguration.mimeType);
        if (startPositionMs > 0) builder.setStartPositionMs(startPositionMs);
        start(builder.build());
        return Futures.immediateVoidFuture();
    }

    private void setSurface(Surface surface) {
        boolean sameSurface = this.surface == surface;
        this.surface = surface;
        Log.d(TAG_RENDER_SWITCH, "bridge setSurface kernel=" + kernel + " surface=" + (surface != null) + " same=" + sameSurface);
        if (mediaPlayer != null) {
            if (!sameSurface) mediaPlayer.setSurface(surface);
            if (surface != null) notifySurfaceSizeChanged();
            startPendingRequestIfReady();
        }
    }

    private Surface resolveSurface(Object output) {
        releaseOwnedSurface();
        surfaceWidth = 0;
        surfaceHeight = 0;
        if (output instanceof Surface) return (Surface) output;
        if (output instanceof SurfaceHolder) {
            SurfaceHolder holder = (SurfaceHolder) output;
            Rect frame = holder.getSurfaceFrame();
            updateSurfaceSize(frame.width(), frame.height());
            return holder.getSurface();
        }
        if (output instanceof SurfaceView) {
            SurfaceView surfaceView = (SurfaceView) output;
            Rect frame = surfaceView.getHolder().getSurfaceFrame();
            updateSurfaceSize(surfaceView.getWidth() > 0 ? surfaceView.getWidth() : frame.width(), surfaceView.getHeight() > 0 ? surfaceView.getHeight() : frame.height());
            return surfaceView.getHolder().getSurface();
        }
        if (output instanceof TextureView) {
            TextureView textureView = (TextureView) output;
            updateSurfaceSize(textureView.getWidth(), textureView.getHeight());
            SurfaceTexture texture = textureView.getSurfaceTexture();
            if (texture == null) return null;
            ownedSurface = new Surface(texture);
            return ownedSurface;
        }
        return null;
    }

    private void updateSurfaceSize(int width, int height) {
        surfaceWidth = Math.max(0, width);
        surfaceHeight = Math.max(0, height);
    }

    private void notifySurfaceSizeChanged() {
        if (mediaPlayer == null || !MyPlayerBridgeState.hasUsableSurfaceSize(surface != null, surfaceWidth, surfaceHeight)) return;
        mediaPlayer.onSurfaceSizeChanged(surfaceWidth, surfaceHeight);
    }

    private void applyPlaybackParameters() {
        if (!mediaPrepared || mediaPlayer == null) return;
        mediaPlayer.setSpeed(playbackParameters.speed);
    }

    private void releasePlayer() {
        if (mediaPlayer == null) return;
        mediaPlayer.setOnPlayerEventListener(null);
        mediaPlayer.setSurface(null);
        mediaPlayer.release();
        mediaPlayer = null;
    }

    private void releaseOwnedSurface() {
        if (ownedSurface == null) return;
        ownedSurface.release();
        ownedSurface = null;
    }

    @Override
    public void onPlayStateChanged(PlayerState state) {
        switch (state) {
            case PREPARING:
                loading = true;
                playbackState = Player.STATE_BUFFERING;
                break;
            case PREPARED:
                loading = false;
                mediaPrepared = true;
                playbackState = Player.STATE_READY;
                if (pendingSeekPositionMs > 0 && mediaPlayer != null) {
                    mediaPlayer.seekTo(pendingSeekPositionMs);
                    pendingSeekPositionMs = 0;
                }
                applyPlaybackParameters();
                if (playWhenReady && mediaPlayer != null) mediaPlayer.start();
                break;
            case PLAYING:
            case BUFFERED:
                loading = false;
                mediaPrepared = true;
                playbackState = Player.STATE_READY;
                break;
            case PAUSED:
                playWhenReady = false;
                loading = false;
                mediaPrepared = true;
                playbackState = Player.STATE_READY;
                break;
            case BUFFERING:
                loading = true;
                playbackState = Player.STATE_BUFFERING;
                break;
            case COMPLETED:
                loading = false;
                playbackState = Player.STATE_ENDED;
                break;
            case ERROR:
                startPending = false;
                loading = false;
                mediaPrepared = false;
                playbackState = Player.STATE_IDLE;
                break;
            case RELEASED:
            case IDLE:
            case START_ABORT:
                startPending = false;
                loading = false;
                mediaPrepared = false;
                playbackState = Player.STATE_IDLE;
                break;
        }
        invalidateState();
    }

    @Override
    public void onVideoSizeChanged(int width, int height, int sarNum, int sarDen) {
        int orientation = getVlcVideoOrientation();
        Log.d(TAG_RENDER_SWITCH, "bridge videoSize kernel=" + kernel + " size=" + width + "x" + height + " sar=" + sarNum + "/" + sarDen + " orientation=" + orientation);
        videoSize = kernel == PlayerKernel.VLC ? MyPlayerVideoSize.fromVlc(width, height, sarNum, sarDen, orientation) : MyPlayerVideoSize.from(width, height, sarNum, sarDen);
        invalidateState();
    }

    private int getVlcVideoOrientation() {
        if (kernel != PlayerKernel.VLC || mediaPlayer == null) return 0;
        try {
            Field mediaPlayerField = mediaPlayer.getClass().getDeclaredField("mMediaPlayer");
            mediaPlayerField.setAccessible(true);
            Object vlcPlayer = mediaPlayerField.get(mediaPlayer);
            if (vlcPlayer == null) return 0;
            Method videoTrackMethod = vlcPlayer.getClass().getMethod("getCurrentVideoTrack");
            Object videoTrack = videoTrackMethod.invoke(vlcPlayer);
            if (videoTrack == null) return 0;
            Field orientationField = videoTrack.getClass().getField("orientation");
            return orientationField.getInt(videoTrack);
        } catch (Exception e) {
            Log.d(TAG_RENDER_SWITCH, "bridge videoSize kernel=" + kernel + " orientation unavailable", e);
            return 0;
        }
    }

    @Override
    public void onBufferingUpdate(int percent) {
        invalidateState();
    }

    @Override
    public void onError(int errorCode, String errorMsg) {
        error = new PlaybackException(errorMsg, null, PlaybackException.ERROR_CODE_UNSPECIFIED);
        startPending = false;
        loading = false;
        playbackState = Player.STATE_IDLE;
        invalidateState();
    }

    @Override
    public void onInfo(int what, int extra) {
    }
}
