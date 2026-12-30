package com.example.vibehub.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.vibehub.R;
import com.example.vibehub.model.QueueRequestModel;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * Adapter RecyclerView untuk daftar Antrean Live dengan tata letak visual cover art.
 */
public class QueueAdapter extends RecyclerView.Adapter<QueueAdapter.QueueViewHolder> {

    public interface OnQueueInteractionListener {
        void onUpvoteClick(QueueRequestModel item, int position);
        void onItemClick(QueueRequestModel item);
    }

    private static final String[] PALETTE_COLORS = new String[]{
            "#1E6F50", "#B45309", "#7A4B31", "#2B6662", "#9A3412", "#4D7C0F"
    };

    private final Context context;
    private final List<QueueRequestModel> queueList;
    private final OnQueueInteractionListener listener;

    public QueueAdapter(Context context, List<QueueRequestModel> queueList, OnQueueInteractionListener listener) {
        this.context = context;
        this.queueList = queueList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public QueueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_queue, parent, false);
        return new QueueViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull QueueViewHolder holder, int position) {
        QueueRequestModel item = queueList.get(position);
        int rank = position + 1;

        holder.tvRankNumber.setText(String.valueOf(rank));
        holder.tvQueueSongTitle.setText(item.getSongTitle());

        String meta = item.getArtist() + " • " + item.getTableNumber();
        if (item.isMyRequest()) {
            meta += " • Milikku";
        }
        holder.tvQueueArtist.setText(meta);

        // Bind Cover Art / Initial Fallback
        if (item.getCoverUrl() != null && !item.getCoverUrl().trim().isEmpty()) {
            holder.ivQueueCover.setVisibility(View.VISIBLE);
            holder.tvQueueInitial.setVisibility(View.GONE);
            Glide.with(context)
                    .load(item.getCoverUrl())
                    .centerCrop()
                    .into(holder.ivQueueCover);
        } else {
            holder.ivQueueCover.setVisibility(View.GONE);
            holder.tvQueueInitial.setVisibility(View.VISIBLE);
            String initial = (item.getSongTitle() != null && !item.getSongTitle().isEmpty())
                    ? item.getSongTitle().substring(0, 1).toUpperCase()
                    : "♪";
            holder.tvQueueInitial.setText(initial);
            String hexColor = PALETTE_COLORS[Math.abs(item.getSongTitle() != null ? item.getSongTitle().hashCode() : position) % PALETTE_COLORS.length];
            try {
                holder.cardQueueCover.setCardBackgroundColor(Color.parseColor(hexColor));
            } catch (Exception ignored) {}
        }

        if (item.isPriority() || item.getPriorityBidAmount() > 0) {
            holder.tvUpNextBadge.setVisibility(View.VISIBLE);
            int bid = item.getPriorityBidAmount();
            holder.tvUpNextBadge.setText(bid >= 1000 ? "PRIORITY • Rp " + (bid / 1000) + "rb" : "PRIORITY");
            holder.tvUpNextBadge.setBackgroundResource(R.drawable.bg_pill_amber);
            holder.tvUpNextBadge.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_amber));
            holder.tvRankNumber.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_amber));
        } else if (rank == 1) {
            holder.tvUpNextBadge.setVisibility(View.VISIBLE);
            holder.tvUpNextBadge.setText("BERIKUTNYA");
            holder.tvUpNextBadge.setBackgroundResource(R.drawable.bg_pill_green);
            holder.tvUpNextBadge.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_green));
            holder.tvRankNumber.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_green));
        } else {
            holder.tvUpNextBadge.setVisibility(View.GONE);
            holder.tvRankNumber.setTextColor(ContextCompat.getColor(context, R.color.vh_text_muted));
        }

        if (item.getNotes() != null && !item.getNotes().trim().isEmpty()) {
            holder.tvQueueNotes.setVisibility(View.VISIBLE);
            holder.tvQueueNotes.setText("“" + item.getNotes().trim() + "”");
        } else {
            holder.tvQueueNotes.setVisibility(View.GONE);
        }

        holder.tvVoteCount.setText(String.valueOf(item.getVotes()));
        if (item.isUpvotedByMe()) {
            holder.btnUpvote.setBackgroundResource(R.drawable.bg_pill_green);
            holder.ivUpvoteIcon.setColorFilter(ContextCompat.getColor(context, R.color.vh_accent_green));
            holder.tvVoteCount.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_green));
        } else {
            holder.btnUpvote.setBackgroundResource(R.drawable.bg_pill_dark);
            holder.ivUpvoteIcon.setColorFilter(ContextCompat.getColor(context, R.color.vh_text_secondary));
            holder.tvVoteCount.setTextColor(ContextCompat.getColor(context, R.color.vh_text_primary));
        }

        holder.btnUpvote.setOnClickListener(v -> {
            v.animate().scaleX(1.18f).scaleY(1.18f).setDuration(100).withEndAction(() ->
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start()
            ).start();
            if (listener != null) {
                listener.onUpvoteClick(item, holder.getAdapterPosition());
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return queueList.size();
    }

    static class QueueViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardQueueCover;
        ImageView ivQueueCover, ivUpvoteIcon;
        TextView tvQueueInitial, tvRankNumber, tvQueueSongTitle, tvUpNextBadge, tvQueueArtist, tvQueueNotes, tvVoteCount;
        LinearLayout btnUpvote;

        public QueueViewHolder(@NonNull View itemView) {
            super(itemView);
            cardQueueCover = itemView.findViewById(R.id.cardQueueCover);
            ivQueueCover = itemView.findViewById(R.id.ivQueueCover);
            tvQueueInitial = itemView.findViewById(R.id.tvQueueInitial);
            tvRankNumber = itemView.findViewById(R.id.tvRankNumber);
            tvQueueSongTitle = itemView.findViewById(R.id.tvQueueSongTitle);
            tvUpNextBadge = itemView.findViewById(R.id.tvUpNextBadge);
            tvQueueArtist = itemView.findViewById(R.id.tvQueueArtist);
            tvQueueNotes = itemView.findViewById(R.id.tvQueueNotes);
            btnUpvote = itemView.findViewById(R.id.btnUpvote);
            ivUpvoteIcon = itemView.findViewById(R.id.ivUpvoteIcon);
            tvVoteCount = itemView.findViewById(R.id.tvVoteCount);
        }
    }
}

