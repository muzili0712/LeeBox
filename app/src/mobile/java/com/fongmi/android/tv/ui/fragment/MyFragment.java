package com.fongmi.android.tv.ui.fragment;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.viewbinding.ViewBinding;

import com.fongmi.android.tv.BuildConfig;
import com.fongmi.android.tv.R;
import com.fongmi.android.tv.Setting;
import com.fongmi.android.tv.api.config.LiveConfig;
import com.fongmi.android.tv.api.config.WallConfig;
import com.fongmi.android.tv.api.config.VodConfig;
import com.fongmi.android.tv.bean.Config;
import com.fongmi.android.tv.databinding.FragmentMyBinding;
import com.fongmi.android.tv.databinding.DialogSearchThreadBinding;
import com.fongmi.android.tv.event.ConfigEvent;
import com.fongmi.android.tv.impl.Callback;
import com.fongmi.android.tv.impl.ConfigCallback;
import com.fongmi.android.tv.ui.activity.FileActivity;
import com.fongmi.android.tv.ui.activity.HomeActivity;
import com.fongmi.android.tv.ui.activity.VideoActivity;
import com.fongmi.android.tv.ui.base.BaseFragment;
import com.fongmi.android.tv.ui.dialog.ConfigDialog;
import com.fongmi.android.tv.ui.dialog.LinkDialog;
import com.fongmi.android.tv.utils.FileChooser;
import com.fongmi.android.tv.utils.Notify;
import com.fongmi.android.tv.utils.PermissionUtil;
import com.github.catvod.utils.Path;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MyFragment extends BaseFragment implements ConfigCallback {

    private FragmentMyBinding mBinding;
    private int type;

    public static MyFragment newInstance() {
        return new MyFragment();
    }

    private HomeActivity getRoot() {
        return (HomeActivity) requireActivity();
    }

    @Override
    protected ViewBinding getBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return mBinding = FragmentMyBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        mBinding.version.setText("v" + BuildConfig.VERSION_NAME);
    }

    @Override
    protected void initEvent() {
        mBinding.subscription.setOnClickListener(this::onSubscription);
        mBinding.search.setOnClickListener(this::onSearch);
        mBinding.wallpaper.setOnClickListener(this::onWallpaper);
        mBinding.theme.setOnClickListener(this::onTheme);
        mBinding.local.setOnClickListener(this::onLocal);
        mBinding.link.setOnClickListener(this::onLink);
        mBinding.setting.setOnClickListener(this::onSetting);
        mBinding.channel.setOnClickListener(this::onChannel);
        mBinding.about.setOnClickListener(this::onAbout);
    }

    private void onSubscription(View view) {
        String[] items = {getString(R.string.my_sub_vod), getString(R.string.my_sub_live)};
        new MaterialAlertDialogBuilder(requireActivity()).setItems(items, (dialog, which) -> {
            type = which;
            ConfigDialog.create(this).launcher(configLauncher).type(type).show();
        }).show();
    }

    private void onSearch(View view) {
        DialogSearchThreadBinding binding = DialogSearchThreadBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireActivity()).setView(binding.getRoot()).create();
        initSearchThreadDialog(binding, dialog);
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    private void initSearchThreadDialog(DialogSearchThreadBinding binding, AlertDialog dialog) {
        LinearLayoutCompat[] options = {binding.option5, binding.option10, binding.option16, binding.option24, binding.option32, binding.option48};
        View[] checks = {binding.check5, binding.check10, binding.check16, binding.check24, binding.check32, binding.check48};
        int current = Setting.getSearchThread();
        for (int i = 0; i < options.length; i++) {
            int thread = Integer.parseInt(options[i].getTag().toString());
            boolean selected = thread == current;
            options[i].setBackgroundResource(selected ? R.drawable.shape_search_thread_item_selected : R.drawable.shape_search_thread_item);
            checks[i].setVisibility(selected ? View.VISIBLE : View.GONE);
            options[i].setOnClickListener(v -> {
                Setting.putSearchThread(Integer.parseInt(v.getTag().toString()));
                dialog.dismiss();
            });
        }
        binding.close.setOnClickListener(v -> dialog.dismiss());
    }

    private void onWallpaper(View view) {
        String[] items = {getString(R.string.my_wallpaper_local), getString(R.string.my_wallpaper_online)};
        new MaterialAlertDialogBuilder(requireActivity()).setTitle(R.string.my_wallpaper).setItems(items, (dialog, which) -> {
            if (which == 0) setLocalWallpaper();
            else setOnlineWallpaper();
        }).show();
    }

    private void setLocalWallpaper() {
        Setting.putWall(Setting.getWall() == 4 ? 1 : Setting.getWall() + 1);
        Setting.putWallType(0);
        ConfigEvent.wall();
    }

    private void setOnlineWallpaper() {
        if (WallConfig.get().getConfig().isEmpty()) {
            ConfigDialog.create(this).launcher(configLauncher).type(type = 2).show();
            return;
        }
        Setting.putWall(0);
        WallConfig.get().load(getCallback());
    }

    private void onTheme(View view) {
        int[] modes = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};
        String[] items = {getString(R.string.my_theme_system), getString(R.string.my_theme_light), getString(R.string.my_theme_dark)};
        new MaterialAlertDialogBuilder(requireActivity()).setTitle(R.string.my_theme).setSingleChoiceItems(items, getThemeIndex(modes), (dialog, which) -> {
            if (Setting.getTheme() == modes[which]) {
                dialog.dismiss();
                return;
            }
            Setting.putTheme(modes[which]);
            AppCompatDelegate.setDefaultNightMode(modes[which]);
            requireActivity().recreate();
            dialog.dismiss();
        }).show();
    }

    private int getThemeIndex(int[] modes) {
        for (int i = 0; i < modes.length; i++) if (modes[i] == Setting.getTheme()) return i;
        return 0;
    }

    private void onLocal(View view) {
        localLauncher.launch(new Intent(requireActivity(), FileActivity.class));
    }

    private void onLink(View view) {
        LinkDialog.create(this).launcher(localLauncher).show();
    }

    private void onSetting(View view) {
        getRoot().change(2);
    }

    private void onChannel(View view) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.my_channel_url))));
    }

    private void onAbout(View view) {
        new MaterialAlertDialogBuilder(requireActivity()).setTitle(R.string.my_brand).setMessage(getString(R.string.my_about_message, BuildConfig.VERSION_NAME)).setPositiveButton(R.string.dialog_positive, null).show();
    }

    @Override
    public void setConfig(Config config) {
        if (config.getUrl().startsWith("file")) {
            PermissionUtil.requestFile(this, allGranted -> load(config));
        } else {
            load(config);
        }
    }

    private void load(Config config) {
        switch (config.getType()) {
            case 0:
                VodConfig.load(config, getCallback());
                break;
            case 1:
                LiveConfig.load(config, getCallback());
                break;
            case 2:
                Setting.putWall(0);
                WallConfig.load(config, getCallback());
                break;
        }
    }

    private Callback getCallback() {
        return new Callback() {
            @Override
            public void start() {
                Notify.progress(requireActivity());
            }

            @Override
            public void success() {
                Notify.dismiss();
            }

            @Override
            public void error(String msg) {
                Notify.dismiss();
                Notify.show(msg);
            }
        };
    }

    private final ActivityResultLauncher<Intent> configLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null || result.getData().getData() == null) return;
        setConfig(Config.find("file:/" + FileChooser.getPathFromUri(result.getData().getData()).replace(Path.rootPath(), ""), type));
    });

    private final ActivityResultLauncher<Intent> localLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null || result.getData().getData() == null) return;
        VideoActivity.file(requireActivity(), FileChooser.getPathFromUri(result.getData().getData()));
    });
}
