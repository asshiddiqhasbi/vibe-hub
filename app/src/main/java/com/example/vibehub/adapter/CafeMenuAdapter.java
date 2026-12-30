package com.example.vibehub.adapter;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.vibehub.R;
import com.example.vibehub.model.MenuItemModel;
import com.google.android.material.card.MaterialCardView;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adapter daftar Menu Kafe pada Mode Pengunjung dengan kontrol keranjang (+ / -).
 */
public class CafeMenuAdapter extends RecyclerView.Adapter<CafeMenuAdapter.MenuViewHolder> {

    public interface OnMenuQuantityChangedListener {
        void onQuantityChanged(MenuItemModel item, int newQty);
    }

    private final Context context;
    private final List<MenuItemModel> menuList;
    private final Map<String, Integer> cartMap;
    private final OnMenuQuantityChangedListener listener;

    public CafeMenuAdapter(Context context,
                           List<MenuItemModel> menuList,
                           Map<String, Integer> cartMap,
                           OnMenuQuantityChangedListener listener) {
        this.context = context;
        this.menuList = menuList;
        this.cartMap = cartMap;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MenuViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_cafe_menu, parent, false);
        return new MenuViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MenuViewHolder holder, int position) {
        MenuItemModel item = menuList.get(position);
        String key = item.getFirebaseKey() != null ? item.getFirebaseKey() : String.valueOf(item.getId());
        int qty = cartMap.containsKey(key) && cartMap.get(key) != null ? cartMap.get(key) : 0;

        holder.tvMenuCategory.setText(item.getCategory() != null ? item.getCategory().toUpperCase(Locale.getDefault()) : "MENU");
        holder.tvMenuName.setText(item.getName());
        holder.tvMenuDesc.setText(item.getDescription() != null ? item.getDescription() : "");
        holder.tvMenuPrice.setText(item.getFormattedPrice());

        if (item.getImageUrl() != null && !item.getImageUrl().trim().isEmpty()) {
            String img = item.getImageUrl().trim();
            holder.ivMenuThumb.setVisibility(View.VISIBLE);
            holder.tvMenuInitial.setVisibility(View.GONE);
            if (img.startsWith("data:image")) {
                try {
                    String b64 = img.substring(img.indexOf(",") + 1);
                    byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                    holder.ivMenuThumb.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
                } catch (Exception e) {
                    holder.ivMenuThumb.setVisibility(View.GONE);
                    holder.tvMenuInitial.setVisibility(View.VISIBLE);
                }
            } else {
                Glide.with(context).load(img).centerCrop().into(holder.ivMenuThumb);
            }
        } else {
            holder.ivMenuThumb.setVisibility(View.GONE);
            holder.tvMenuInitial.setVisibility(View.VISIBLE);
            String initial = (item.getName() != null && !item.getName().isEmpty())
                    ? item.getName().substring(0, 1).toUpperCase(Locale.getDefault()) : "M";
            holder.tvMenuInitial.setText(initial);
            try {
                holder.cardMenuThumb.setCardBackgroundColor(Color.parseColor(item.getAccentColorHex()));
            } catch (Exception e) {
                holder.cardMenuThumb.setCardBackgroundColor(Color.parseColor("#D97706"));
            }
        }

        if (qty > 0) {
            holder.btnMenuMinus.setVisibility(View.VISIBLE);
            holder.tvMenuQty.setVisibility(View.VISIBLE);
            holder.tvMenuQty.setText(String.valueOf(qty));
        } else {
            holder.btnMenuMinus.setVisibility(View.GONE);
            holder.tvMenuQty.setVisibility(View.GONE);
        }

        holder.btnMenuPlus.setOnClickListener(v -> {
            int nextQty = qty + 1;
            if (listener != null) listener.onQuantityChanged(item, nextQty);
        });

        holder.btnMenuMinus.setOnClickListener(v -> {
            int nextQty = Math.max(0, qty - 1);
            if (listener != null) listener.onQuantityChanged(item, nextQty);
        });
    }

    @Override
    public int getItemCount() {
        return menuList.size();
    }

    static class MenuViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardMenuThumb;
        ImageView ivMenuThumb;
        TextView tvMenuInitial, tvMenuCategory, tvMenuName, tvMenuDesc, tvMenuPrice;
        TextView btnMenuMinus, tvMenuQty, btnMenuPlus;

        public MenuViewHolder(@NonNull View itemView) {
            super(itemView);
            cardMenuThumb = itemView.findViewById(R.id.cardMenuThumb);
            ivMenuThumb = itemView.findViewById(R.id.ivMenuThumb);
            tvMenuInitial = itemView.findViewById(R.id.tvMenuInitial);
            tvMenuCategory = itemView.findViewById(R.id.tvMenuCategory);
            tvMenuName = itemView.findViewById(R.id.tvMenuName);
            tvMenuDesc = itemView.findViewById(R.id.tvMenuDesc);
            tvMenuPrice = itemView.findViewById(R.id.tvMenuPrice);
            btnMenuMinus = itemView.findViewById(R.id.btnMenuMinus);
            tvMenuQty = itemView.findViewById(R.id.tvMenuQty);
            btnMenuPlus = itemView.findViewById(R.id.btnMenuPlus);
        }
    }
}
