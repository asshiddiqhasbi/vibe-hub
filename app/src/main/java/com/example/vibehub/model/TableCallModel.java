package com.example.vibehub.model;

import java.io.Serializable;

/**
 * Model panggilan layanan meja cepat dari Pengunjung ke Barista (Minta Bill, Alat Makan/Tisu, Panggil Staf).
 */
public class TableCallModel implements Serializable {

    private String firebaseKey;
    private String tableNumber;
    private String customerName;
    private String callType;
    private String createdAt;
    private long timestamp;
    private boolean resolved;

    public TableCallModel() {
    }

    public TableCallModel(String tableNumber, String customerName, String callType, String createdAt, long timestamp) {
        this.tableNumber = tableNumber;
        this.customerName = customerName;
        this.callType = callType;
        this.createdAt = createdAt;
        this.timestamp = timestamp;
        this.resolved = false;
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

    public String getCallType() {
        return callType;
    }

    public void setCallType(String callType) {
        this.callType = callType;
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

    public boolean isResolved() {
        return resolved;
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }
}
