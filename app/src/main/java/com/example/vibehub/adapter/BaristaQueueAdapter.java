package com.example.vibehub.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vibehub.R;
import com.example.vibehub.model.QueueRequestModel;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Adapter RecyclerView untuk antrean masuk pada Mode Barista (Host).
 */
public class BaristaQueueAdapter extends RecyclerView.Adapter<BaristaQueueAdapter.BaristaViewHolder> {

    public interface OnBaristaActionListener {
        void onPlayNowClick(QueueRequestModel item);
        void onSkipClick(QueueRequestModel item);
    }

    private final Context context;
    private final List<QueueRequestModel> queueList;
    private final OnBaristaActionListener listener;

    public BaristaQueueAdapter(Context context, List<QueueRequestModel> queueList, OnBaristaActionListener listener) {
        this.context = context;
        this.queueList = queueList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public BaristaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_barista_queue, parent, false);
        return new BaristaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BaristaViewHolder holder, int position) {
        QueueRequestModel item = queueList.get(position);
        holder.tvBaristaRank.setText("#" + (position + 1));
        holder.tvBaristaSongTitle.setText(item.getSongTitle());
        holder.tvBaristaArtist.setText(item.getArtist() + " • " + item.getTableNumber()
                + " (" + item.getRequesterName() + ") • ▲ " + item.getVotes() + " Votes");

        if (item.getNotes() != null && !item.getNotes().trim().isEmpty()) {
            holder.tvBaristaNotes.setVisibility(View.VISIBLE);
            holder.tvBaristaNotes.setText("\"" + item.getNotes().trim() + "\"");
        } else {
            holder.tvBaristaNotes.setVisibility(View.GONE);
        }

        holder.btnBaristaPlayNow.setOnClickListener(v -> {
            if (listener != null) listener.onPlayNowClick(item);
        });

        holder.btnBaristaSkip.setOnClickListener(v -> {
            if (listener != null) listener.onSkipClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return queueList.size();
    }

    static class BaristaViewHolder extends RecyclerView.ViewHolder {
        TextView tvBaristaRank, tvBaristaSongTitle, tvBaristaArtist, tvBaristaNotes;
        MaterialButton btnBaristaPlayNow, btnBaristaSkip;

        public BaristaViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBaristaRank = itemView.findViewById(R.id.tvBaristaRank);
            tvBaristaSongTitle = itemView.findViewById(R.id.tvBaristaSongTitle);
            tvBaristaArtist = itemView.findViewById(R.id.tvBaristaArtist);
            tvBaristaNotes = itemView.findViewById(R.id.tvBaristaNotes);
            btnBaristaPlayNow = itemView.findViewById(R.id.btnBaristaPlayNow);
            btnBaristaSkip = itemView.findViewById(R.id.btnBaristaSkip);
        }
    }
}
