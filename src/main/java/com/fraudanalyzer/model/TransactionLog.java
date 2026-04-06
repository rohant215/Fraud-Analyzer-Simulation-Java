package com.fraudanalyzer.model;

import java.time.LocalDateTime;

public class TransactionLog {
    private String        logId;
    private String        txnId;
    private String        logMessage;
    private LocalDateTime logTime;

    public TransactionLog() { this.logTime = LocalDateTime.now(); }
    public TransactionLog(String logId, String txnId, String logMessage) {
        this();
        this.logId      = logId;
        this.txnId      = txnId;
        this.logMessage = logMessage;
    }

    public String        getLogId()      { return logId; }
    public String        getTxnId()      { return txnId; }
    public String        getLogMessage() { return logMessage; }
    public LocalDateTime getLogTime()    { return logTime; }

    public void setLogId(String id)           { this.logId      = id; }
    public void setTxnId(String txnId)        { this.txnId      = txnId; }
    public void setLogMessage(String message) { this.logMessage = message; }
    public void setLogTime(LocalDateTime t)   { this.logTime    = t; }
}