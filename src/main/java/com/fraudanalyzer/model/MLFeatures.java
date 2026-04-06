package com.fraudanalyzer.model;

public class MLFeatures {
    private String featureId;
    private String txnId;
    private double amount;
    private int    txnCountLastHour;
    private int    locationChangeFlag;
    private double avgAmountDeviation;

    public MLFeatures() {}
    public MLFeatures(String featureId, String txnId, double amount,
                      int txnCount, int locFlag, double deviation) {
        this.featureId          = featureId;
        this.txnId              = txnId;
        this.amount             = amount;
        this.txnCountLastHour   = txnCount;
        this.locationChangeFlag = locFlag;
        this.avgAmountDeviation = deviation;
    }

    public String getFeatureId()          { return featureId; }
    public String getTxnId()              { return txnId; }
    public double getAmount()             { return amount; }
    public int    getTxnCountLastHour()   { return txnCountLastHour; }
    public int    getLocationChangeFlag() { return locationChangeFlag; }
    public double getAvgAmountDeviation() { return avgAmountDeviation; }

    public double[] toFeatureArray() {
        return new double[]{ amount, txnCountLastHour, locationChangeFlag, avgAmountDeviation };
    }
}