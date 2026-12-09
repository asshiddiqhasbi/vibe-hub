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
import com.example.vibehub.model.SongModel;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * Adapter RecyclerView untuk manajemen Katalog Lagu Kafe pada Mode Barista.
 */
public class BaristaCatalogAdapter extends RecyclerView.Adapter<BaristaCatalogAdapter.SongHolder> {

    public interface OnCatalogActionListener {
        void onPlaySong(SongModel song);
        void onDeleteSong(SongModel song);
    }

    private final Context context;
    private final List<SongModel> songs;
    private final OnCatalogActionListener listener;

    public BaristaCatalogAdapter(Context context, List<SongModel> songs, OnCatalogActionListener listener) {
        this.context = context;
        this.songs = songs;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SongHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_barista_song, parent, false);
        return new SongHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SongHolder holder, int position) {
        SongModel song = songs.get(position);
        holder.tvBaristaCatTitle.setText(song.getTitle());
        holder.tvBaristaCatArtist.setText(song.getArtist() + " • " + song.getGenre() + " • " + song.getFormattedDuration());

        boolean hasAudio = song.getAudioUrl() != null && !song.getAudioUrl().trim().isEmpty();
        holder.tvBaristaAudioBadge.setVisibility(hasAudio ? View.VISIBLE : View.GONE);

        if (song.getCoverUrl() != null && !song.getCoverUrl().trim().isEmpty()) {
            holder.ivBaristaSongCover.setVisibility(View.VISIBLE);
            holder.tvBaristaSongInitial.setVisibility(View.GONE);
            Glide.with(context).load(song.getCoverUrl()).centerCrop().into(holder.ivBaristaSongCover);
        } else {
            holder.ivBaristaSongCover.setVisibility(View.GONE);
            holder.tvBaristaSongInitial.setVisibility(View.VISIBLE);
            String initial = (song.getTitle() != null && !song.getTitle().isEmpty())
                    ? song.getTitle().substring(0, 1).toUpperCase()
                    : "♪";
            holder.tvBaristaSongInitial.setText(initial);
            try {
                holder.cardBaristaSongAvatar.setCardBackgroundColor(Color.parseColor(song.getAccentColorHex()));
            } catch (Exception e) {
                holder.cardBaristaSongAvatar.setCardBackgroundColor(Color.parseColor("#8B5CF6"));
            }
        }

        holder.btnBaristaPlaySong.setOnClickListener(v -> {
            if (listener != null) listener.onPlaySong(song);
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onPlaySong(song);
        });

        holder.btnBaristaDeleteSong.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteSong(song);
        });
    }

    @Override
    public int getItemCount() {
        return songs.size();
    }

    static class SongHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardBaristaSongAvatar;
        ImageView ivBaristaSongCover;
        TextView tvBaristaSongInitial, tvBaristaCatTitle, tvBaristaCatArtist, tvBaristaAudioBadge;
        ImageButton btnBaristaPlaySong, btnBaristaDeleteSong;

        public SongHolder(@NonNull View itemView) {
            super(itemView);
            cardBaristaSongAvatar = itemView.findViewById(R.id.cardBaristaSongAvatar);
            ivBaristaSongCover = itemView.findViewById(R.id.ivBaristaSongCover);
            tvBaristaSongInitial = itemView.findViewById(R.id.tvBaristaSongInitial);
            tvBaristaCatTitle = itemView.findViewById(R.id.tvBaristaCatTitle);
            tvBaristaCatArtist = itemView.findViewById(R.id.tvBaristaCatArtist);
            tvBaristaAudioBadge = itemView.findViewById(R.id.tvBaristaAudioBadge);
            btnBaristaPlaySong = itemView.findViewById(R.id.btnBaristaPlaySong);
            btnBaristaDeleteSong = itemView.findViewById(R.id.btnBaristaDeleteSong);
        }
    }
}
