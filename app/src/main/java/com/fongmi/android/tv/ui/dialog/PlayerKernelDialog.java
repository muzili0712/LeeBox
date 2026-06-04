package com.fongmi.android.tv.ui.dialog;

import android.content.Context;

import com.fongmi.android.tv.R;
import com.fongmi.android.tv.Setting;
import com.fongmi.android.tv.utils.ResUtil;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.IntConsumer;

public class PlayerKernelDialog {

    public static void show(Context context, IntConsumer callback) {
        String[] kernels = ResUtil.getStringArray(R.array.select_player_kernel);
        new MaterialAlertDialogBuilder(context).setTitle(R.string.player_kernel).setNegativeButton(R.string.dialog_negative, null).setSingleChoiceItems(kernels, Setting.getPlayerKernel(), (dialog, which) -> {
            callback.accept(which);
            dialog.dismiss();
        }).show();
    }
}
