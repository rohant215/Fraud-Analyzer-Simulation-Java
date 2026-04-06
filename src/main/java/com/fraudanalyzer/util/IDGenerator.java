package com.fraudanalyzer.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe ID generator for all entities.
 * Uses AtomicInteger to safely generate IDs across multiple threads.
 */
public class IDGenerator {

    private static final AtomicInteger txnCounter   = new AtomicInteger(100);
    private static final AtomicInteger alertCounter = new AtomicInteger(100);
    private static final AtomicInteger logCounter   = new AtomicInteger(100);
    private static final AtomicInteger userCounter  = new AtomicInteger(10);

    public static String nextTxnId()   { return "T" + txnCounter.incrementAndGet(); }
    public static String nextAlertId() { return "A" + alertCounter.incrementAndGet(); }
    public static String nextLogId()   { return "L" + logCounter.incrementAndGet(); }
    public static String nextUserId()  { return "U" + String.format("%03d", userCounter.incrementAndGet()); }
}
