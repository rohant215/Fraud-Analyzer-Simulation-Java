package com.fraudanalyzer.dao;

import com.fraudanalyzer.model.FraudAlert;
import com.fraudanalyzer.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * AlertDAO handles all SQL operations for the fraud_alerts table.
 */
public class AlertDAO implements GenericDAO<FraudAlert, String> {

    @Override
    public boolean insert(FraudAlert alert) {
        String sql = "INSERT INTO fraud_alerts (alert_id, txn_id, risk_score, alert_type, status, generated_time) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, alert.getAlertId());
            ps.setString(2, alert.getTxnId());
            ps.setDouble(3, alert.getRiskScore());
            ps.setString(4, alert.getAlertType());
            ps.setString(5, alert.getStatus());
            ps.setTimestamp(6, Timestamp.valueOf(alert.getGeneratedTime()));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[AlertDAO] Insert error: " + e.getMessage());
            return false;
        }
    }

    @Override
    public FraudAlert findById(String alertId) {
        String sql = "SELECT * FROM fraud_alerts WHERE alert_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, alertId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) {
            System.err.println("[AlertDAO] FindById error: " + e.getMessage());
        }
        return null;
    }

    @Override
    public List<FraudAlert> findAll() {
        List<FraudAlert> list = new ArrayList<>();
        String sql = "SELECT * FROM fraud_alerts ORDER BY generated_time DESC";
        try (Statement stmt = DBConnection.getConnection().createStatement();
             ResultSet rs   = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            System.err.println("[AlertDAO] FindAll error: " + e.getMessage());
        }
        return list;
    }

    @Override
    public boolean update(FraudAlert alert) {
        String sql = "UPDATE fraud_alerts SET status = ? WHERE alert_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, alert.getStatus());
            ps.setString(2, alert.getAlertId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[AlertDAO] Update error: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean delete(String id) {
        String sql = "DELETE FROM fraud_alerts WHERE alert_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[AlertDAO] Delete error: " + e.getMessage());
            return false;
        }
    }

    public long countOpen() {
        String sql = "SELECT COUNT(*) FROM fraud_alerts WHERE status = 'OPEN'";
        try (Statement stmt = DBConnection.getConnection().createStatement();
             ResultSet rs   = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getLong(1);
        } catch (SQLException e) {
            System.err.println("[AlertDAO] Count error: " + e.getMessage());
        }
        return 0;
    }

    public long countHighRisk() {
        String sql = "SELECT COUNT(*) FROM fraud_alerts WHERE risk_score >= 0.75";
        try (Statement stmt = DBConnection.getConnection().createStatement();
             ResultSet rs   = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getLong(1);
        } catch (SQLException e) {
            System.err.println("[AlertDAO] CountHighRisk error: " + e.getMessage());
        }
        return 0;
    }

    private FraudAlert mapRow(ResultSet rs) throws SQLException {
        FraudAlert a = new FraudAlert();
        a.setAlertId(rs.getString("alert_id"));
        a.setTxnId(rs.getString("txn_id"));
        a.setRiskScore(rs.getDouble("risk_score"));
        a.setAlertType(rs.getString("alert_type"));
        a.setStatus(rs.getString("status"));
        a.setGeneratedTime(rs.getTimestamp("generated_time").toLocalDateTime());
        return a;
    }
}
