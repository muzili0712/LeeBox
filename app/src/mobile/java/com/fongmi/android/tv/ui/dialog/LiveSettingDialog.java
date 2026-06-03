package com.fongmi.android.tv.ui.dialog;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewbinding.ViewBinding;

import com.fongmi.android.tv.R;
import com.fongmi.android.tv.databinding.DialogLiveSettingBinding;
import com.fongmi.android.tv.utils.ResUtil;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class LiveSettingDialog extends BaseDialog {

    private DialogLiveSettingBinding binding;
    private TextView[] menus;
    private View[] panels;
    private Listener listener;

    public static LiveSettingDialog create() {
        return new LiveSettingDialog();
    }

    public LiveSettingDialog show(FragmentActivity activity) {
        for (Fragment fragment : activity.getSupportFragmentManager().getFragments()) if (fragment instanceof BottomSheetDialogFragment) return this;
        listener = (Listener) activity;
        show(activity.getSupportFragmentManager(), null);
        return this;
    }

    @Override
    protected ViewBinding getBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return binding = DialogLiveSettingBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        menus = new TextView[]{binding.lineMenu, binding.scaleMenu, binding.decodeMenu, binding.changeMenu, binding.preferenceMenu, binding.subscriptionMenu};
        panels = new View[]{binding.linePanel, binding.scalePanel, binding.decodePanel, binding.changePanel, binding.preferencePanel, binding.subscriptionPanel};
        setMaxHeight();
        setValues();
        showPanel(0);
    }

    private void setMaxHeight() {
        int halfScreen = ResUtil.getScreenHeight(requireContext()) / 2;
        int contentHeight = ResUtil.dp2px(56 * menus.length);
        ViewGroup.LayoutParams params = binding.getRoot().getLayoutParams();
        params.height = Math.min(halfScreen, contentHeight);
        binding.getRoot().setLayoutParams(params);
    }

    @Override
    protected void initEvent() {
        binding.lineMenu.setOnClickListener(view -> showPanel(0));
        binding.scaleMenu.setOnClickListener(view -> showPanel(1));
        binding.decodeMenu.setOnClickListener(view -> showPanel(2));
        binding.changeMenu.setOnClickListener(view -> showPanel(3));
        binding.preferenceMenu.setOnClickListener(view -> showPanel(4));
        binding.subscriptionMenu.setOnClickListener(view -> showPanel(5));
        binding.lineText.setOnClickListener(view -> refresh(listener::onLiveSettingLine));
        binding.scaleText.setOnClickListener(view -> refresh(listener::onLiveSettingScale));
        binding.decodeText.setOnClickListener(view -> refresh(listener::onLiveSettingDecode));
        binding.changeText.setOnClickListener(view -> refresh(listener::onLiveSettingChange));
        binding.invertText.setOnClickListener(view -> refresh(listener::onLiveSettingInvert));
        binding.acrossText.setOnClickListener(view -> refresh(listener::onLiveSettingAcross));
        binding.changePreferenceText.setOnClickListener(view -> refresh(listener::onLiveSettingChange));
        binding.subscriptionText.setOnClickListener(view -> {
            dismiss();
            listener.onLiveSettingSubscription();
        });
    }

    private void showPanel(int index) {
        for (int i = 0; i < panels.length; i++) {
            panels[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            menus[i].setBackgroundResource(i == index ? R.drawable.shape_ui_selected : R.color.transparent);
        }
    }

    private void refresh(Runnable runnable) {
        runnable.run();
        setValues();
    }

    private void setValues() {
        binding.lineText.setText(listener.getLiveSettingLine());
        binding.scaleText.setText(listener.getLiveSettingScale());
        binding.decodeText.setText(listener.getLiveSettingDecode());
        binding.changeText.setText(listener.getLiveSettingChange());
        binding.invertText.setText(format(R.string.live_setting_invert, listener.getLiveSettingInvert()));
        binding.acrossText.setText(format(R.string.live_setting_across, listener.getLiveSettingAcross()));
        binding.changePreferenceText.setText(format(R.string.live_setting_change, listener.getLiveSettingChange()));
    }

    private String format(int resId, CharSequence value) {
        return getString(resId) + "  " + value;
    }

    @Override
    protected boolean transparent() {
        return true;
    }

    public interface Listener {

        CharSequence getLiveSettingLine();

        CharSequence getLiveSettingScale();

        CharSequence getLiveSettingDecode();

        CharSequence getLiveSettingChange();

        CharSequence getLiveSettingInvert();

        CharSequence getLiveSettingAcross();

        void onLiveSettingLine();

        void onLiveSettingScale();

        void onLiveSettingDecode();

        void onLiveSettingChange();

        void onLiveSettingInvert();

        void onLiveSettingAcross();

        void onLiveSettingPreference();

        void onLiveSettingSubscription();
    }
}
