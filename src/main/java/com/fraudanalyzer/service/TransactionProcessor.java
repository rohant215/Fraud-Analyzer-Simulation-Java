package com.fraudanalyzer.service;

import com.fraudanalyzer.dao.AlertDAO;
import com.fraudanalyzer.dao.TransactionDAO;
import com.fraudanalyzer.detection.FraudDetectionEngine;
import com.fraudanalyzer.model.FraudAlert;
import com.fraudanalyzer.model.Transaction;
import com.fraudanalyzer.util.IDGenerator;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * Processes transactions concurrently using an ExecutorService.
 *
 * JAVA CONCEPTS DEMONSTRATED:
 * ─────────────────────────────────────────────────────────────────────
 *  1. Multithreading – ExecutorService, Callable, Future
 *  2. Runnable        – inner class TransactionTask implements Runnable
 *  3. Thread-safety   – ConcurrentHashMap for user stats, synchronized block
 *  4. Collections     – ConcurrentHashMap, List
 *  5. File Handling   – audit log written to transaction_log.txt
 */
public class TransactionProcessor {

    // Thread pool: 4 worker threads process transactions in parallel
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    private final TransactionDAO      txnDAO;
    private final AlertDAO            alertDAO;
    private final FraudDetectionEngine engine;

    // Thread-safe map: userId → (recentCount, lastLocation, avgAmount)
    private final Map<String, UserStats> userStatsMap = new ConcurrentHashMap<>();

    // Optional callback to notify the GUI when a new alert is generated
    private Consumer<FraudAlert> alertCallback;

    public TransactionProcessor() {
        txnDAO   = new TransactionDAO();
        alertDAO = new AlertDAO();
        engine   = new FraudDetectionEngine();
    }

    public void setAlertCallback(Consumer<FraudAlert> cb) { this.alertCallback = cb; }

    // ── Public API ────────────────────────────────────────────────────

    /**
     * Submit a transaction for asynchronous processing.
     * Returns a Future so callers can wait for the result if needed.
     */
    public Future<FraudAlert> submitTransaction(Transaction txn) {
        txn.setTxnId(IDGenerator.nextTxnId());
        return executor.submit(new TransactionTask(txn));
    }

    /**
     * Block until all submitted tasks finish, then shut down the pool.
     */
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    // ── Inner class: TransactionTask implements Runnable ─────────────
    /**
     * JAVA CONCEPT: Runnable / Callable
     * Each transaction is processed in its own task, submitted to the thread pool.
     */
    private class TransactionTask implements Callable<FraudAlert> {

        private final Transaction txn;

        TransactionTask(Transaction txn) { this.txn = txn; }

        @Override
        public FraudAlert call() {
            System.out.printf("[Thread-%s] Processing txn %s | ₹%.2f | %s%n",
                    Thread.currentThread().getName(), txn.getTxnId(),
                    txn.getAmount(), txn.getLocation());

            try {
                // ── 1. Get / initialise user stats ───────────────────
                UserStats stats = userStatsMap.computeIfAbsent(
                        txn.getUserId(), id -> new UserStats());

                // ── 2. Run fraud detection ────────────────────────────
                FraudAlert alert = engine.analyse(
                        txn,
                        stats.recentCount,
                        stats.lastLocation,
                        stats.avgAmount
                );

                // ── 3. Persist transaction ────────────────────────────
                txnDAO.insert(txn);

                // ── 4. Persist alert if raised ────────────────────────
                if (alert != null) {
                    alertDAO.insert(alert);
                    System.out.printf("[Thread-%s] ALERT generated: %s (score=%.2f)%n",
                            Thread.currentThread().getName(),
                            alert.getAlertType(), alert.getRiskScore());
                    if (alertCallback != null) alertCallback.accept(alert);
                }

                // ── 5. Update user stats (thread-safe) ───────────────
                synchronized (stats) {
                    stats.recentCount++;
                    stats.lastLocation = txn.getLocation();
                    stats.avgAmount    = stats.avgAmount == 0
                            ? txn.getAmount()
                            : (stats.avgAmount + txn.getAmount()) / 2.0;
                }

                // ── 6. Write to file-based audit log ──────────────────
                writeAuditLog(txn, alert);

                return alert;

            } catch (Exception e) {
                System.err.println("[Thread] Error processing txn: " + e.getMessage());
                return null;
            }
        }
    }

    // ── File-based audit log ──────────────────────────────────────────
    /**
     * JAVA CONCEPT: File Handling (BufferedWriter, FileWriter)
     * Every transaction is appended to transaction_log.txt as an audit trail.
     */
    private synchronized void writeAuditLog(Transaction txn, FraudAlert alert) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter("data/transaction_log.txt", true))) {
            String alertInfo = (alert != null)
                    ? " | ALERT: " + alert.getAlertType() + " score=" + String.format("%.2f", alert.getRiskScore())
                    : " | CLEAN";
            bw.write(LocalDateTime.now() + " | " + txn.getTxnId() + " | "
                    + txn.getUserId() + " | ₹" + txn.getAmount()
                    + " | " + txn.getLocation() + alertInfo);
            bw.newLine();
        } catch (IOException e) {
            System.err.println("[Audit] Could not write log: " + e.getMessage());
        }
    }

    /** Helper class to hold per-user running statistics. */
    private static class UserStats {
        int    recentCount   = 0;
        String lastLocation  = null;
        double avgAmount     = 0.0;
    }

    public FraudDetectionEngine getEngine() { return engine; }
}
