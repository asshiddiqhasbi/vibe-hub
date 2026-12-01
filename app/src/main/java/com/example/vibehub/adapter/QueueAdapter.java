package com.example.vibehub.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vibehub.R;
import com.example.vibehub.model.QueueRequestModel;

import java.util.List;

/**
 * Adapter RecyclerView untuk daftar Antrean Live pada Mode Pengunjung.
 */
public class QueueAdapter extends RecyclerView.Adapter<QueueAdapter.QueueViewHolder> {

    public interface OnQueueInteractionListener {
        void onUpvoteClick(QueueRequestModel item, int position);
        void onItemClick(QueueRequestModel item);
    }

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

        holder.tvRankNumber.setText("#" + rank);
        holder.tvQueueSongTitle.setText(item.getSongTitle());
        holder.tvQueueArtist.setText(item.getArtist() + " • " + item.getGenre() + " • " + item.getFormattedDuration());
        holder.tvQueueRequester.setText(item.getTableNumber() + " • " + item.getRequesterName());

        if (rank == 1) {
            holder.tvUpNextBadge.setVisibility(View.VISIBLE);
            holder.layoutRankBadge.setBackgroundResource(R.drawable.bg_pill_amber);
            holder.tvRankNumber.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_amber));
        } else {
            holder.tvUpNextBadge.setVisibility(View.GONE);
            holder.layoutRankBadge.setBackgroundResource(R.drawable.bg_pill_dark);
            holder.tvRankNumber.setTextColor(ContextCompat.getColor(context, R.color.vh_text_primary));
        }

        holder.tvQueueMineBadge.setVisibility(item.isMyRequest() ? View.VISIBLE : View.GONE);

        if (item.getNotes() != null && !item.getNotes().trim().isEmpty()) {
            holder.tvQueueNotes.setVisibility(View.VISIBLE);
            holder.tvQueueNotes.setText("\"" + item.getNotes().trim() + "\"");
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
        LinearLayout layoutRankBadge, btnUpvote;
        TextView tvRankNumber, tvQueueSongTitle, tvUpNextBadge, tvQueueArtist, tvQueueRequester, tvQueueMineBadge, tvQueueNotes, tvVoteCount;
        ImageView ivUpvoteIcon;

        public QueueViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutRankBadge = itemView.findViewById(R.id.layoutRankBadge);
            tvRankNumber = itemView.findViewById(R.id.tvRankNumber);
            tvQueueSongTitle = itemView.findViewById(R.id.tvQueueSongTitle);
            tvUpNextBadge = itemView.findViewById(R.id.tvUpNextBadge);
            tvQueueArtist = itemView.findViewById(R.id.tvQueueArtist);
            tvQueueRequester = itemView.findViewById(R.id.tvQueueRequester);
            tvQueueMineBadge = itemView.findViewById(R.id.tvQueueMineBadge);
            tvQueueNotes = itemView.findViewById(R.id.tvQueueNotes);
            btnUpvote = itemView.findViewById(R.id.btnUpvote);
            ivUpvoteIcon = itemView.findViewById(R.id.ivUpvoteIcon);
            tvVoteCount = itemView.findViewById(R.id.tvVoteCount);
        }
    }
}
