package com.fraudanalyzer.detection;

import com.fraudanalyzer.model.Transaction;
import com.fraudanalyzer.model.FraudAlert;
import com.fraudanalyzer.ml.LogisticRegressionModel;
import com.fraudanalyzer.util.IDGenerator;

import java.util.ArrayList;
import java.util.List;

// ══════════════════════════════════════════════════════════════════════
//  Abstract base class  –  JAVA CONCEPT: Abstraction
// ══════════════════════════════════════════════════════════════════════
/**
 * Abstract fraud rule. Every concrete rule must implement evaluate().
 *
 * JAVA CONCEPT: Abstraction
 * ─────────────────────────────────────────────────────────────────────
 * Abstract classes define a template (common fields + abstract method).
 * Subclasses provide specific implementations of the abstract method.
 */
abstract class FraudRule {

    protected String ruleName;
    protected double riskWeight;   // contribution to total risk score

    public FraudRule(String ruleName, double riskWeight) {
        this.ruleName   = ruleName;
        this.riskWeight = riskWeight;
    }

    /**
     * Evaluate whether this rule flags a transaction.
     * @param txn          the transaction being checked
     * @param recentCount  number of recent txns by same user in last 1 hour
     * @param lastLocation previous location for the user
     * @param userAvgAmount average transaction amount for the user
     * @return true if this rule fires (suspicious), false otherwise
     */
    public abstract boolean evaluate(Transaction txn, int recentCount,
                                     String lastLocation, double userAvgAmount);

    public String getRuleName()   { return ruleName; }
    public double getRiskWeight() { return riskWeight; }
}

// ── Concrete Rule 1: High Amount ──────────────────────────────────────
/**
 * JAVA CONCEPT: Inheritance – extends FraudRule
 */
class HighAmountRule extends FraudRule {

    private static final double HIGH_AMOUNT_THRESHOLD = 50_000.0; // ₹50,000

    public HighAmountRule() {
        super("HIGH_AMOUNT", 0.4);
    }

    @Override
    public boolean evaluate(Transaction txn, int recentCount,
                             String lastLocation, double userAvgAmount) {
        return txn.getAmount() > HIGH_AMOUNT_THRESHOLD;
    }
}

// ── Concrete Rule 2: Rapid Transactions ───────────────────────────────
/**
 * JAVA CONCEPT: Polymorphism – same method name, different behaviour
 */
class RapidTransactionRule extends FraudRule {

    private static final int MAX_TXN_PER_HOUR = 5;

    public RapidTransactionRule() {
        super("RAPID_TXN", 0.3);
    }

    @Override
    public boolean evaluate(Transaction txn, int recentCount,
                             String lastLocation, double userAvgAmount) {
        return recentCount > MAX_TXN_PER_HOUR;
    }
}

// ── Concrete Rule 3: Location Change ─────────────────────────────────
class LocationChangeRule extends FraudRule {

    public LocationChangeRule() {
        super("LOCATION_CHANGE", 0.2);
    }

    @Override
    public boolean evaluate(Transaction txn, int recentCount,
                             String lastLocation, double userAvgAmount) {
        if (lastLocation == null || lastLocation.isBlank()) return false;
        return !txn.getLocation().equalsIgnoreCase(lastLocation);
    }
}

// ── Concrete Rule 4: Unusual Amount ──────────────────────────────────
class UnusualAmountRule extends FraudRule {

    public UnusualAmountRule() {
        super("UNUSUAL_AMOUNT", 0.3);
    }

    @Override
    public boolean evaluate(Transaction txn, int recentCount,
                             String lastLocation, double userAvgAmount) {
        if (userAvgAmount <= 0) return false;
        double deviation = txn.getAmount() / userAvgAmount;
        return deviation > 5.0; // amount is 5x the user's typical amount
    }
}

// ══════════════════════════════════════════════════════════════════════
//  FraudDetectionEngine  –  orchestrates rules + ML
// ══════════════════════════════════════════════════════════════════════
/**
 * The main fraud detection engine.
 * Applies all registered rules and the ML model to score a transaction.
 *
 * JAVA CONCEPTS:
 *  - Collections (List of rules)
 *  - Polymorphism (calling evaluate() on different FraudRule subtypes)
 *  - Integration with LogisticRegressionModel
 */
public class FraudDetectionEngine {

    private final List<FraudRule>        rules;
    private final LogisticRegressionModel mlModel;
    private static final double           FRAUD_SCORE_THRESHOLD = 0.5;

    public FraudDetectionEngine() {
        // Register all rules  –  polymorphism at work: all stored as FraudRule
        rules = new ArrayList<>();
        rules.add(new HighAmountRule());
        rules.add(new RapidTransactionRule());
        rules.add(new LocationChangeRule());
        rules.add(new UnusualAmountRule());

        mlModel = LogisticRegressionModel.getInstance();
    }

    /**
     * Analyse a transaction and return a FraudAlert if suspicious.
     *
     * @param txn           the transaction to evaluate
     * @param recentCount   number of transactions this user made in the last hour
     * @param lastLocation  user's previous transaction location
     * @param userAvgAmount user's historical average transaction amount
     * @return a FraudAlert, or null if transaction is clean
     */
    public FraudAlert analyse(Transaction txn, int recentCount,
                               String lastLocation, double userAvgAmount) {

        double ruleScore = 0.0;
        String triggeredRule = null;

        // ── Step 1: Apply each rule (polymorphism) ───────────────────
        for (FraudRule rule : rules) {
            if (rule.evaluate(txn, recentCount, lastLocation, userAvgAmount)) {
                ruleScore    += rule.getRiskWeight();
                triggeredRule = rule.getRuleName();
                System.out.printf("[Engine] Rule TRIGGERED: %s for txn %s%n",
                        rule.getRuleName(), txn.getTxnId());
            }
        }

        // ── Step 2: ML model score ────────────────────────────────────
        double normAmount  = Math.min(txn.getAmount() / 100_000.0, 1.0);
        double deviation   = (userAvgAmount > 0)
                             ? (txn.getAmount() - userAvgAmount) / userAvgAmount
                             : 0;
        int    locFlag     = (lastLocation != null &&
                              !txn.getLocation().equalsIgnoreCase(lastLocation)) ? 1 : 0;

        double[] features  = { normAmount, recentCount, locFlag, deviation };
        double   mlScore   = mlModel.predict(features);

        // ── Step 3: Combined hybrid score ─────────────────────────────
        // Weight: 60% rule-based  +  40% ML
        double combinedScore = (ruleScore * 0.60) + (mlScore * 0.40);
        combinedScore = Math.min(combinedScore, 1.0); // cap at 1.0

        System.out.printf("[Engine] Txn %s → ruleScore=%.2f, mlScore=%.2f, combined=%.2f%n",
                txn.getTxnId(), ruleScore, mlScore, combinedScore);

        // ── Step 4: Generate alert if above threshold ─────────────────
        if (combinedScore >= FRAUD_SCORE_THRESHOLD) {
            txn.setStatus("SUSPICIOUS");
            String alertType = (triggeredRule != null) ? triggeredRule : "ML_FLAG";
            return new FraudAlert(
                IDGenerator.nextAlertId(),
                txn.getTxnId(),
                combinedScore,
                alertType
            );
        }

        txn.setStatus("NORMAL");
        return null;
    }

    public LogisticRegressionModel getMlModel() { return mlModel; }
}
