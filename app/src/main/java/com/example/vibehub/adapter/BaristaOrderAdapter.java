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
import com.example.vibehub.database.QrisPaymentHelper;
import com.example.vibehub.model.CafeOrderModel;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Adapter daftar pesanan kafe untuk Mode Barista (dengan tombol aksi status)
 * dan Mode Pengunjung (tracker + buka struk digital di tab Meja Saya).
 */
public class BaristaOrderAdapter extends RecyclerView.Adapter<BaristaOrderAdapter.OrderViewHolder> {

    public interface OnOrderStatusActionListener {
        void onConfirmCashierPayment(CafeOrderModel order);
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
        String header = order.getTableNumber() + " • " + order.getOrderCode();
        holder.tvOrderTable.setText(header);
        holder.tvOrderItems.setText(order.getItemsSummary());
        holder.tvOrderTotal.setText(order.getFormattedTotal());

        String timeText = order.getCreatedAt() != null ? order.getCreatedAt() : "";
        holder.tvOrderTime.setText(timeText.isEmpty() ? "Ketuk untuk struk" : timeText + " • Struk Digital");

        if (order.getNotes() != null && !order.getNotes().trim().isEmpty()) {
            holder.tvOrderNotes.setVisibility(View.VISIBLE);
            holder.tvOrderNotes.setText("Catatan: “" + order.getNotes().trim() + "”");
        } else {
            holder.tvOrderNotes.setVisibility(View.GONE);
        }

        // Payment Badge
        holder.tvOrderPaymentBadge.setText(order.getPaymentBadgeLabel());
        if (order.isPaid()) {
            holder.tvOrderPaymentBadge.setBackgroundResource(R.drawable.bg_pill_green);
            holder.tvOrderPaymentBadge.setTextColor(ContextCompat.getColor(context, R.color.vh_accent_green));
        } else {
            holder.tvOrderPaymentBadge.setBackgroundResource(R.drawable.bg_pill_dark);
            holder.tvOrderPaymentBadge.setTextColor(ContextCompat.getColor(context, R.color.vh_text_secondary));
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

        holder.itemView.setOnClickListener(v ->
                QrisPaymentHelper.showOrderReceiptDialog(context, order));

        if (!isBaristaMode || CafeOrderModel.STATUS_DONE.equals(status)) {
            holder.btnOrderNextStatus.setVisibility(View.GONE);
        } else if (!order.isPaid() && CafeOrderModel.STATUS_WAITING.equals(status)) {
            // SOP Kasir: konfirmasi pembayaran lunas dulu sebelum pesanan bisa diproses
            holder.btnOrderNextStatus.setVisibility(View.VISIBLE);
            holder.btnOrderNextStatus.setText("Konfirmasi Bayar");
            holder.btnOrderNextStatus.setBackgroundTintList(
                    ContextCompat.getColorStateList(context, R.color.vh_accent_amber));
            holder.btnOrderNextStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_on_accent));
            holder.btnOrderNextStatus.setOnClickListener(v -> {
                if (listener != null) listener.onConfirmCashierPayment(order);
            });
        } else {
            holder.btnOrderNextStatus.setVisibility(View.VISIBLE);
            final String nextStatus;
            if (CafeOrderModel.STATUS_WAITING.equals(status)) {
                holder.btnOrderNextStatus.setText("Proses");
                holder.btnOrderNextStatus.setBackgroundTintList(
                        ContextCompat.getColorStateList(context, R.color.vh_accent_purple));
                holder.btnOrderNextStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_on_accent));
                nextStatus = CafeOrderModel.STATUS_PREPARING;
            } else if (CafeOrderModel.STATUS_PREPARING.equals(status)) {
                holder.btnOrderNextStatus.setText("Siap Antar");
                holder.btnOrderNextStatus.setBackgroundTintList(
                        ContextCompat.getColorStateList(context, R.color.vh_accent_green));
                holder.btnOrderNextStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_on_accent));
                nextStatus = CafeOrderModel.STATUS_READY;
            } else {
                holder.btnOrderNextStatus.setText("Selesai");
                holder.btnOrderNextStatus.setBackgroundTintList(
                        ContextCompat.getColorStateList(context, R.color.vh_accent_amber));
                holder.btnOrderNextStatus.setTextColor(ContextCompat.getColor(context, R.color.vh_on_accent));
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
        TextView tvOrderTable, tvOrderPaymentBadge, tvOrderStatus, tvOrderItems, tvOrderNotes, tvOrderTotal, tvOrderTime;
        MaterialButton btnOrderNextStatus;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderTable = itemView.findViewById(R.id.tvOrderTable);
            tvOrderPaymentBadge = itemView.findViewById(R.id.tvOrderPaymentBadge);
            tvOrderStatus = itemView.findViewById(R.id.tvOrderStatus);
            tvOrderItems = itemView.findViewById(R.id.tvOrderItems);
            tvOrderNotes = itemView.findViewById(R.id.tvOrderNotes);
            tvOrderTotal = itemView.findViewById(R.id.tvOrderTotal);
            tvOrderTime = itemView.findViewById(R.id.tvOrderTime);
            btnOrderNextStatus = itemView.findViewById(R.id.btnOrderNextStatus);
        }
    }
}
