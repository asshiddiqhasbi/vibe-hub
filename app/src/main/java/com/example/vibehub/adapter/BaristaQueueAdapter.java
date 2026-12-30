package com.example.vibehub.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.vibehub.R;
import com.example.vibehub.model.QueueRequestModel;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * Adapter RecyclerView untuk antrean masuk pada Mode Barista (Host).
 */
public class BaristaQueueAdapter extends RecyclerView.Adapter<BaristaQueueAdapter.BaristaViewHolder> {

    public interface OnBaristaActionListener {
        void onPlayNowClick(QueueRequestModel item);
        void onSkipClick(QueueRequestModel item);
    }

    private static final String[] PALETTE_COLORS = new String[]{
            "#1E6F50", "#B45309", "#7A4B31", "#2B6662", "#9A3412", "#4D7C0F"
    };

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
        holder.tvBaristaRank.setText(String.valueOf(position + 1));
        holder.tvBaristaSongTitle.setText(item.getSongTitle());
        if (holder.tvBaristaPriorityBadge != null) {
            boolean isPrio = item.isPriority() || item.getPriorityBidAmount() > 0;
            holder.tvBaristaPriorityBadge.setVisibility(isPrio ? View.VISIBLE : View.GONE);
            if (isPrio) {
                int bid = item.getPriorityBidAmount();
                holder.tvBaristaPriorityBadge.setText(bid >= 1000 ? "PRIORITY • Rp " + (bid / 1000) + "rb" : "PRIORITY");
            }
        }
        holder.tvBaristaArtist.setText(item.getArtist() + " • " + item.getTableNumber() + " • ▲ " + item.getVotes());

        // Bind Cover Art / Initial Fallback
        if (item.getCoverUrl() != null && !item.getCoverUrl().trim().isEmpty()) {
            holder.ivBaristaCover.setVisibility(View.VISIBLE);
            holder.tvBaristaInitial.setVisibility(View.GONE);
            Glide.with(context)
                    .load(item.getCoverUrl())
                    .centerCrop()
                    .into(holder.ivBaristaCover);
        } else {
            holder.ivBaristaCover.setVisibility(View.GONE);
            holder.tvBaristaInitial.setVisibility(View.VISIBLE);
            String initial = (item.getSongTitle() != null && !item.getSongTitle().isEmpty())
                    ? item.getSongTitle().substring(0, 1).toUpperCase()
                    : "♪";
            holder.tvBaristaInitial.setText(initial);
            String hexColor = PALETTE_COLORS[Math.abs(item.getSongTitle() != null ? item.getSongTitle().hashCode() : position) % PALETTE_COLORS.length];
            try {
                holder.cardBaristaCover.setCardBackgroundColor(Color.parseColor(hexColor));
            } catch (Exception ignored) {}
        }

        if (item.getNotes() != null && !item.getNotes().trim().isEmpty()) {
            holder.tvBaristaNotes.setVisibility(View.VISIBLE);
            holder.tvBaristaNotes.setText(item.getNotes().trim());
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
        MaterialCardView cardBaristaCover;
        ImageView ivBaristaCover;
        TextView tvBaristaInitial, tvBaristaRank, tvBaristaSongTitle, tvBaristaPriorityBadge, tvBaristaArtist, tvBaristaNotes;
        ImageButton btnBaristaPlayNow, btnBaristaSkip;

        public BaristaViewHolder(@NonNull View itemView) {
            super(itemView);
            cardBaristaCover = itemView.findViewById(R.id.cardBaristaCover);
            ivBaristaCover = itemView.findViewById(R.id.ivBaristaCover);
            tvBaristaInitial = itemView.findViewById(R.id.tvBaristaInitial);
            tvBaristaRank = itemView.findViewById(R.id.tvBaristaRank);
            tvBaristaSongTitle = itemView.findViewById(R.id.tvBaristaSongTitle);
            tvBaristaPriorityBadge = itemView.findViewById(R.id.tvBaristaPriorityBadge);
            tvBaristaArtist = itemView.findViewById(R.id.tvBaristaArtist);
            tvBaristaNotes = itemView.findViewById(R.id.tvBaristaNotes);
            btnBaristaPlayNow = itemView.findViewById(R.id.btnBaristaPlayNow);
            btnBaristaSkip = itemView.findViewById(R.id.btnBaristaSkip);
        }
    }
}

