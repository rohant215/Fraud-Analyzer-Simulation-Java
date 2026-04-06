package com.fraudanalyzer.model;

import java.time.LocalDateTime;

public class FraudAlert {
    private String        alertId;
    private String        txnId;
    private double        riskScore;
    private String        alertType;
    private String        status;
    private LocalDateTime generatedTime;

    public FraudAlert() {
        this.status        = "OPEN";
        this.generatedTime = LocalDateTime.now();
    }

    public FraudAlert(String alertId, String txnId, double riskScore, String alertType) {
        this();
        this.alertId   = alertId;
        this.txnId     = txnId;
        this.riskScore = riskScore;
        this.alertType = alertType;
    }

    public String        getAlertId()       { return alertId; }
    public String        getTxnId()         { return txnId; }
    public double        getRiskScore()     { return riskScore; }
    public String        getAlertType()     { return alertType; }
    public String        getStatus()        { return status; }
    public LocalDateTime getGeneratedTime() { return generatedTime; }

    public void setAlertId(String id)             { this.alertId       = id; }
    public void setTxnId(String txnId)            { this.txnId         = txnId; }
    public void setRiskScore(double score)        { this.riskScore     = score; }
    public void setAlertType(String type)         { this.alertType     = type; }
    public void setStatus(String status)          { this.status        = status; }
    public void setGeneratedTime(LocalDateTime t) { this.generatedTime = t; }

    @Override public String toString() {
        return String.format("Alert{id='%s', txn='%s', score=%.2f, type='%s', status='%s'}",
                alertId, txnId, riskScore, alertType, status);
    }
}