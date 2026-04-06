package com.fraudanalyzer.model;

import java.time.LocalDateTime;

/**
 * Model class representing a financial transaction.
 * Demonstrates Encapsulation with private fields and public getters/setters.
 */
public class Transaction {

    private String txnId;
    private String userId;
    private double amount;
    private LocalDateTime txnTime;
    private String location;
    private String deviceId;
    private String status; // NORMAL, SUSPICIOUS, FRAUDULENT

    public Transaction() {
        this.txnTime = LocalDateTime.now();
        this.status  = "PENDING";
    }

    public Transaction(String txnId, String userId, double amount,
                       String location, String deviceId) {
        this();
        this.txnId    = txnId;
        this.userId   = userId;
        this.amount   = amount;
        this.location = location;
        this.deviceId = deviceId;
    }

    // ── Getters ──────────────────────────────────────────────────────────
    public String        getTxnId()    { return txnId; }
    public String        getUserId()   { return userId; }
    public double        getAmount()   { return amount; }
    public LocalDateTime getTxnTime()  { return txnTime; }
    public String        getLocation() { return location; }
    public String        getDeviceId() { return deviceId; }
    public String        getStatus()   { return status; }

    // ── Setters ──────────────────────────────────────────────────────────
    public void setTxnId(String txnId)       { this.txnId    = txnId; }
    public void setUserId(String userId)     { this.userId   = userId; }
    public void setAmount(double amount)     { this.amount   = amount; }
    public void setTxnTime(LocalDateTime t)  { this.txnTime  = t; }
    public void setLocation(String location) { this.location = location; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public void setStatus(String status)     { this.status   = status; }

    @Override
    public String toString() {
        return String.format("Transaction{id='%s', user='%s', amount=%.2f, loc='%s', status='%s'}",
                txnId, userId, amount, location, status);
    }
}
