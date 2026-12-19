package com.salman.distancemeter.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.salman.distancemeter.data.Measurement;
import com.salman.distancemeter.data.RecordFormatter;
import com.salman.distancemeter.databinding.ItemHistoryBinding;
import com.salman.distancemeter.util.ThumbnailUtil;

import java.util.ArrayList;
import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.Holder> {

    public interface Listener {
        void onMenuClicked(View anchor, Measurement measurement);
    }

    private final List<Measurement> items = new ArrayList<>();
    private final Listener listener;

    public HistoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Measurement> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHistoryBinding binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.getContext()),
                parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final Measurement m = items.get(position);
        Context context = holder.binding.getRoot().getContext();
        holder.binding.itemType.setText(RecordFormatter.typeLabel(context, m.type));
        holder.binding.itemValue.setText(RecordFormatter.valueText(context, m));
        holder.binding.itemLabel.setText(m.label);
        holder.binding.itemLabel.setVisibility(m.label.isEmpty() ? View.GONE : View.VISIBLE);
        holder.binding.itemDate.setText(RecordFormatter.dateText(m));
        Bitmap thumb = ThumbnailUtil.decode(m.thumb);
        if (thumb != null) {
            holder.binding.itemThumb.setImageBitmap(thumb);
            holder.binding.itemThumb.setVisibility(View.VISIBLE);
        } else {
            holder.binding.itemThumb.setImageDrawable(null);
            holder.binding.itemThumb.setVisibility(View.GONE);
        }
        holder.binding.itemMenu.setOnClickListener(v -> listener.onMenuClicked(v, m));
        holder.binding.getRoot().setOnClickListener(v -> listener.onMenuClicked(holder.binding.itemMenu, m));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemHistoryBinding binding;

        Holder(ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
