package com.fraudanalyzer.simulation;

import com.fraudanalyzer.dao.AlertDAO;
import com.fraudanalyzer.dao.TransactionDAO;
import com.fraudanalyzer.detection.FraudDetectionEngine;
import com.fraudanalyzer.ml.LogisticRegressionModel;
import com.fraudanalyzer.model.FraudAlert;
import com.fraudanalyzer.model.Transaction;
import com.fraudanalyzer.util.DBConnection;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Simulation Runner – loads simulation_dataset.csv and processes each
 * transaction through the fraud detection engine with a live console display.
 *
 * Run with:
 *   java -cp "out:lib/*" com.fraudanalyzer.simulation.SimulationRunner
 */
public class SimulationRunner {

    // ANSI colour codes for terminal output
    private static final String RESET  = "\u001B[0m";
    private static final String RED    = "\u001B[31m";
    private static final String GREEN  = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN   = "\u001B[36m";
    private static final String BOLD   = "\u001B[1m";

    private static final String CSV_FILE = "data/simulation_dataset.csv";
    private static final int    DELAY_MS = 600; // delay between transactions (ms)

    private final FraudDetectionEngine engine;
    private final TransactionDAO        txnDAO;
    private final AlertDAO              alertDAO;

    // Per-user running stats (same as TransactionProcessor)
    private final Map<String, Integer> recentCountMap   = new HashMap<>();
    private final Map<String, String>  lastLocationMap  = new HashMap<>();
    private final Map<String, Double>  avgAmountMap     = new HashMap<>();

    // Summary counters
    private int totalProcessed = 0;
    private int totalFraud     = 0;
    private int totalNormal    = 0;
    private final List<String> fraudSummary = new ArrayList<>();

    public SimulationRunner() {
        engine   = new FraudDetectionEngine();
        txnDAO   = new TransactionDAO();
        alertDAO = new AlertDAO();
    }

    public void run() throws Exception {
        printBanner();

        // Train ML model first
        System.out.println(CYAN + "⚙  Training ML model on sample data..." + RESET);
        LogisticRegressionModel.getInstance().trainOnSampleData();
        System.out.printf(GREEN + "✓  Model trained. Accuracy: %.1f%%\n" + RESET,
                LogisticRegressionModel.getInstance().getAccuracy());
        System.out.println();

        // Load CSV
        List<String[]> rows = loadCSV();
        System.out.printf(BOLD + "📂 Loaded %d transactions from dataset.\n" + RESET, rows.size());
        System.out.println(BOLD + "─".repeat(90) + RESET);
        printTableHeader();

        // Process each transaction with a delay
        ExecutorService pool = Executors.newFixedThreadPool(3);
        List<Future<?>> futures = new ArrayList<>();

        for (String[] row : rows) {
            futures.add(pool.submit(() -> processRow(row)));
            Thread.sleep(DELAY_MS);
        }

        // Wait for all tasks
        for (Future<?> f : futures) f.get();
        pool.shutdown();

        // Print summary
        printSummary();
    }

    private void processRow(String[] row) {
        try {
            // Parse CSV columns: txn_id,user_id,amount,location,device_id,is_fraud,notes
            String txnId    = row[0].trim();
            String userId   = row[1].trim();
            double amount   = Double.parseDouble(row[2].trim());
            String location = row[3].trim();
            String deviceId = row[4].trim();
            int    isFraud  = Integer.parseInt(row[5].trim());
            String notes    = row[6].trim();

            // Build transaction object
            Transaction txn = new Transaction(txnId, userId, amount, location, deviceId);

            // Get user stats
            int    recentCount  = recentCountMap.getOrDefault(userId, 0);
            String lastLocation = lastLocationMap.get(userId);
            double avgAmount    = avgAmountMap.getOrDefault(userId, 0.0);

            // Run fraud detection
            FraudAlert alert = engine.analyse(txn, recentCount, lastLocation, avgAmount);

            // Persist to DB
            txnDAO.insert(txn);
            if (alert != null) alertDAO.insert(alert);

            // Update user stats
            recentCountMap.put(userId, recentCount + 1);
            lastLocationMap.put(userId, location);
            avgAmountMap.put(userId,
                    avgAmount == 0 ? amount : (avgAmount + amount) / 2.0);

            // Update counters
            synchronized (this) {
                totalProcessed++;
                if (alert != null) {
                    totalFraud++;
                    fraudSummary.add(String.format("  %s%-6s%s | ₹%-8.0f | %-12s | Score: %.2f | %s",
                            RED, txnId, RESET, amount, location,
                            alert.getRiskScore(), alert.getAlertType()));
                } else {
                    totalNormal++;
                }
            }

            // Print live row
            printRow(txnId, userId, amount, location, alert, notes);

        } catch (Exception e) {
            System.err.println("Error processing row: " + e.getMessage());
        }
    }

    // ── CSV loader ────────────────────────────────────────────────────
    private List<String[]> loadCSV() throws IOException {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(CSV_FILE))) {
            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                if (first) { first = false; continue; } // skip header
                if (!line.isBlank()) rows.add(line.split(",", 7));
            }
        }
        return rows;
    }

    // ── Console output helpers ────────────────────────────────────────
    private void printBanner() {
        System.out.println(BOLD + CYAN);
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║      FINANCIAL FRAUD PATTERN ANALYZER — SIMULATION       ║");
        System.out.println("║           MIT-WPU · Mini Project · Group 1               ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        System.out.println(RESET);
    }

    private void printTableHeader() {
        System.out.printf(BOLD + "%-8s %-6s %-10s %-14s %-10s %-8s %s\n" + RESET,
                "TxnID", "User", "Amount(₹)", "Location", "Status", "Score", "Alert Type");
        System.out.println("─".repeat(90));
    }

    private synchronized void printRow(String txnId, String userId, double amount,
                                        String location, FraudAlert alert, String notes) {
        String status, score, alertType, color;
        if (alert != null) {
            status    = "FRAUD ⚠";
            score     = String.format("%.2f", alert.getRiskScore());
            alertType = alert.getAlertType();
            color     = RED;
        } else {
            status    = "NORMAL ✓";
            score     = "-";
            alertType = "-";
            color     = GREEN;
        }
        System.out.printf(color + "%-8s %-6s %-10.0f %-14s %-10s %-8s %s\n" + RESET,
                txnId, userId, amount, location, status, score, alertType);
    }

    private void printSummary() {
        System.out.println("\n" + BOLD + "═".repeat(90) + RESET);
        System.out.println(BOLD + CYAN + "                        SIMULATION SUMMARY" + RESET);
        System.out.println(BOLD + "═".repeat(90) + RESET);
        System.out.printf("  Total Transactions : %d\n", totalProcessed);
        System.out.printf(GREEN + "  Normal             : %d\n" + RESET, totalNormal);
        System.out.printf(RED   + "  Fraud Detected     : %d\n" + RESET, totalFraud);
        System.out.printf("  Detection Rate     : %.1f%%\n",
                (double) totalFraud / totalProcessed * 100);
        System.out.println();
        System.out.println(BOLD + RED + "  Flagged Transactions:" + RESET);
        fraudSummary.forEach(System.out::println);
        System.out.println(BOLD + "═".repeat(90) + RESET);
        System.out.println(GREEN + "\n✓ Simulation complete. Check the GUI for full details.\n" + RESET);
    }

    // ── Entry point ───────────────────────────────────────────────────
    public static void main(String[] args) throws Exception {
        new SimulationRunner().run();
    }
}