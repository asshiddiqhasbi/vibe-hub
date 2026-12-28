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
import com.example.vibehub.model.CafeOrderModel;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Adapter daftar pesanan kafe untuk Mode Barista (dengan tombol aksi status)
 * dan Mode Pengunjung (read-only tracker di tab Meja Saya).
 */
public class BaristaOrderAdapter extends RecyclerView.Adapter<BaristaOrderAdapter.OrderViewHolder> {

    public interface OnOrderStatusActionListener {
        void onAdvanceStatus(CafeOrderModel order, String nextStatus);
    }

    private final Context context;
    private final List<CafeOrderModel> orders;
    private final boolean isBaristaMode;
    private final OnOrderStatusActionListener listener;

    public BaristaOrderAdapter(Context context,
                               List<CafeOrderModel> orders,
                               boolean isBaristaMode,
                               OnOrderStatusActionListener listener) {
        this.context = context;
        this.orders = orders;
        this.isBaristaMode = isBaristaMode;
        this.listener = listener;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_cafe_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        CafeOrderModel order = orders.get(position);
        String header = order.getTableNumber() + " • " + order.getCustomerName();
        holder.tvOrderTable.setText(header);
        holder.tvOrderItems.setText(order.getItemsSummary());
        holder.tvOrderTotal.setText(order.getFormattedTotal());
        holder.tvOrderTime.setText(order.getCreatedAt() != null ? order.getCreatedAt() : "");

        if (order.getNotes() != null && !order.getNotes().trim().isEmpty()) {
            holder.tvOrderNotes.setVisibility(View.VISIBLE);
            holder.tvOrderNotes.setText("Catatan: “" + order.getNotes().trim() + "”");
        } else {
            holder.tvOrderNotes.setVisibility(View.GONE);
        }

        String status = order.getStatus() != null ? order.getStatus() : CafeOrderModel.STATUS_WAITING;
        holder.tvOrderStatus.setText(order.getStatusLabel());

        if (CafeOrderModel.STATUS_PREPARING.equals(status)) {
            holder.tvOrderStatus.setBackgroundResource(R.drawable.bg_pill_cyan);
            holder.tvOrderStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_cyan));
        } else if (CafeOrderModel.STATUS_READY.equals(status)) {
            holder.tvOrderStatus.setBackgroundResource(R.drawable.bg_pill_green);
            holder.tvOrderStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_green));
        } else if (CafeOrderModel.STATUS_DONE.equals(status)) {
            holder.tvOrderStatus.setBackgroundResource(R.drawable.bg_pill_dark);
            holder.tvOrderStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_text_muted));
        } else {
            holder.tvOrderStatus.setBackgroundResource(R.drawable.bg_pill_amber);
            holder.tvOrderStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_amber));
        }

        if (!isBaristaMode || CafeOrderModel.STATUS_DONE.equals(status)) {
            holder.btnOrderNextStatus.setVisibility(View.GONE);
        } else {
            holder.btnOrderNextStatus.setVisibility(View.VISIBLE);
            final String nextStatus;
            if (CafeOrderModel.STATUS_WAITING.equals(status)) {
                holder.btnOrderNextStatus.setText("Proses Pesanan");
                holder.btnOrderNextStatus.setBackgroundTintList(
                        ContextCompat.getColorStateList(context, R.color.vh_accent_purple));
                nextStatus = CafeOrderModel.STATUS_PREPARING;
            } else if (CafeOrderModel.STATUS_PREPARING.equals(status)) {
                holder.btnOrderNextStatus.setText("Siap Diantar");
                holder.btnOrderNextStatus.setBackgroundTintList(
                        ContextCompat.getColorStateList(context, R.color.vh_accent_green));
                nextStatus = CafeOrderModel.STATUS_READY;
            } else {
                holder.btnOrderNextStatus.setText("Tandai Selesai");
                holder.btnOrderNextStatus.setBackgroundTintList(
                        ContextCompat.getColorStateList(context, R.color.vh_surface_alt));
                nextStatus = CafeOrderModel.STATUS_DONE;
            }
            holder.btnOrderNextStatus.setOnClickListener(v -> {
                if (listener != null) listener.onAdvanceStatus(order, nextStatus);
            });
        }
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderTable, tvOrderStatus, tvOrderItems, tvOrderNotes, tvOrderTotal, tvOrderTime;
        MaterialButton btnOrderNextStatus;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderTable = itemView.findViewById(R.id.tvOrderTable);
            tvOrderStatus = itemView.findViewById(R.id.tvOrderStatus);
            tvOrderItems = itemView.findViewById(R.id.tvOrderItems);
            tvOrderNotes = itemView.findViewById(R.id.tvOrderNotes);
            tvOrderTotal = itemView.findViewById(R.id.tvOrderTotal);
            tvOrderTime = itemView.findViewById(R.id.tvOrderTime);
            btnOrderNextStatus = itemView.findViewById(R.id.btnOrderNextStatus);
        }
    }
}
