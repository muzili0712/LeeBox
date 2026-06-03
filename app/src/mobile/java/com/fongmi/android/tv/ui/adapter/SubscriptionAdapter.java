package com.fongmi.android.tv.ui.adapter;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fongmi.android.tv.R;
import com.fongmi.android.tv.bean.Config;
import com.fongmi.android.tv.databinding.AdapterSubscriptionBinding;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SubscriptionAdapter extends RecyclerView.Adapter<SubscriptionAdapter.ViewHolder> {

    private final OnClickListener listener;
    private final List<Config> mItems;
    private final Set<String> currentUrls;

    public SubscriptionAdapter(OnClickListener listener) {
        this.listener = listener;
        this.mItems = new ArrayList<>();
        this.currentUrls = new HashSet<>();
    }

    public interface OnClickListener {

        void onItemClick(Config item);

        void onDeleteClick(Config item);
    }

    public void setItems(int type, String currentUrl) {
        this.currentUrls.clear();
        if (!TextUtils.isEmpty(currentUrl)) this.currentUrls.add(currentUrl);
        setItems(type);
    }

    public void setItems(int type, List<String> currentUrls) {
        this.currentUrls.clear();
        for (String url : currentUrls) if (!TextUtils.isEmpty(url)) this.currentUrls.add(url);
        setItems(type);
    }

    private void setItems(int type) {
        this.mItems.clear();
        if (type == 1) {
            Set<String> vodUrls = new HashSet<>();
            for (Config item : Config.getAll(0)) if (!TextUtils.isEmpty(item.getUrl())) vodUrls.add(item.getUrl());
            for (Config item : Config.getAll(type)) if (!vodUrls.contains(item.getUrl())) this.mItems.add(item);
        } else {
            this.mItems.addAll(Config.getAll(type));
        }
        notifyDataSetChanged();
    }

    public List<Config> getItems() {
        return mItems;
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(AdapterSubscriptionBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Config item = mItems.get(position);
        boolean selected = !TextUtils.isEmpty(item.getUrl()) && currentUrls.contains(item.getUrl());
        holder.binding.getRoot().setBackgroundResource(selected ? R.drawable.shape_subscription_card_selected : R.drawable.shape_subscription_card);
        holder.binding.index.setText(String.valueOf(position + 1));
        holder.binding.index.setVisibility(selected ? View.GONE : View.VISIBLE);
        holder.binding.check.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
        holder.binding.current.setVisibility(selected ? View.VISIBLE : View.GONE);
        holder.binding.name.setText(getName(item));
        holder.binding.url.setText(item.getUrl());
        holder.binding.getRoot().setOnClickListener(v -> listener.onItemClick(item));
        holder.binding.delete.setOnClickListener(v -> listener.onDeleteClick(item));
    }

    private String getName(Config item) {
        if (!TextUtils.isEmpty(item.getName())) return item.getName();
        if (TextUtils.isEmpty(item.getUrl())) return "";
        String url = item.getUrl();
        int end = url.indexOf('?');
        String value = end > 0 ? url.substring(0, end) : url;
        int slash = Math.max(value.lastIndexOf('/'), value.lastIndexOf('\\'));
        if (slash >= 0 && slash < value.length() - 1) value = value.substring(slash + 1);
        return TextUtils.isEmpty(value) ? url : value;
    }

    public class ViewHolder extends RecyclerView.ViewHolder {

        private final AdapterSubscriptionBinding binding;

        ViewHolder(@NonNull AdapterSubscriptionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
