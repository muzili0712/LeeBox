package com.fongmi.android.tv.ui.fragment;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewbinding.ViewBinding;

import com.fongmi.android.tv.databinding.FragmentLibraryBinding;
import com.fongmi.android.tv.ui.activity.HistoryActivity;
import com.fongmi.android.tv.ui.activity.KeepActivity;
import com.fongmi.android.tv.ui.base.BaseFragment;

public class LibraryFragment extends BaseFragment {

    private FragmentLibraryBinding mBinding;

    public static LibraryFragment newInstance() {
        return new LibraryFragment();
    }

    @Override
    protected ViewBinding getBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return mBinding = FragmentLibraryBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initEvent() {
        mBinding.history.setOnClickListener(view -> HistoryActivity.start(requireActivity()));
        mBinding.keep.setOnClickListener(view -> KeepActivity.start(requireActivity()));
    }
}
