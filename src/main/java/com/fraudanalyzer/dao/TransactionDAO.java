package com.fraudanalyzer.dao;

import com.fraudanalyzer.model.Transaction;
import com.fraudanalyzer.util.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * TransactionDAO handles all SQL operations for the transactions table.
 *
 * JAVA CONCEPTS DEMONSTRATED:
 *  - Implements interface (GenericDAO)
 *  - JDBC: PreparedStatement, ResultSet, Connection
 *  - Exception handling with try-catch-finally
 *  - Collections: ArrayList
 */
public class TransactionDAO implements GenericDAO<Transaction, String> {

    @Override
    public boolean insert(Transaction txn) {
        String sql = "INSERT INTO transactions (txn_id, user_id, amount, txn_time, location, device_id, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, txn.getTxnId());
            ps.setString(2, txn.getUserId());
            ps.setDouble(3, txn.getAmount());
            ps.setTimestamp(4, Timestamp.valueOf(txn.getTxnTime()));
            ps.setString(5, txn.getLocation());
            ps.setString(6, txn.getDeviceId());
            ps.setString(7, txn.getStatus());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[TransactionDAO] Insert error: " + e.getMessage());
            return false;
        }
    }

    @Override
    public Transaction findById(String txnId) {
        String sql = "SELECT * FROM transactions WHERE txn_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, txnId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) {
            System.err.println("[TransactionDAO] FindById error: " + e.getMessage());
        }
        return null;
    }

    @Override
    public List<Transaction> findAll() {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions ORDER BY txn_time DESC";
        try (Statement stmt = DBConnection.getConnection().createStatement();
             ResultSet rs   = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("[TransactionDAO] FindAll error: " + e.getMessage());
        }
        return list;
    }

    @Override
    public boolean update(Transaction txn) {
        String sql = "UPDATE transactions SET status = ? WHERE txn_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, txn.getStatus());
            ps.setString(2, txn.getTxnId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[TransactionDAO] Update error: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean delete(String txnId) {
        String sql = "DELETE FROM transactions WHERE txn_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, txnId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[TransactionDAO] Delete error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get all transactions for a specific user in the last N hours.
     * Used by the fraud detection engine to detect rapid transaction patterns.
     */
    public List<Transaction> findRecentByUser(String userId, int hours) {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE user_id = ? "
                   + "AND txn_time >= DATE_SUB(NOW(), INTERVAL ? HOUR)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setInt(2, hours);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("[TransactionDAO] FindRecent error: " + e.getMessage());
        }
        return list;
    }

    /** Maps a ResultSet row to a Transaction object. */
    private Transaction mapRow(ResultSet rs) throws SQLException {
        Transaction t = new Transaction();
        t.setTxnId(rs.getString("txn_id"));
        t.setUserId(rs.getString("user_id"));
        t.setAmount(rs.getDouble("amount"));
        t.setTxnTime(rs.getTimestamp("txn_time").toLocalDateTime());
        t.setLocation(rs.getString("location"));
        t.setDeviceId(rs.getString("device_id"));
        t.setStatus(rs.getString("status"));
        return t;
    }
}
