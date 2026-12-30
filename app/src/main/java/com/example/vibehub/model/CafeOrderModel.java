package com.example.vibehub.model;

import java.io.Serializable;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Model pesanan makanan & minuman kafe dari meja pengunjung ke Barista,
 * lengkap dengan metode pembayaran (QRIS / Kasir) dan kode struk digital.
 */
public class CafeOrderModel implements Serializable {

    public static final String STATUS_WAITING = "WAITING";
    public static final String STATUS_PREPARING = "PREPARING";
    public static final String STATUS_READY = "READY";
    public static final String STATUS_DONE = "DONE";

    public static final String PAY_METHOD_QRIS = "QRIS";
    public static final String PAY_METHOD_CASHIER = "CASHIER";

    public static final String PAY_STATUS_PAID = "PAID";
    public static final String PAY_STATUS_UNPAID = "UNPAID";

    private String firebaseKey;
    private String orderCode;
    private String tableNumber;
    private String sessionId;
    private String customerName;
    private String itemsSummary;
    private int itemCount;
    private int totalPrice;
    private String notes;
    private String status;
    private String paymentMethod;
    private String paymentStatus;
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
        this.orderCode = generateOrderCode(timestamp);
        this.paymentMethod = PAY_METHOD_CASHIER;
        this.paymentStatus = PAY_STATUS_UNPAID;
    }

    public static String generateOrderCode(long seedTime) {
        int num = (int) (Math.abs(seedTime % 9000) + 1000);
        return "VH-" + num;
    }

    public String getFirebaseKey() {
        return firebaseKey;
    }

    public void setFirebaseKey(String firebaseKey) {
        this.firebaseKey = firebaseKey;
    }

    public String getOrderCode() {
        if (orderCode == null || orderCode.trim().isEmpty()) {
            return generateOrderCode(timestamp > 0 ? timestamp : 1234L);
        }
        return orderCode;
    }

    public void setOrderCode(String orderCode) {
        this.orderCode = orderCode;
    }

    public String getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(String tableNumber) {
        this.tableNumber = tableNumber;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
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

    public String getPaymentMethod() {
        return paymentMethod != null ? paymentMethod : PAY_METHOD_CASHIER;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus != null ? paymentStatus : PAY_STATUS_UNPAID;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public boolean isPaid() {
        return PAY_STATUS_PAID.equalsIgnoreCase(paymentStatus) || STATUS_DONE.equalsIgnoreCase(status);
    }

    public String getPaymentBadgeLabel() {
        if (PAY_METHOD_QRIS.equalsIgnoreCase(paymentMethod)) {
            return "LUNAS • QRIS";
        }
        return isPaid() ? "LUNAS • KASIR" : "BAYAR DI KASIR";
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
