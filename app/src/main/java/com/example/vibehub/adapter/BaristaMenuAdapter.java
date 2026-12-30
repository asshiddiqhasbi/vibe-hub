package com.example.vibehub.adapter;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.vibehub.R;
import com.example.vibehub.model.MenuItemModel;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.List;
import java.util.Locale;

/**
 * Adapter manajemen daftar Menu Kafe untuk Mode Barista (toggle stok tersedia/habis & hapus).
 */
public class BaristaMenuAdapter extends RecyclerView.Adapter<BaristaMenuAdapter.MenuHolder> {

    public interface OnBaristaMenuActionListener {
        void onToggleAvailable(MenuItemModel item, boolean available);
        void onDeleteMenu(MenuItemModel item);
    }

    private final Context context;
    private final List<MenuItemModel> menuItems;
    private final OnBaristaMenuActionListener listener;

    public BaristaMenuAdapter(Context context, List<MenuItemModel> menuItems, OnBaristaMenuActionListener listener) {
        this.context = context;
        this.menuItems = menuItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MenuHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_barista_menu, parent, false);
        return new MenuHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MenuHolder holder, int position) {
        MenuItemModel item = menuItems.get(position);
        holder.tvBaristaMenuName.setText(item.getName());
        holder.tvBaristaMenuMeta.setText(item.getCategory() + " • " + item.getFormattedPrice());

        boolean avail = item.isAvailable();
        holder.tvBaristaMenuStock.setText(avail ? "Tersedia" : "Stok Habis");
        holder.tvBaristaMenuStock.setTextColor(ContextCompat.getColor(
                context, avail ? R.color.vh_accent_green : R.color.vh_danger));

        if (item.getImageUrl() != null && !item.getImageUrl().trim().isEmpty()) {
            String img = item.getImageUrl().trim();
            holder.ivBaristaMenuThumb.setVisibility(View.VISIBLE);
            holder.tvBaristaMenuInitial.setVisibility(View.GONE);
            if (img.startsWith("data:image")) {
                try {
                    String b64 = img.substring(img.indexOf(",") + 1);
                    byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                    holder.ivBaristaMenuThumb.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
                } catch (Exception e) {
                    holder.ivBaristaMenuThumb.setVisibility(View.GONE);
                    holder.tvBaristaMenuInitial.setVisibility(View.VISIBLE);
                }
            } else {
                Glide.with(context).load(img).centerCrop().into(holder.ivBaristaMenuThumb);
            }
        } else {
            holder.ivBaristaMenuThumb.setVisibility(View.GONE);
            holder.tvBaristaMenuInitial.setVisibility(View.VISIBLE);
            String initial = (item.getName() != null && !item.getName().isEmpty())
                    ? item.getName().substring(0, 1).toUpperCase(Locale.getDefault()) : "M";
            holder.tvBaristaMenuInitial.setText(initial);
            try {
                holder.cardBaristaMenuThumb.setCardBackgroundColor(Color.parseColor(item.getAccentColorHex()));
            } catch (Exception e) {
                holder.cardBaristaMenuThumb.setCardBackgroundColor(Color.parseColor("#D97706"));
            }
        }

        holder.switchMenuAvailable.setOnCheckedChangeListener(null);
        holder.switchMenuAvailable.setChecked(avail);
        holder.switchMenuAvailable.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null) listener.onToggleAvailable(item, isChecked);
        });

        holder.btnBaristaDeleteMenu.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteMenu(item);
        });
    }

    @Override
    public int getItemCount() {
        return menuItems.size();
    }

    static class MenuHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardBaristaMenuThumb;
        ImageView ivBaristaMenuThumb;
        TextView tvBaristaMenuInitial, tvBaristaMenuName, tvBaristaMenuMeta, tvBaristaMenuStock;
        MaterialSwitch switchMenuAvailable;
        ImageButton btnBaristaDeleteMenu;

        public MenuHolder(@NonNull View itemView) {
            super(itemView);
            cardBaristaMenuThumb = itemView.findViewById(R.id.cardBaristaMenuThumb);
            ivBaristaMenuThumb = itemView.findViewById(R.id.ivBaristaMenuThumb);
            tvBaristaMenuInitial = itemView.findViewById(R.id.tvBaristaMenuInitial);
            tvBaristaMenuName = itemView.findViewById(R.id.tvBaristaMenuName);
            tvBaristaMenuMeta = itemView.findViewById(R.id.tvBaristaMenuMeta);
            tvBaristaMenuStock = itemView.findViewById(R.id.tvBaristaMenuStock);
            switchMenuAvailable = itemView.findViewById(R.id.switchMenuAvailable);
            btnBaristaDeleteMenu = itemView.findViewById(R.id.btnBaristaDeleteMenu);
        }
    }
}
