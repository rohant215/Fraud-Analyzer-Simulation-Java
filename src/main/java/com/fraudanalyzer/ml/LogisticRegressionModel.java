package com.fraudanalyzer.ml;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Logistic Regression model implemented entirely in Java (no external ML libraries).
 *
 * JAVA CONCEPTS DEMONSTRATED:
 *  - java.lang.Math  (sigmoid function, exponentiation)
 *  - File I/O  (saving and loading model weights)
 *  - Arrays and loops for matrix-style operations
 *
 * MATH OVERVIEW:
 *  - Sigmoid:  σ(z) = 1 / (1 + e^(-z))
 *  - Prediction: P(fraud) = σ(w1*x1 + w2*x2 + w3*x3 + w4*x4 + bias)
 *  - Update rule (gradient descent):
 *        error  = prediction - label
 *        w_i   -= learningRate * error * x_i
 *        bias  -= learningRate * error
 *
 * Features (4 inputs):
 *   x1 = amount (normalised)
 *   x2 = txnCountLastHour (number of transactions in last 1 hour)
 *   x3 = locationChangeFlag (0 or 1)
 *   x4 = avgAmountDeviation (z-score vs user's average)
 */
public class LogisticRegressionModel {

    // ── Hyperparameters ────────────────────────────────────────────────
    private static final double LEARNING_RATE = 0.01;
    private static final int    EPOCHS        = 1000;
    private static final String WEIGHTS_FILE  = "data/model_weights.txt";
    private static final double FRAUD_THRESHOLD = 0.5; // score >= 0.5 → fraud

    // ── Model parameters ──────────────────────────────────────────────
    private double[] weights = { 0.1, 0.2, 0.3, 0.2 }; // w1..w4
    private double   bias    = 0.0;
    private double   accuracy = 0.0;
    private String   lastTrained = "Never";

    // ── Singleton ────────────────────────────────────────────────────
    private static LogisticRegressionModel instance;

    private LogisticRegressionModel() {
        loadWeights(); // try to load previously saved weights
    }

    public static synchronized LogisticRegressionModel getInstance() {
        if (instance == null) instance = new LogisticRegressionModel();
        return instance;
    }

    // ── Sigmoid activation ────────────────────────────────────────────
    private double sigmoid(double z) {
        return 1.0 / (1.0 + Math.exp(-z));
    }

    // ── Forward pass ──────────────────────────────────────────────────
    /**
     * Predict fraud probability for a feature vector [amount, txnCount, locFlag, deviation].
     * Returns a value in [0, 1].  Values >= FRAUD_THRESHOLD indicate fraud.
     */
    public double predict(double[] features) {
        double z = bias;
        for (int i = 0; i < weights.length; i++) {
            z += weights[i] * features[i];
        }
        return sigmoid(z);
    }

    public boolean isFraud(double[] features) {
        return predict(features) >= FRAUD_THRESHOLD;
    }

    // ── Training (Gradient Descent) ───────────────────────────────────
    /**
     * Train the model on a list of (features, label) pairs.
     * label = 1.0 → fraud,  0.0 → normal
     */
    public void train(List<double[]> featuresList, List<Double> labels) {
        if (featuresList.isEmpty()) return;

        for (int epoch = 0; epoch < EPOCHS; epoch++) {
            double totalLoss = 0;
            for (int i = 0; i < featuresList.size(); i++) {
                double[] x    = featuresList.get(i);
                double   y    = labels.get(i);
                double   yHat = predict(x);
                double   error = yHat - y;
                totalLoss += (-y * Math.log(yHat + 1e-9) - (1 - y) * Math.log(1 - yHat + 1e-9));

                // Update weights
                for (int j = 0; j < weights.length; j++) {
                    weights[j] -= LEARNING_RATE * error * x[j];
                }
                bias -= LEARNING_RATE * error;
            }
            // Optional: print loss every 100 epochs
            if (epoch % 100 == 0) {
                System.out.printf("[ML] Epoch %4d | Loss: %.4f%n", epoch, totalLoss / featuresList.size());
            }
        }

        // Calculate accuracy on training set
        int correct = 0;
        for (int i = 0; i < featuresList.size(); i++) {
            boolean predictedFraud = isFraud(featuresList.get(i));
            boolean actualFraud    = labels.get(i) == 1.0;
            if (predictedFraud == actualFraud) correct++;
        }
        accuracy    = (double) correct / featuresList.size() * 100;
        lastTrained = java.time.LocalDateTime.now().toString().substring(0, 16);

        saveWeights();
        System.out.printf("[ML] Training complete. Accuracy: %.1f%%%n", accuracy);
    }

    /**
     * Load built-in training samples (simulated fraud patterns).
     * In a real project, these would come from the CSV dataset.
     */
    public void trainOnSampleData() {
        List<double[]> features = new ArrayList<>();
        List<Double>   labels   = new ArrayList<>();

        // Format: [normalised_amount, txnCountLastHour, locChangeFlag, amountDeviation]
        // Normal transactions
        features.add(new double[]{0.05,  1, 0, 0.2});  labels.add(0.0);
        features.add(new double[]{0.10,  1, 0, 0.5});  labels.add(0.0);
        features.add(new double[]{0.08,  2, 0, 0.3});  labels.add(0.0);
        features.add(new double[]{0.15,  1, 0, 0.8});  labels.add(0.0);
        features.add(new double[]{0.12,  2, 0, 0.4});  labels.add(0.0);
        features.add(new double[]{0.07,  1, 0, 0.1});  labels.add(0.0);
        features.add(new double[]{0.20,  1, 0, 1.0});  labels.add(0.0);
        features.add(new double[]{0.03,  1, 0, 0.2});  labels.add(0.0);

        // Fraud transactions
        features.add(new double[]{0.90, 8, 1, 5.0});   labels.add(1.0);
        features.add(new double[]{0.85, 6, 1, 4.5});   labels.add(1.0);
        features.add(new double[]{0.95, 10, 1, 6.0});  labels.add(1.0);
        features.add(new double[]{0.75, 5, 1, 3.5});   labels.add(1.0);
        features.add(new double[]{0.80, 7, 0, 4.0});   labels.add(1.0);
        features.add(new double[]{1.00, 12, 1, 7.0});  labels.add(1.0);
        features.add(new double[]{0.70, 4, 1, 3.0});   labels.add(1.0);
        features.add(new double[]{0.60, 3, 1, 2.5});   labels.add(1.0);

        train(features, labels);
    }

    // ── Persistence ───────────────────────────────────────────────────
    public void saveWeights() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(WEIGHTS_FILE))) {
            for (double w : weights) bw.write(w + "\n");
            bw.write(bias + "\n");
            bw.write(accuracy + "\n");
            bw.write(lastTrained + "\n");
        } catch (IOException e) {
            System.err.println("[ML] Could not save weights: " + e.getMessage());
        }
    }

    public void loadWeights() {
        File f = new File(WEIGHTS_FILE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            for (int i = 0; i < weights.length; i++) weights[i] = Double.parseDouble(br.readLine());
            bias        = Double.parseDouble(br.readLine());
            accuracy    = Double.parseDouble(br.readLine());
            lastTrained = br.readLine();
            System.out.println("[ML] Weights loaded. Accuracy: " + accuracy + "%, trained: " + lastTrained);
        } catch (IOException | NumberFormatException e) {
            System.err.println("[ML] Could not load weights: " + e.getMessage());
        }
    }

    // ── Getters ───────────────────────────────────────────────────────
    public double   getAccuracy()    { return accuracy; }
    public String   getLastTrained() { return lastTrained; }
    public double[] getWeights()     { return weights.clone(); }
    public double   getBias()        { return bias; }
}
