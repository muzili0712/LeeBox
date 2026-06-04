package com.fongmi.android.tv.player;

import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.Tracks;
import androidx.media3.common.VideoSize;

import com.fongmi.android.tv.App;
import com.fongmi.android.tv.Constant;
import com.fongmi.android.tv.R;
import com.fongmi.android.tv.Setting;
import com.fongmi.android.tv.bean.Danmaku;
import com.fongmi.android.tv.bean.Result;
import com.fongmi.android.tv.bean.Sub;
import com.fongmi.android.tv.bean.Track;
import com.fongmi.android.tv.impl.ParseCallback;
import com.fongmi.android.tv.player.danmaku.DanPlayer;
import com.fongmi.android.tv.player.engine.ExoPlayerEngine;
import com.fongmi.android.tv.player.engine.PlaySpec;
import com.fongmi.android.tv.player.engine.PlayerEngine;
import com.fongmi.android.tv.player.my.MyPlayerEngine;
import com.fongmi.android.tv.player.my.MyPlayerVideoSize;
import com.fongmi.android.tv.player.my.PlayerKernelUtil;
import com.fongmi.android.tv.utils.Notify;
import com.fongmi.android.tv.utils.ResUtil;
import com.fongmi.android.tv.utils.UrlUtil;
import com.fongmi.android.tv.utils.Util;
import com.google.common.net.HttpHeaders;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import master.flame.danmaku.ui.widget.DanmakuView;

public class PlayerManager implements ParseCallback {

    private static final String TAG_RENDER_SWITCH = "LB_RENDER_SWITCH";
    private static final String TAG_KERNEL_FAILOVER = "LB_KERNEL_FAILOVER";

    private final Runnable runnable;
    private final Callback callback;
    private PlayerEngine engine;
    private DanPlayer danPlayer;
    private VideoSize videoSize;
    private ParseJob parseJob;
    private PlaySpec spec;
    private Player player;

    private boolean initTrack;
    private boolean[] failedKernels;
    private int targetPlayerKernel = -1;
    private int originalPlayerKernel;
    private int playerKernel;
    private int retry;

    public PlayerManager(Callback callback) {
        this.runnable = () -> handlePlaybackFailure(ResUtil.getString(R.string.error_play_timeout));
        this.engine = buildEngine(PlayerEngine.HARD);
        this.player = engine.getPlayer();
        this.callback = callback;
        resetKernelFailover();
    }

    public void release() {
        stopParse();
        App.removeCallbacks(runnable);
        if (danPlayer != null) {
            danPlayer.release();
            danPlayer = null;
        }
        if (engine != null) {
            player.removeListener(listener);
            engine.release();
            engine = null;
            player = null;
        }
    }

    public Player getPlayer() {
        return player;
    }

    public Tracks getCurrentTracks() {
        return engine.getCurrentTracks();
    }

    public MediaItem getCurrentMediaItem() {
        return player.getCurrentMediaItem();
    }

    public int getPlaybackState() {
        return player.getPlaybackState();
    }

    public boolean isPlaying() {
        return player.isPlaying();
    }

    public String getUrl() {
        return spec != null ? spec.getUrl() : null;
    }

    public String getKey() {
        return spec != null ? spec.getKey() : null;
    }

    public List<Danmaku> getDanmakus() {
        return spec != null ? spec.getDanmakus() : null;
    }

    public Map<String, String> getHeaders() {
        return spec == null || spec.getHeaders() == null ? new HashMap<>() : spec.getHeaders();
    }

    public float getSpeed() {
        return player.getPlaybackParameters().speed;
    }

    public boolean isEmpty() {
        return spec == null || TextUtils.isEmpty(spec.getUrl());
    }

    public boolean isPortrait() {
        return getVideoHeight() > getVideoWidth();
    }

    public boolean isLandscape() {
        return getVideoWidth() > getVideoHeight();
    }

    public boolean isLive() {
        return engine.isLive();
    }

    public boolean isVod() {
        return engine.isVod();
    }

    public boolean haveTrack(int type) {
        return engine.haveTrack(type);
    }

    public boolean haveDanmaku() {
        return getDanmakus() != null && getDanmakus().stream().anyMatch(Danmaku::isSelected);
    }

    public boolean canSetOpening(long position, long duration) {
        return position > 0 && duration > 0 && position <= Constant.getOpEdLimit(duration);
    }

    public boolean canSetEnding(long position, long duration) {
        return position > 0 && duration > 0 && duration - position <= Constant.getOpEdLimit(duration);
    }

    public int getVideoWidth() {
        return MyPlayerVideoSize.displayWidth(videoSize);
    }

    public int getVideoHeight() {
        return MyPlayerVideoSize.displayHeight(videoSize);
    }

    public long getPosition() {
        return player.getCurrentPosition();
    }

    public String getSizeText() {
        return (getVideoWidth() == 0 && getVideoHeight() == 0) ? "" : getVideoWidth() + " x " + getVideoHeight();
    }

    public String getSpeedText() {
        return String.format(Locale.getDefault(), "%.2f", getSpeed());
    }

    public String getDecodeText() {
        return engine.getDecodeText();
    }

    public String getKernelText() {
        return ResUtil.getStringArray(R.array.select_player_kernel)[playerKernel];
    }

    public String getPositionTime(long delta) {
        long time = Math.max(0, Math.min(getPosition() + delta, Math.max(0, getDuration())));
        return Util.timeMs(time);
    }

    public long getDuration() {
        return player.getDuration();
    }

    public String getDurationTime() {
        return Util.timeMs(Math.max(0, getDuration()));
    }

    public void setSub(Sub sub) {
        if (spec != null) spec.setSub(sub);
        setMediaItem();
    }

    public void setFormat(String format) {
        if (spec != null) spec.setFormat(format);
        setMediaItem();
    }

    public static MediaMetadata buildMetadata(String title, String artist, String artUri) {
        Uri artwork = TextUtils.isEmpty(artUri) ? null : Uri.parse(artUri);
        return new MediaMetadata.Builder().setTitle(title).setArtist(artist).setArtworkUri(artwork).build();
    }

    public void setMetadata(MediaMetadata data) {
        if (spec != null) spec.setMetadata(data);
        engine.setMetadata(data);
    }

    public void setDanmakuView(DanmakuView view) {
        danPlayer = new DanPlayer(view);
        danPlayer.attachPlayer(player);
    }

    public void setDanmakuSize(float size) {
        danPlayer.setTextSize(size);
    }

    public String setSpeed(float speed) {
        if (!player.isCommandAvailable(Player.COMMAND_SET_SPEED_AND_PITCH)) return getSpeedText();
        player.setPlaybackParameters(player.getPlaybackParameters().withSpeed(speed));
        return getSpeedText();
    }

    public String addSpeed() {
        float speed = getSpeed();
        float addon = speed >= 2 ? 1f : 0.25f;
        speed = speed >= 5 ? 0.25f : Math.min(speed + addon, 5.0f);
        return setSpeed(speed);
    }

    public String addSpeed(float value) {
        return setSpeed(Math.min(getSpeed() + value, 5));
    }

    public String subSpeed(float value) {
        return setSpeed(Math.max(getSpeed() - value, 0.25f));
    }

    public String toggleSpeed() {
        return setSpeed(getSpeed() == 1 ? Setting.getSpeed() : 1);
    }

    public void setTrack(List<Track> tracks) {
        if (!tracks.isEmpty()) engine.setTrack(tracks);
    }

    public void play() {
        player.play();
    }

    public void pause() {
        player.pause();
    }

    public void stop() {
        if (danPlayer != null) danPlayer.stop();
        player.stop();
        stopParse();
    }

    public void setRepeatOne(boolean repeat) {
        player.setRepeatMode(repeat ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
    }

    public void seekTo(long time) {
        player.seekTo(time);
    }

    public void reset() {
        App.removeCallbacks(runnable);
        retry = 0;
        resetKernelFailover();
    }

    public void clear() {
        spec = null;
    }

    public void resetTrack() {
        engine.resetTrack();
    }

    public void toggleDecode() {
        engine.setDecode(engine.isHard() ? PlayerEngine.SOFT : PlayerEngine.HARD);
        rebuildPlayer();
        setMediaItem();
    }

    public void switchKernel() {
        int[] kernels = PlayerKernelUtil.availableKernels();
        if (kernels.length == 0) return;
        int current = Setting.getPlayerKernel();
        int index = 0;
        for (int i = 0; i < kernels.length; i++) {
            if (kernels[i] == current) {
                index = i;
                break;
            }
        }
        switchKernel(kernels[(index + 1) % kernels.length]);
    }

    public void switchKernel(int kernel) {
        kernel = PlayerKernelUtil.resolveAvailableKernel(kernel);
        Log.d(TAG_RENDER_SWITCH, "switchKernel request from=" + playerKernel + " to=" + kernel + " empty=" + isEmpty());
        if (isEmpty()) {
            Setting.putPlayerKernel(kernel);
            targetPlayerKernel = -1;
            resetKernelFailover();
            return;
        }
        spec.setStartPositionMs(Math.max(0, getPosition()));
        Setting.putPlayerKernel(kernel);
        targetPlayerKernel = -1;
        resetKernelFailover();
        retry = 0;
        setMediaItem();
    }

    private PlayerEngine buildEngine(int decode) {
        playerKernel = PlayerKernelUtil.resolveAvailableKernel(getTargetPlayerKernel());
        int targetDecode = PlayerKernelUtil.defaultDecode(playerKernel, decode);
        return PlayerKernelUtil.isMedia3(playerKernel) ? new ExoPlayerEngine(targetDecode, listener) : new MyPlayerEngine(PlayerKernelUtil.toMyPlayerKernel(playerKernel), targetDecode, listener);
    }

    private void syncEngineKernel() {
        int kernel = PlayerKernelUtil.resolveAvailableKernel(getTargetPlayerKernel());
        if (kernel == playerKernel) return;
        boolean freshRenderSurface = PlayerKernelUtil.requiresFreshRenderSurface(playerKernel, kernel);
        int decode = PlayerKernelUtil.defaultDecode(kernel, engine == null ? PlayerEngine.HARD : engine.getDecode());
        Log.d(TAG_RENDER_SWITCH, "syncEngineKernel old=" + playerKernel + " new=" + kernel + " freshSurface=" + freshRenderSurface + " decode=" + decode);
        callback.onPlayerDispose(freshRenderSurface);
        if (player != null) player.removeListener(listener);
        if (engine != null) engine.release();
        engine = buildEngine(decode);
        player = engine.getPlayer();
        if (danPlayer != null) danPlayer.attachPlayer(player);
        callback.onPlayerRebuild(player);
    }

    private int getTargetPlayerKernel() {
        return targetPlayerKernel >= 0 ? targetPlayerKernel : Setting.getPlayerKernel();
    }

    private void rebuildPlayer() {
        callback.onPlayerDispose(false);
        player = engine.rebuild(listener);
        if (danPlayer != null) danPlayer.attachPlayer(player);
        callback.onPlayerRebuild(player);
    }

    public void start(PlaySpec spec, long timeout) {
        resetKernelFailover();
        this.spec = spec;
        setMediaItem(timeout);
    }

    public void parse(String key, Result result, boolean useParse, MediaMetadata metadata) {
        stopParse();
        resetKernelFailover();
        spec = PlaySpec.fromParse(result, key, metadata);
        parseJob = ParseJob.create(this).start(result, useParse);
    }

    private void stopParse() {
        if (parseJob != null) parseJob.stop();
        parseJob = null;
    }

    public void setMediaItem() {
        setMediaItem(Constant.TIMEOUT_PLAY);
    }

    private void setMediaItem(long timeout) {
        if (spec == null || spec.getUrl() == null) return;
        syncEngineKernel();
        setDanmakus(spec.getDanmakus());
        engine.start(spec.checkUa());
        App.post(runnable, timeout);
        callback.onPrepare();
        initTrack = false;
    }

    public void startBrowse(PlaySpec spec) {
        reset();
        clear();
        stopParse();
        start(spec, Constant.TIMEOUT_PLAY);
    }

    private void setDanmakus(List<Danmaku> items) {
        if (danPlayer != null) setDanmaku(items == null || items.isEmpty() ? Danmaku.empty() : items.get(0));
    }

    private void resetKernelFailover() {
        targetPlayerKernel = -1;
        originalPlayerKernel = PlayerKernelUtil.resolveAvailableKernel(Setting.getPlayerKernel());
        failedKernels = new boolean[PlayerKernelUtil.kernelCount()];
    }

    private boolean failoverKernel(String reason) {
        if (spec == null || spec.getUrl() == null) return false;
        if (failedKernels == null || failedKernels.length != PlayerKernelUtil.kernelCount()) resetKernelFailover();
        if (playerKernel >= 0 && playerKernel < failedKernels.length) failedKernels[playerKernel] = true;
        int next = PlayerKernelUtil.nextUntestedKernel(playerKernel, failedKernels);
        if (next < 0) {
            targetPlayerKernel = -1;
            Log.d(TAG_KERNEL_FAILOVER, "all kernels failed, restore=" + originalPlayerKernel + " reason=" + reason);
            return false;
        }
        long position = Math.max(0, getPosition());
        spec.setStartPositionMs(position);
        targetPlayerKernel = next;
        retry = 0;
        App.removeCallbacks(runnable);
        Log.d(TAG_KERNEL_FAILOVER, "switch failed kernel=" + playerKernel + " next=" + next + " position=" + position + " reason=" + reason);
        setMediaItem();
        return true;
    }

    private void handlePlaybackFailure(String msg) {
        if (failoverKernel(msg)) return;
        callback.onError(msg);
    }

    public void setDanmaku(Danmaku item) {
        if (spec != null) spec.setDanmaku(item);
        if (danPlayer != null) danPlayer.setDanmaku(item);
    }

    @Override
    public void onParseSuccess(Map<String, String> headers, String url, String from) {
        if (TextUtils.isEmpty(url) || UrlUtil.scheme(url).isEmpty()) {
            onParseError();
            return;
        }
        if (!TextUtils.isEmpty(from)) Notify.show(ResUtil.getString(R.string.parse_from, from));
        if (headers != null) headers.remove(HttpHeaders.RANGE);
        if (spec != null) spec.setHeaders(headers);
        if (spec != null) spec.setUrl(url);
        setMediaItem();
    }

    @Override
    public void onParseError() {
        callback.onError(ResUtil.getString(R.string.error_play_parse));
    }

    public interface Callback {

        void onPrepare();

        void onTracksChanged();

        void onTitlesChanged();

        void onError(String msg);

        void onPlayerDispose(boolean freshRenderSurface);

        void onPlayerRebuild(Player newPlayer);
    }

    private final Player.Listener listener = new Player.Listener() {

        @Override
        public void onPlaybackStateChanged(int state) {
            if (!PlayerStartupState.shouldKeepTimeout(state)) App.removeCallbacks(runnable);
        }

        @Override
        public void onVideoSizeChanged(@NonNull VideoSize size) {
            videoSize = size;
        }

        @Override
        public void onTracksChanged(@NonNull Tracks tracks) {
            if (tracks.isEmpty() || initTrack) return;
            setTrack(Track.find(getKey()));
            callback.onTracksChanged();
            initTrack = true;
        }

        @Override
        public void onPlayerError(@NonNull PlaybackException e) {
            PlayerEngine.ErrorAction action = engine.handleError(e);
            if (action == PlayerEngine.ErrorAction.RECOVERED) return;
            if (++retry > 2) {
                handlePlaybackFailure(engine.getErrorMessage(e));
                return;
            }
            switch (action) {
                case DECODE:
                    toggleDecode();
                    break;
                case FATAL:
                    handlePlaybackFailure(engine.getErrorMessage(e));
                    break;
            }
        }
    };
}
