package com.fongmi.android.tv.ui.dialog;

import android.content.Context;

import com.fongmi.android.tv.R;
import com.fongmi.android.tv.Setting;
import com.fongmi.android.tv.player.my.PlayerKernelUtil;
import com.fongmi.android.tv.utils.ResUtil;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.IntConsumer;

public class PlayerKernelDialog {

    public static void show(Context context, IntConsumer callback) {
        String[] labels = ResUtil.getStringArray(R.array.select_player_kernel);
        int[] kernels = PlayerKernelUtil.availableKernels();
        String[] items = new String[kernels.length];
        int checked = 0;
        int current = PlayerKernelUtil.resolveAvailableKernel(Setting.getPlayerKernel());
        for (int i = 0; i < kernels.length; i++) {
            items[i] = labels[kernels[i]];
            if (kernels[i] == current) checked = i;
        }
        new MaterialAlertDialogBuilder(context).setTitle(R.string.player_kernel).setNegativeButton(R.string.dialog_negative, null).setSingleChoiceItems(items, checked, (dialog, which) -> {
            callback.accept(kernels[which]);
            dialog.dismiss();
        }).show();
    }
}
