package com.fongmi.android.tv.ui.base;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.os.Bundle;
import android.os.IBinder;
import android.text.TextUtils;
import android.util.Log;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.drm.FrameworkMediaDrm;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import androidx.media3.ui.AspectRatioFrameLayout;
import androidx.media3.ui.PlayerView;

import com.fongmi.android.tv.R;
import com.fongmi.android.tv.Setting;
import com.fongmi.android.tv.api.config.VodConfig;
import com.fongmi.android.tv.bean.Result;
import com.fongmi.android.tv.player.PlayerManager;
import com.fongmi.android.tv.player.engine.PlaySpec;
import com.fongmi.android.tv.player.exo.ExoUtil;
import com.fongmi.android.tv.player.my.MyPlayerBridge;
import com.fongmi.android.tv.player.my.MyPlayerVideoSize;
import com.fongmi.android.tv.service.PlaybackService;
import com.fongmi.android.tv.ui.custom.CustomSeekView;
import com.fongmi.android.tv.utils.ResUtil;
import com.fongmi.android.tv.utils.UrlUtil;
import com.google.common.util.concurrent.ListenableFuture;

public abstract class PlaybackActivity extends BaseActivity implements MediaController.Listener, Player.Listener, ServiceConnection {

    private static final String TAG_RENDER_SWITCH = "LB_RENDER_SWITCH";

    private ListenableFuture<MediaController> mControllerFuture;
    private MediaController mController;
    private PlaybackService mService;
    private TextureView myRenderView;
    private MyPlayerBridge myRenderPlayer;
    private Surface myRenderSurface;
    private VideoSize myRenderVideoSize = VideoSize.UNKNOWN;
    private boolean audioOnly;
    private boolean redirect;
    private boolean bound;
    private boolean stop;
    private boolean lock;

    protected MediaController controller() {
        return mController;
    }

    protected PlaybackService service() {
        return mService;
    }

    protected PlayerManager player() {
        return mService.player();
    }

    protected boolean isRedirect() {
        return redirect;
    }

    protected void setRedirect(boolean redirect) {
        this.redirect = redirect;
        if (mService != null) mService.setNavigationCallback(redirect ? null : getNavigationCallback(), getPlaybackKey());
    }

    protected boolean isAudioOnly() {
        return audioOnly;
    }

    protected void setAudioOnly(boolean audioOnly) {
        this.audioOnly = audioOnly;
    }

    protected boolean isStop() {
        return stop;
    }

    protected void setStop(boolean stop) {
        this.stop = stop;
    }

    protected boolean isLock() {
        return lock;
    }

    protected void setLock(boolean lock) {
        this.lock = lock;
    }

    protected abstract PlaybackService.NavigationCallback getNavigationCallback();

    protected abstract CustomSeekView getSeekView();

    protected abstract PlayerView getExoView();

    protected abstract String getPlaybackKey();

    protected void setResizeMode(int resizeMode) {
        getExoView().setResizeMode(resizeMode);
        applyMyRenderTransform();
    }

    protected boolean isOwner() {
        String key = getPlaybackKey();
        return key == null || (mService != null && key.equals(player().getKey()));
    }

    protected boolean isIdle() {
        return mController.getPlaybackState() == Player.STATE_IDLE;
    }

    protected boolean isEnded() {
        return mController.getPlaybackState() == Player.STATE_ENDED;
    }

    protected boolean isBuffering() {
        return mController.getPlaybackState() == Player.STATE_BUFFERING;
    }

    protected boolean isPaused() {
        return !isBuffering() && !isIdle();
    }

    protected void onServiceConnected() {
    }

    protected void onPrepare() {
    }

    protected void onTracksChanged() {
    }

    protected void onTitlesChanged() {
    }

    protected void onError(String msg) {
    }

    protected void onPlayingChanged(boolean isPlaying) {
    }

    protected void onStateChanged(int state) {
    }

    protected void onSizeChanged(VideoSize size) {
    }

    protected void onReclaim() {
    }

    protected void seekTo(long time) {
        mController.seekTo(player().getPosition() + time);
        mController.play();
    }

    protected void startPlayer(String key, Result result, boolean useParse, long timeout, MediaMetadata metadata) {
        boolean forceParse = shouldParse(result);
        if (result.getDrm() != null && !FrameworkMediaDrm.isCryptoSchemeSupported(result.getDrm().getUUID())) {
            onError(ResUtil.getString(R.string.error_play_drm));
        } else if (result.hasMsg()) {
            onError(result.getMsg());
        } else if (result.needParse() || useParse || forceParse) {
            attachSurface();
            player().parse(key, result, useParse || forceParse, metadata);
        } else {
            attachSurface();
            player().start(PlaySpec.from(result, key, metadata), timeout);
        }
    }

    private boolean shouldParse(Result result) {
        String url = result.getRealUrl();
        return VodConfig.hasParse() && !TextUtils.isEmpty(url) && UrlUtil.scheme(url).isEmpty();
    }

    private void bindPlaybackService() {
        startService(new Intent(this, PlaybackService.class));
        bindService(new Intent(this, PlaybackService.class).setAction(PlaybackService.LOCAL_BIND_ACTION), this, BIND_AUTO_CREATE);
        buildControllerAsync();
        bound = true;
    }

    private void buildControllerAsync() {
        SessionToken token = new SessionToken(this, new ComponentName(this, PlaybackService.class));
        mControllerFuture = new MediaController.Builder(this, token).setListener(this).buildAsync();
        mControllerFuture.addListener(this::onControllerConnected, ContextCompat.getMainExecutor(this));
    }

    private void onControllerConnected() {
        try {
            mController = mControllerFuture.get();
            getSeekView().setPlayer(mController);
            mController.addListener(this);
        } catch (Exception ignored) {
        }
    }

    private PendingIntent buildSessionIntent() {
        Intent intent = new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        Bundle extras = getIntent().getExtras();
        if (extras != null) intent.putExtras(extras);
        return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private boolean shouldReclaim() {
        return mService != null && !isOwner();
    }

    private void closePiP() {
        if (!isInPictureInPictureMode()) return;
        detach();
        finish();
    }

    private void attachSurface() {
        if (mService == null) return;
        Player current = player().getPlayer();
        Log.d(TAG_RENDER_SWITCH, "attachSurface player=" + current.getClass().getSimpleName() + " hasMySurface=" + (myRenderSurface != null) + " view=" + (myRenderView != null));
        if (current instanceof MyPlayerBridge) {
            getExoView().setPlayer(null);
            getExoView().setVisibility(View.GONE);
            attachMyRender((MyPlayerBridge) current);
            return;
        }
        detachMyRender();
        getExoView().setVisibility(View.VISIBLE);
        if (getExoView().getPlayer() == current) return;
        getExoView().setPlayer(null);
        getExoView().setPlayer(current);
    }

    private void detachSurface() {
        Log.d(TAG_RENDER_SWITCH, "detachSurface");
        getExoView().setPlayer(null);
        detachMyRender();
    }

    private void resetSurface(boolean freshRenderSurface) {
        Log.d(TAG_RENDER_SWITCH, "resetSurface fresh=" + freshRenderSurface);
        if (!freshRenderSurface) {
            detachSurface();
            return;
        }
        getExoView().setPlayer(null);
        disposeMyRender();
    }

    private void setRender() {
        detachSurface();
        attachSurface();
    }

    private void attachMyRender(MyPlayerBridge player) {
        ensureMyRenderView();
        myRenderPlayer = player;
        myRenderView.setVisibility(View.VISIBLE);
        Log.d(TAG_RENDER_SWITCH, "attachMyRender surface=" + (myRenderSurface != null) + " size=" + myRenderView.getWidth() + "x" + myRenderView.getHeight());
        if (myRenderSurface != null) player.setExternalSurface(myRenderSurface, myRenderView.getWidth(), myRenderView.getHeight());
        applyMyRenderTransform();
    }

    private void detachMyRender() {
        Log.d(TAG_RENDER_SWITCH, "detachMyRender player=" + (myRenderPlayer != null) + " view=" + (myRenderView != null));
        if (myRenderPlayer != null) myRenderPlayer.setExternalSurface(null, 0, 0);
        myRenderPlayer = null;
        if (myRenderView != null) myRenderView.setVisibility(View.GONE);
    }

    private void disposeMyRender() {
        Log.d(TAG_RENDER_SWITCH, "disposeMyRender");
        detachMyRender();
        if (myRenderView != null) {
            ViewGroup parent = (ViewGroup) myRenderView.getParent();
            if (parent != null) parent.removeView(myRenderView);
            myRenderView = null;
        }
        releaseMyRenderSurface();
    }

    private void ensureMyRenderView() {
        if (myRenderView != null) return;
        ViewGroup parent = (ViewGroup) getExoView().getParent();
        myRenderView = new TextureView(this);
        myRenderView.setVisibility(View.GONE);
        myRenderView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int width, int height) {
                Log.d(TAG_RENDER_SWITCH, "surfaceAvailable size=" + width + "x" + height);
                releaseMyRenderSurface();
                myRenderSurface = new Surface(surfaceTexture);
                if (myRenderPlayer != null) myRenderPlayer.setExternalSurface(myRenderSurface, width, height);
                applyMyRenderTransform();
            }

            @Override
            public void onSurfaceTextureSizeChanged(SurfaceTexture surfaceTexture, int width, int height) {
                Log.d(TAG_RENDER_SWITCH, "surfaceSizeChanged size=" + width + "x" + height);
                if (myRenderPlayer != null) myRenderPlayer.setExternalSurface(myRenderSurface, width, height);
                applyMyRenderTransform();
            }

            @Override
            public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
                Log.d(TAG_RENDER_SWITCH, "surfaceDestroyed");
                if (myRenderPlayer != null) myRenderPlayer.setExternalSurface(null, 0, 0);
                releaseMyRenderSurface();
                return true;
            }

            @Override
            public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) {
            }
        });
        ViewGroup.LayoutParams source = getExoView().getLayoutParams();
        ViewGroup.LayoutParams params = parent instanceof FrameLayout ? new FrameLayout.LayoutParams(source.width, source.height) : source;
        int index = parent.indexOfChild(getExoView());
        parent.addView(myRenderView, Math.max(0, index + 1), params);
    }

    private void releaseMyRenderSurface() {
        if (myRenderSurface == null) return;
        Log.d(TAG_RENDER_SWITCH, "releaseMyRenderSurface");
        myRenderSurface.release();
        myRenderSurface = null;
    }

    private void applyMyRenderTransform() {
        if (myRenderView == null) return;
        if (myRenderPlayer == null || !myRenderPlayer.requiresExternalAspectTransform()) {
            myRenderView.setTransform(null);
            Log.d(TAG_RENDER_SWITCH, "applyMyRenderTransform skipped player=" + (myRenderPlayer == null ? "null" : myRenderPlayer.getKernelName()));
            return;
        }
        int viewWidth = myRenderView.getWidth();
        int viewHeight = myRenderView.getHeight();
        float videoAspect = MyPlayerVideoSize.displayAspectRatio(myRenderVideoSize);
        if (viewWidth <= 0 || viewHeight <= 0 || videoAspect <= 0) {
            myRenderView.setTransform(null);
            return;
        }
        Matrix matrix = new Matrix();
        float scaleX = 1f;
        float scaleY = 1f;
        float viewAspect = (float) viewWidth / viewHeight;
        switch (getExoView().getResizeMode()) {
            case AspectRatioFrameLayout.RESIZE_MODE_FILL:
                break;
            case AspectRatioFrameLayout.RESIZE_MODE_ZOOM:
                if (videoAspect > viewAspect) scaleX = videoAspect / viewAspect;
                else scaleY = viewAspect / videoAspect;
                break;
            case AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH:
                scaleY = viewAspect / videoAspect;
                break;
            case AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT:
                scaleX = videoAspect / viewAspect;
                break;
            case AspectRatioFrameLayout.RESIZE_MODE_FIT:
            default:
                if (videoAspect > viewAspect) scaleY = viewAspect / videoAspect;
                else scaleX = videoAspect / viewAspect;
                break;
        }
        matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f);
        myRenderView.setTransform(matrix);
        Log.d(TAG_RENDER_SWITCH, "applyMyRenderTransform mode=" + getExoView().getResizeMode() + " videoAspect=" + videoAspect + " view=" + viewWidth + "x" + viewHeight + " scale=" + scaleX + "x" + scaleY);
    }

    private void releasePlaybackService() {
        if (mService != null) releaseService(isOwner());
        detach();
    }

    private void releaseService(boolean owner) {
        mService.removePlayerCallback(mPlayerCallback);
        if (owner) mService.setNavigationCallback(null, null);
        if (mService.hasExternalClient() || mService.hasPlayerCallback()) {
            if (owner) mService.suspend();
            mService.resetSessionActivity();
        } else if (owner) {
            mService.shutdown();
        }
    }

    private void detach() {
        releaseController();
        releaseBinding();
    }

    private void releaseController() {
        if (mControllerFuture != null) MediaController.releaseFuture(mControllerFuture);
        if (mController != null) mController.removeListener(this);
        mControllerFuture = null;
        mController = null;
    }

    private void releaseBinding() {
        if (!bound) return;
        bound = false;
        if (mService != null) mService.removePlayerCallback(mPlayerCallback);
        unbindService(this);
        mService = null;
    }

    private final PlaybackService.PlayerCallback mPlayerCallback = new PlaybackService.PlayerCallback() {

        @Override
        public void onPrepare() {
            if (!isOwner()) return;
            PlaybackActivity.this.onPrepare();
        }

        @Override
        public void onTracksChanged() {
            if (isOwner()) PlaybackActivity.this.onTracksChanged();
        }

        @Override
        public void onTitlesChanged() {
            if (isOwner()) PlaybackActivity.this.onTitlesChanged();
        }

        @Override
        public void onError(String msg) {
            if (isOwner()) PlaybackActivity.this.onError(msg);
        }

        @Override
        public void onPlayerDispose(boolean freshRenderSurface) {
            if (isOwner()) resetSurface(freshRenderSurface);
        }

        @Override
        public void onPlayerRebuild(Player player) {
            if (isOwner()) setRender();
        }
    };

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        ExoUtil.setPlayerView(getExoView());
        bindPlaybackService();
    }

    @Override
    public void onIsPlayingChanged(boolean isPlaying) {
        if (!isOwner()) return;
        if (isPlaying) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else if (!isBuffering()) getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        onPlayingChanged(isPlaying);
    }

    @Override
    public void onPlaybackStateChanged(int state) {
        if (isOwner()) onStateChanged(state);
    }

    @Override
    public void onVideoSizeChanged(@NonNull VideoSize size) {
        myRenderVideoSize = size;
        applyMyRenderTransform();
        if (isOwner()) onSizeChanged(size);
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder binder) {
        mService = ((PlaybackService.LocalBinder) binder).getService();
        mService.replaceBinding(this::closePiP);
        mService.setSessionActivity(buildSessionIntent());
        mService.setNavigationCallback(getNavigationCallback(), getPlaybackKey());
        mService.addPlayerCallback(mPlayerCallback);
        onServiceConnected();
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {
        mService = null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        setRedirect(false);
        if (shouldReclaim()) {
            detachSurface();
            onReclaim();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (isRedirect() && mController != null) mController.pause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (isOwner() && Setting.isBackgroundOff() && mController != null) mController.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releasePlaybackService();
    }
}
