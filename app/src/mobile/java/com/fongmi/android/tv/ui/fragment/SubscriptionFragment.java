package com.fongmi.android.tv.ui.fragment;

import android.app.Activity;
import android.content.Intent;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.viewbinding.ViewBinding;

import com.fongmi.android.tv.App;
import com.fongmi.android.tv.R;
import com.fongmi.android.tv.Setting;
import com.fongmi.android.tv.api.config.LiveConfig;
import com.fongmi.android.tv.api.config.VodConfig;
import com.fongmi.android.tv.api.config.WallConfig;
import com.fongmi.android.tv.bean.Config;
import com.fongmi.android.tv.bean.Live;
import com.fongmi.android.tv.databinding.FragmentSubscriptionBinding;
import com.fongmi.android.tv.event.ConfigEvent;
import com.fongmi.android.tv.impl.Callback;
import com.fongmi.android.tv.impl.ConfigCallback;
import com.fongmi.android.tv.ui.activity.HomeActivity;
import com.fongmi.android.tv.ui.adapter.SubscriptionAdapter;
import com.fongmi.android.tv.ui.base.BaseFragment;
import com.fongmi.android.tv.ui.dialog.ConfigDialog;
import com.fongmi.android.tv.utils.FileChooser;
import com.fongmi.android.tv.utils.Notify;
import com.fongmi.android.tv.utils.PermissionUtil;
import com.fongmi.android.tv.utils.Task;
import com.github.catvod.utils.Path;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class SubscriptionFragment extends BaseFragment implements ConfigCallback, SubscriptionAdapter.OnClickListener {

    private FragmentSubscriptionBinding mBinding;
    private SubscriptionAdapter mAdapter;
    private boolean liveSyncing;
    private int type;

    public static SubscriptionFragment newInstance() {
        return new SubscriptionFragment();
    }

    private HomeActivity getRoot() {
        return (HomeActivity) requireActivity();
    }

    @Override
    protected ViewBinding getBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return mBinding = FragmentSubscriptionBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        mAdapter = new SubscriptionAdapter(this);
        mBinding.recycler.setLayoutManager(new LinearLayoutManager(requireActivity()));
        mBinding.recycler.setAdapter(mAdapter);
        selectType(0);
    }

    @Override
    protected void initEvent() {
        mBinding.toolbar.setNavigationOnClickListener(view -> getRoot().change(1));
        mBinding.add.setOnClickListener(this::onAdd);
        mBinding.importLocal.setOnClickListener(this::onImport);
        mBinding.tabVod.setOnClickListener(view -> selectType(0));
        mBinding.tabLive.setOnClickListener(view -> selectType(1));
        mBinding.tabWall.setOnClickListener(view -> selectType(2));
    }

    private void onAdd(View view) {
        ConfigDialog.create(this).launcher(configLauncher).type(type).show();
    }

    private void onImport(View view) {
        FileChooser.from(configLauncher).show();
    }

    private void selectType(int type) {
        this.type = type;
        setTabState(type);
        if (type == 1) syncLiveSubscriptions();
        refreshList();
    }

    private void syncLiveSubscriptions() {
        if (liveSyncing) return;
        liveSyncing = true;
        Task.execute(() -> {
            VodConfig.syncLiveConfigsFromSubscriptions();
            App.post(() -> {
                liveSyncing = false;
                if (isAdded() && type == 1) refreshList();
            });
        });
    }

    private void setTabState(int type) {
        mBinding.tabVodText.setTextColor(getColor(type == 0));
        mBinding.tabLiveText.setTextColor(getColor(type == 1));
        mBinding.tabWallText.setTextColor(getColor(type == 2));
        mBinding.tabVodIndicator.setVisibility(type == 0 ? View.VISIBLE : View.INVISIBLE);
        mBinding.tabLiveIndicator.setVisibility(type == 1 ? View.VISIBLE : View.INVISIBLE);
        mBinding.tabWallIndicator.setVisibility(type == 2 ? View.VISIBLE : View.INVISIBLE);
    }

    private int getColor(boolean selected) {
        return ContextCompat.getColor(requireActivity(), selected ? R.color.accent : R.color.ui_text_secondary);
    }

    private void refreshList() {
        mAdapter.setItems(type, getCurrentUrls(type));
        mBinding.empty.setVisibility(mAdapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private List<String> getCurrentUrls(int type) {
        List<String> urls = new ArrayList<>();
        String current = getCurrentUrl(type);
        if (type == 1 && current.equals(VodConfig.getUrl())) {
            Live live = LiveConfig.get().getHome();
            if (!live.getUrl().isEmpty()) urls.add(live.getUrl());
            else if (!TextUtils.isEmpty(current)) urls.add(current);
        } else if (!TextUtils.isEmpty(current)) {
            urls.add(current);
        }
        return urls;
    }

    private String getCurrentUrl(int type) {
        switch (type) {
            case 0:
                return VodConfig.get().getConfig().getUrl();
            case 1:
                return LiveConfig.get().getConfig().getUrl();
            case 2:
                return WallConfig.get().getConfig().getUrl();
            default:
                return "";
        }
    }

    @Override
    public void onItemClick(Config item) {
        setConfig(item);
    }

    @Override
    public void onDeleteClick(Config item) {
        new MaterialAlertDialogBuilder(requireActivity()).setTitle(R.string.subscription_delete_title).setMessage(R.string.subscription_delete_message).setNegativeButton(R.string.dialog_negative, null).setPositiveButton(R.string.dialog_positive, (dialog, which) -> delete(item)).show();
    }

    private void delete(Config item) {
        boolean current = !TextUtils.isEmpty(item.getUrl()) && item.getUrl().equals(getCurrentUrl(item.getType()));
        item.delete();
        refreshList();
        if (!current) return;
        List<Config> items = getAvailableConfigs(item.getType());
        if (items.isEmpty()) {
            ConfigEvent.common();
        } else {
            setConfig(items.get(0));
        }
    }

    private List<Config> getAvailableConfigs(int type) {
        if (type != 1) return Config.getAll(type);
        Set<String> vodUrls = new HashSet<>();
        List<Config> items = new ArrayList<>();
        for (Config item : Config.getAll(0)) if (!TextUtils.isEmpty(item.getUrl())) vodUrls.add(item.getUrl());
        for (Config item : Config.getAll(type)) if (!vodUrls.contains(item.getUrl())) items.add(item);
        return items;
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
        type = config.getType();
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
                refreshList();
            }

            @Override
            public void error(String msg) {
                Notify.dismiss();
                Notify.show(msg);
                refreshList();
            }
        };
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (hidden || mAdapter == null) return;
        refreshList();
    }

    private final ActivityResultLauncher<Intent> configLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null || result.getData().getData() == null) return;
        setConfig(Config.find("file:/" + FileChooser.getPathFromUri(result.getData().getData()).replace(Path.rootPath(), ""), type));
    });
}
