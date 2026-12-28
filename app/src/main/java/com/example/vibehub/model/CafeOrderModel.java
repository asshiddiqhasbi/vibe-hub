package com.example.vibehub.model;

import java.io.Serializable;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Model pesanan makanan & minuman kafe dari meja pengunjung ke Barista.
 */
public class CafeOrderModel implements Serializable {

    public static final String STATUS_WAITING = "WAITING";
    public static final String STATUS_PREPARING = "PREPARING";
    public static final String STATUS_READY = "READY";
    public static final String STATUS_DONE = "DONE";

    private String firebaseKey;
    private String tableNumber;
    private String customerName;
    private String itemsSummary;
    private int itemCount;
    private int totalPrice;
    private String notes;
    private String status;
    private String createdAt;
    private long timestamp;

    public CafeOrderModel() {
    }

    public CafeOrderModel(String tableNumber, String customerName, String itemsSummary,
                          int itemCount, int totalPrice, String notes,
                          String status, String createdAt, long timestamp) {
        this.tableNumber = tableNumber;
        this.customerName = customerName;
        this.itemsSummary = itemsSummary;
        this.itemCount = itemCount;
        this.totalPrice = totalPrice;
        this.notes = notes;
        this.status = status;
        this.createdAt = createdAt;
        this.timestamp = timestamp;
    }

    public String getFirebaseKey() {
        return firebaseKey;
    }

    public void setFirebaseKey(String firebaseKey) {
        this.firebaseKey = firebaseKey;
    }

    public String getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(String tableNumber) {
        this.tableNumber = tableNumber;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getItemsSummary() {
        return itemsSummary;
    }

    public void setItemsSummary(String itemsSummary) {
        this.itemsSummary = itemsSummary;
    }

    public int getItemCount() {
        return itemCount;
    }

    public void setItemCount(int itemCount) {
        this.itemCount = itemCount;
    }

    public int getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(int totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isActive() {
        return !STATUS_DONE.equals(status);
    }

    public String getFormattedTotal() {
        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
        return "Rp " + nf.format(totalPrice);
    }

    public String getStatusLabel() {
        if (STATUS_PREPARING.equals(status)) return "DIPROSES";
        if (STATUS_READY.equals(status)) return "SIAP DIANTAR";
        if (STATUS_DONE.equals(status)) return "SELESAI";
        return "MENUNGGU";
    }
}
