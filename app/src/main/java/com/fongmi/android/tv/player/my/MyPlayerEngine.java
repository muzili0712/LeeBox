package com.fongmi.android.tv.player.my;

import android.net.Uri;

import androidx.media3.common.C;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.Tracks;
import androidx.media3.common.util.UnstableApi;

import com.fongmi.android.tv.App;
import com.fongmi.android.tv.R;
import com.fongmi.android.tv.bean.Drm;
import com.fongmi.android.tv.bean.Sub;
import com.fongmi.android.tv.bean.Track;
import com.fongmi.android.tv.player.engine.PlaySpec;
import com.fongmi.android.tv.player.engine.PlayerEngine;
import com.fongmi.android.tv.utils.ResUtil;
import com.fongmi.android.tv.utils.UrlUtil;
import com.leeleo.player.base.player.KernelConfig;
import com.leeleo.player.base.player.PlayRequest;
import com.leeleo.player.base.player.PlayerDrmConfig;
import com.leeleo.player.base.player.PlayerKernel;
import com.leeleo.player.base.player.SubtitleSource;

import java.util.List;

@UnstableApi
public class MyPlayerEngine implements PlayerEngine {

    private final PlayerKernel kernel;
    private MyPlayerBridge player;
    private PlaySpec spec;
    private int decode;

    public MyPlayerEngine(PlayerKernel kernel, int decode, Player.Listener listener) {
        this.kernel = kernel;
        this.decode = decode;
        this.player = new MyPlayerBridge(App.get(), kernel, buildKernelConfig(), listener);
    }

    @Override
    public Player getPlayer() {
        return player;
    }

    @Override
    public void release() {
        player.release();
    }

    @Override
    public Player rebuild(Player.Listener listener) {
        player.release();
        player = new MyPlayerBridge(App.get(), kernel, buildKernelConfig(), listener);
        return player;
    }

    @Override
    public int getDecode() {
        return decode;
    }

    @Override
    public void setDecode(int decode) {
        this.decode = decode;
        player.setKernelConfig(buildKernelConfig());
    }

    @Override
    public boolean isHard() {
        return decode == HARD;
    }

    @Override
    public String getDecodeText() {
        return ResUtil.getStringArray(R.array.select_decode)[decode];
    }

    @Override
    public void start(PlaySpec spec) {
        this.spec = spec;
        player.start(toPlayRequest(spec));
    }

    @Override
    public void setMetadata(MediaMetadata data) {
    }

    @Override
    public boolean isLive() {
        return player.isCurrentMediaItemLive();
    }

    @Override
    public boolean isVod() {
        return !isLive();
    }

    @Override
    public void setTrack(List<Track> tracks) {
    }

    @Override
    public void resetTrack() {
    }

    @Override
    public boolean haveTrack(int type) {
        return false;
    }

    @Override
    public Tracks getCurrentTracks() {
        return Tracks.EMPTY;
    }

    @Override
    public String getErrorMessage(PlaybackException e) {
        return e.getMessage() == null ? player.getKernelName() : e.getMessage();
    }

    @Override
    public ErrorAction handleError(PlaybackException e) {
        return ErrorAction.FATAL;
    }

    private KernelConfig buildKernelConfig() {
        return new KernelConfig.Builder().enableHardwareDecode(isHard()).build();
    }

    private PlayRequest toPlayRequest(PlaySpec spec) {
        PlayRequest.Builder builder = new PlayRequest.Builder(spec.getUri())
                .setHeaders(spec.getHeaders())
                .setMimeType(spec.getFormat())
                .setMediaId(spec.getKey())
                .setStartPositionMs(spec.getStartPositionMs())
                .setDrmConfig(toDrm(spec.getDrm()))
                .setSubtitles(toSubtitles(spec.getSubs()));
        MediaMetadata metadata = spec.getMetadata();
        if (metadata != null) {
            if (metadata.title != null) builder.setTitle(metadata.title.toString());
            if (metadata.artist != null) builder.setArtist(metadata.artist.toString());
            if (metadata.artworkUri != null) builder.setArtworkUri(metadata.artworkUri.toString());
        }
        return builder.build();
    }

    private PlayerDrmConfig toDrm(Drm drm) {
        if (drm == null || C.UUID_NIL.equals(drm.getUUID())) return null;
        return new PlayerDrmConfig.Builder(drm.getUUID())
                .setLicenseUri(drm.getKey())
                .setLicenseRequestHeaders(drm.getHeader())
                .setMultiSession(!C.CLEARKEY_UUID.equals(drm.getUUID()))
                .setForceDefaultLicenseUri(drm.isForceKey())
                .build();
    }

    private List<SubtitleSource> toSubtitles(List<Sub> subs) {
        if (subs == null) return List.of();
        return subs.stream().map(this::toSubtitle).toList();
    }

    private SubtitleSource toSubtitle(Sub sub) {
        return new SubtitleSource.Builder(Uri.parse(UrlUtil.convert(sub.getUrl())))
                .setLabel(sub.getName())
                .setMimeType(sub.getFormat())
                .setLanguage(sub.getLang())
                .setSelectionFlags(sub.getFlag())
                .build();
    }
}
