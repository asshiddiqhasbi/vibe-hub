package com.example.vibehub.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vibehub.R;
import com.example.vibehub.model.QueueRequestModel;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Adapter RecyclerView untuk Riwayat Request Meja Saya pada Mode Pengunjung.
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    public interface OnHistoryActionListener {
        void onEditClick(QueueRequestModel item);
        void onDeleteClick(QueueRequestModel item);
        void onItemClick(QueueRequestModel item);
    }

    private final Context context;
    private final List<QueueRequestModel> historyList;
    private final OnHistoryActionListener listener;

    public HistoryAdapter(Context context, List<QueueRequestModel> historyList, OnHistoryActionListener listener) {
        this.context = context;
        this.historyList = historyList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        QueueRequestModel item = historyList.get(position);
        holder.tvHistoryTitle.setText(item.getSongTitle());
        holder.tvHistoryArtist.setText(item.getArtist() + " • " + item.getTableNumber());
        holder.tvHistoryVotes.setText("▲ " + item.getVotes() + " Upvotes");

        if (item.getNotes() != null && !item.getNotes().trim().isEmpty()) {
            holder.tvHistoryNotes.setVisibility(View.VISIBLE);
            holder.tvHistoryNotes.setText("\"" + item.getNotes().trim() + "\"");
        } else {
            holder.tvHistoryNotes.setVisibility(View.GONE);
        }

        if (item.isPlaying()) {
            holder.tvHistoryStatus.setText("SEDANG DIPUTAR");
            holder.tvHistoryStatus.setBackgroundResource(R.drawable.bg_pill_cyan);
            holder.tvHistoryStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_cyan));
            holder.btnHistoryEdit.setVisibility(View.GONE);
            holder.btnHistoryDelete.setVisibility(View.GONE);
        } else if (item.isFinished()) {
            holder.tvHistoryStatus.setText("SELESAI DIPUTAR");
            holder.tvHistoryStatus.setBackgroundResource(R.drawable.bg_pill_green);
            holder.tvHistoryStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_green));
            holder.btnHistoryEdit.setVisibility(View.GONE);
            holder.btnHistoryDelete.setVisibility(View.GONE);
        } else {
            holder.tvHistoryStatus.setText("DALAM ANTREAN");
            holder.tvHistoryStatus.setBackgroundResource(R.drawable.bg_pill_amber);
            holder.tvHistoryStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_amber));
            holder.btnHistoryEdit.setVisibility(View.VISIBLE);
            holder.btnHistoryDelete.setVisibility(View.VISIBLE);
        }

        holder.btnHistoryEdit.setOnClickListener(v -> {
            if (listener != null) listener.onEditClick(item);
        });

        holder.btnHistoryDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteClick(item);
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return historyList.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvHistoryTitle, tvHistoryArtist, tvHistoryStatus, tvHistoryNotes, tvHistoryVotes;
        MaterialButton btnHistoryEdit, btnHistoryDelete;

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHistoryTitle = itemView.findViewById(R.id.tvHistoryTitle);
            tvHistoryArtist = itemView.findViewById(R.id.tvHistoryArtist);
            tvHistoryStatus = itemView.findViewById(R.id.tvHistoryStatus);
            tvHistoryNotes = itemView.findViewById(R.id.tvHistoryNotes);
            tvHistoryVotes = itemView.findViewById(R.id.tvHistoryVotes);
            btnHistoryEdit = itemView.findViewById(R.id.btnHistoryEdit);
            btnHistoryDelete = itemView.findViewById(R.id.btnHistoryDelete);
        }
    }
}
