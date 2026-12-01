package com.example.vibehub.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.vibehub.R;
import com.example.vibehub.model.SongModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * Adapter RecyclerView untuk Katalog Lagu Kafe pada Mode Pengunjung.
 */
public class SongCatalogAdapter extends RecyclerView.Adapter<SongCatalogAdapter.SongViewHolder> {

    public interface OnSongRequestClickListener {
        void onRequestSong(SongModel song);
    }

    private final Context context;
    private final List<SongModel> songList;
    private final OnSongRequestClickListener listener;

    public SongCatalogAdapter(Context context, List<SongModel> songList, OnSongRequestClickListener listener) {
        this.context = context;
        this.songList = songList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SongViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_song_catalog, parent, false);
        return new SongViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SongViewHolder holder, int position) {
        SongModel song = songList.get(position);
        holder.tvCatalogTitle.setText(song.getTitle());
        holder.tvCatalogArtist.setText(song.getArtist());
        holder.tvCatalogGenre.setText(song.getGenre());
        holder.tvCatalogDuration.setText(song.getFormattedDuration());

        if (song.getCoverUrl() != null && !song.getCoverUrl().trim().isEmpty()) {
            holder.ivCatalogCover.setVisibility(View.VISIBLE);
            holder.tvSongInitial.setVisibility(View.GONE);
            Glide.with(context)
                    .load(song.getCoverUrl())
                    .centerCrop()
                    .into(holder.ivCatalogCover);
        } else {
            holder.ivCatalogCover.setVisibility(View.GONE);
            holder.tvSongInitial.setVisibility(View.VISIBLE);
            String initial = (song.getTitle() != null && !song.getTitle().isEmpty())
                    ? song.getTitle().substring(0, 1).toUpperCase()
                    : "♪";
            holder.tvSongInitial.setText(initial);

            try {
                holder.cardSongAvatar.setCardBackgroundColor(Color.parseColor(song.getAccentColorHex()));
            } catch (Exception e) {
                holder.cardSongAvatar.setCardBackgroundColor(Color.parseColor("#1DB954"));
            }
        }

        holder.btnQuickRequest.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRequestSong(song);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRequestSong(song);
            }
        });
    }

    @Override
    public int getItemCount() {
        return songList.size();
    }

    static class SongViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardSongAvatar;
        ImageView ivCatalogCover;
        TextView tvSongInitial, tvCatalogTitle, tvCatalogArtist, tvCatalogGenre, tvCatalogDuration;
        MaterialButton btnQuickRequest;

        public SongViewHolder(@NonNull View itemView) {
            super(itemView);
            cardSongAvatar = itemView.findViewById(R.id.cardSongAvatar);
            ivCatalogCover = itemView.findViewById(R.id.ivCatalogCover);
            tvSongInitial = itemView.findViewById(R.id.tvSongInitial);
            tvCatalogTitle = itemView.findViewById(R.id.tvCatalogTitle);
            tvCatalogArtist = itemView.findViewById(R.id.tvCatalogArtist);
            tvCatalogGenre = itemView.findViewById(R.id.tvCatalogGenre);
            tvCatalogDuration = itemView.findViewById(R.id.tvCatalogDuration);
            btnQuickRequest = itemView.findViewById(R.id.btnQuickRequest);
        }
    }
}
