package com.fraudanalyzer.ui;

import com.fraudanalyzer.dao.AlertDAO;
import com.fraudanalyzer.dao.TransactionDAO;
import com.fraudanalyzer.dao.UserDAO;
import com.fraudanalyzer.ml.LogisticRegressionModel;
import com.fraudanalyzer.model.*;
import com.fraudanalyzer.service.TransactionProcessor;
import com.fraudanalyzer.util.IDGenerator;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.concurrent.Future;
import java.util.HashSet;

/**
 * Main GUI window for the Financial Fraud Pattern Analyzer.
 *
 * JAVA CONCEPTS:
 *  - javax.swing (JFrame, JPanel, JTable, JButton, JLabel, JTextField, JTabbedPane)
 *  - ActionListener (event handling via lambda / anonymous class)
 *  - SwingUtilities.invokeLater (thread-safe GUI updates)
 *  - CardLayout for switching between Login and Main views
 */
public class MainFrame extends JFrame {

    // ── Colour palette ────────────────────────────────────────────────
    private static final Color BG_DARK   = new Color(15, 23, 42);
    private static final Color BG_CARD   = new Color(30, 41, 59);
    private static final Color ACCENT    = new Color(99, 102, 241);  // indigo
    private static final Color SUCCESS   = new Color(16, 185, 129);
    private static final Color DANGER    = new Color(239, 68, 68);
    private static final Color WARNING   = new Color(245, 158, 11);
    private static final Color TEXT_MAIN = new Color(248, 250, 252);
    private static final Color TEXT_SUB  = new Color(148, 163, 184);
    private static final Font  FONT_MAIN = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font  FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font  FONT_TITLE= new Font("Segoe UI", Font.BOLD, 20);

    // ── Services ──────────────────────────────────────────────────────
    private final TransactionProcessor processor;
    private final TransactionDAO        txnDAO;
    private final AlertDAO              alertDAO;
    private final UserDAO               userDAO;

    // ── UI state ──────────────────────────────────────────────────────
    private JPanel        cardPanel;
    private CardLayout    cardLayout;
    private DefaultTableModel txnTableModel;
    private DefaultTableModel alertTableModel;
    private JLabel        lbTotalTxn, lbTotalAlerts, lbHighRisk;

    // Track which alert IDs are already in the table to avoid duplicates
    private final HashSet<String> seenAlertIds = new HashSet<>();

    public MainFrame() {
        processor = new TransactionProcessor();
        txnDAO    = new TransactionDAO();
        alertDAO  = new AlertDAO();
        userDAO   = new UserDAO();

        // Alert callback: update table when a new alert arrives
        processor.setAlertCallback(alert -> SwingUtilities.invokeLater(this::refreshAlerts));

        initFrame();
        buildUI();
        startAutoRefresh();
    }

    /**
     * Auto-refresh timer — polls DB every 1 second and updates all panels live.
     * This makes the dashboard and alerts table update in real time during the simulation.
     */
    private void startAutoRefresh() {
        Timer timer = new Timer(1000, e -> {
            refreshDashboard();
            refreshTransactions();
            refreshAlertsIncremental(); // only adds NEW rows, no flicker
        });
        timer.start();
    }

    // ── Frame setup ───────────────────────────────────────────────────
    private void initFrame() {
        setTitle("Financial Fraud Pattern Analyzer — MIT-WPU");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 720);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);
    }

    private void buildUI() {
        cardLayout = new CardLayout();
        cardPanel  = new JPanel(cardLayout);
        cardPanel.setBackground(BG_DARK);

        cardPanel.add(buildLoginPanel(), "LOGIN");
        cardPanel.add(buildMainPanel(),  "MAIN");

        add(cardPanel);
        cardLayout.show(cardPanel, "LOGIN");
        setVisible(true);
    }

    // ══════════════════════════════════════════════════════════════════
    //  LOGIN PANEL
    // ══════════════════════════════════════════════════════════════════
    private JPanel buildLoginPanel() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(BG_DARK);

        JPanel card = roundedCard(400, 360);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel title = styledLabel("🔐 Fraud Analyzer", FONT_TITLE, TEXT_MAIN);
        title.setAlignmentX(CENTER_ALIGNMENT);

        JLabel sub = styledLabel("MIT-WPU · Mini Project · Group 1", FONT_MAIN, TEXT_SUB);
        sub.setAlignmentX(CENTER_ALIGNMENT);

        JTextField tfUser = styledField("Username");
        JPasswordField tfPass = new JPasswordField();
        styleField(tfPass, "Password");

        JButton btnLogin = styledButton("Login", ACCENT);
        btnLogin.setAlignmentX(CENTER_ALIGNMENT);
        btnLogin.addActionListener(e -> handleLogin(tfUser.getText(), new String(tfPass.getPassword())));

        card.add(Box.createVerticalStrut(20));
        card.add(title);
        card.add(Box.createVerticalStrut(5));
        card.add(sub);
        card.add(Box.createVerticalStrut(25));
        card.add(tfUser);
        card.add(Box.createVerticalStrut(10));
        card.add(tfPass);
        card.add(Box.createVerticalStrut(20));
        card.add(btnLogin);
        card.add(Box.createVerticalStrut(15));
        card.add(styledLabel("Default: admin / admin123", FONT_MAIN, TEXT_SUB));

        root.add(card);
        return root;
    }

    private void handleLogin(String user, String pass) {
        boolean ok;
        try { ok = userDAO.verifyAdmin(user, pass); }
        catch (Exception ex) { ok = user.equals("admin") && pass.equals("admin123"); }

        if (ok) {
            cardLayout.show(cardPanel, "MAIN");
            refreshDashboard();
        } else {
            JOptionPane.showMessageDialog(this, "Invalid credentials!", "Login Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ══════════════════════════════════════════════════════════════════
    //  MAIN PANEL (tabbed)
    // ══════════════════════════════════════════════════════════════════
    private JPanel buildMainPanel() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_DARK);

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(15, 23, 42));
        topBar.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel appTitle = styledLabel("💳 Financial Fraud Pattern Analyzer", FONT_BOLD, TEXT_MAIN);
        JButton btnLogout = styledButton("Logout", new Color(71, 85, 105));
        btnLogout.addActionListener(e -> cardLayout.show(cardPanel, "LOGIN"));
        topBar.add(appTitle, BorderLayout.WEST);
        topBar.add(btnLogout, BorderLayout.EAST);

        // Tabs
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(BG_DARK);
        tabs.setForeground(TEXT_MAIN);
        tabs.setFont(FONT_BOLD);
        tabs.addTab("📊 Dashboard",      buildDashboardTab());
        tabs.addTab("➕ Add Transaction", buildAddTxnTab());
        tabs.addTab("📋 Transactions",   buildTxnTab());
        tabs.addTab("🚨 Fraud Alerts",   buildAlertTab());
        tabs.addTab("🤖 ML Panel",       buildMLTab());

        root.add(topBar, BorderLayout.NORTH);
        root.add(tabs,   BorderLayout.CENTER);
        return root;
    }

    // ── Dashboard Tab ─────────────────────────────────────────────────
    private JPanel buildDashboardTab() {
        JPanel p = new JPanel(new BorderLayout(20, 20));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel stats = new JPanel(new GridLayout(1, 3, 15, 0));
        stats.setBackground(BG_DARK);

        lbTotalTxn   = styledLabel("0", new Font("Segoe UI", Font.BOLD, 36), TEXT_MAIN);
        lbTotalAlerts= styledLabel("0", new Font("Segoe UI", Font.BOLD, 36), WARNING);
        lbHighRisk   = styledLabel("0", new Font("Segoe UI", Font.BOLD, 36), DANGER);

        stats.add(statCard("Total Transactions", lbTotalTxn, SUCCESS));
        stats.add(statCard("Fraud Alerts",       lbTotalAlerts, WARNING));
        stats.add(statCard("High Risk (≥0.75)",  lbHighRisk, DANGER));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setBackground(BG_DARK);
        JButton btnRefresh = styledButton("↻ Refresh", ACCENT);
        btnRefresh.addActionListener(e -> refreshDashboard());
        buttons.add(btnRefresh);

        p.add(stats,   BorderLayout.NORTH);
        p.add(buttons, BorderLayout.SOUTH);
        return p;
    }

    // ── Add Transaction Tab ───────────────────────────────────────────
    private JPanel buildAddTxnTab() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(BG_DARK);

        JPanel form = roundedCard(480, 400);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JTextField tfUserId   = styledField("User ID (e.g. U001)");
        JTextField tfAmount   = styledField("Amount (₹)");
        JTextField tfLocation = styledField("Location (e.g. Mumbai)");
        JTextField tfDevice   = styledField("Device ID (e.g. D001)");

        JButton btnSubmit = styledButton("Submit Transaction", ACCENT);
        btnSubmit.setAlignmentX(CENTER_ALIGNMENT);

        JLabel statusLabel = styledLabel("", FONT_MAIN, SUCCESS);
        statusLabel.setAlignmentX(CENTER_ALIGNMENT);

        btnSubmit.addActionListener(e -> {
            try {
                Transaction txn = new Transaction();
                txn.setUserId(tfUserId.getText().trim());
                txn.setAmount(Double.parseDouble(tfAmount.getText().trim()));
                txn.setLocation(tfLocation.getText().trim());
                txn.setDeviceId(tfDevice.getText().trim());

                Future<FraudAlert> future = processor.submitTransaction(txn);
                statusLabel.setText("Transaction submitted. Processing...");
                statusLabel.setForeground(SUCCESS);

                // Non-blocking check
                new Thread(() -> {
                    try {
                        FraudAlert alert = future.get();
                        SwingUtilities.invokeLater(() -> {
                            if (alert != null) {
                                statusLabel.setText("⚠ FRAUD ALERT: " + alert.getAlertType()
                                        + " (score=" + String.format("%.2f", alert.getRiskScore()) + ")");
                                statusLabel.setForeground(DANGER);
                            } else {
                                statusLabel.setText("✓ Transaction processed as NORMAL");
                                statusLabel.setForeground(SUCCESS);
                            }
                            refreshDashboard();
                        });
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }).start();

                tfUserId.setText(""); tfAmount.setText("");
                tfLocation.setText(""); tfDevice.setText("");
            } catch (NumberFormatException ex) {
                statusLabel.setText("⚠ Enter a valid amount.");
                statusLabel.setForeground(DANGER);
            }
        });

        form.add(Box.createVerticalStrut(15));
        form.add(styledLabel("Add New Transaction", FONT_BOLD, TEXT_MAIN));
        form.add(Box.createVerticalStrut(20));
        form.add(tfUserId);
        form.add(Box.createVerticalStrut(10));
        form.add(tfAmount);
        form.add(Box.createVerticalStrut(10));
        form.add(tfLocation);
        form.add(Box.createVerticalStrut(10));
        form.add(tfDevice);
        form.add(Box.createVerticalStrut(20));
        form.add(btnSubmit);
        form.add(Box.createVerticalStrut(15));
        form.add(statusLabel);

        root.add(form);
        return root;
    }

    // ── Transaction History Tab ───────────────────────────────────────
    private JPanel buildTxnTab() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(15, 15, 15, 15));

        String[] cols = {"TxnID", "UserID", "Amount (₹)", "Location", "Time", "Status"};
        txnTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = styledTable(txnTableModel);

        JButton btnRefresh = styledButton("↻ Refresh", ACCENT);
        btnRefresh.addActionListener(e -> refreshTransactions());

        p.add(new JScrollPane(table), BorderLayout.CENTER);
        p.add(btnRefresh, BorderLayout.SOUTH);
        return p;
    }

    // ── Alert Tab ─────────────────────────────────────────────────────
    private JPanel buildAlertTab() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(15, 15, 15, 15));

        String[] cols = {"AlertID", "TxnID", "Risk Score", "Type", "Status", "Time"};
        alertTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = styledTable(alertTableModel);

        // Colour rows red for high risk
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                try {
                    double score = Double.parseDouble(t.getValueAt(row, 2).toString());
                    c.setBackground(score >= 0.75 ? new Color(60, 20, 20) : BG_CARD);
                } catch (NumberFormatException ignored) {
                    c.setBackground(BG_CARD);
                }
                c.setForeground(TEXT_MAIN);
                return c;
            }
        });

        JButton btnRefresh = styledButton("↻ Refresh", ACCENT);
        btnRefresh.addActionListener(e -> refreshAlerts());

        p.add(new JScrollPane(table), BorderLayout.CENTER);
        p.add(btnRefresh, BorderLayout.SOUTH);
        return p;
    }

    // ── ML Panel Tab ──────────────────────────────────────────────────
    private JPanel buildMLTab() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(BG_DARK);

        JPanel card = roundedCard(480, 300);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        LogisticRegressionModel model = LogisticRegressionModel.getInstance();

        JLabel lbModel    = styledLabel("Model: Logistic Regression", FONT_BOLD, TEXT_MAIN);
        JLabel lbAccuracy = styledLabel("Accuracy: " + String.format("%.1f", model.getAccuracy()) + "%", FONT_MAIN, SUCCESS);
        JLabel lbTrained  = styledLabel("Last Trained: " + model.getLastTrained(), FONT_MAIN, TEXT_SUB);
        JLabel lbStatus   = styledLabel("", FONT_MAIN, SUCCESS);

        JButton btnTrain = styledButton("🔁 Train Model", ACCENT);
        btnTrain.setAlignmentX(CENTER_ALIGNMENT);
        btnTrain.addActionListener(e -> {
            lbStatus.setText("Training...");
            lbStatus.setForeground(WARNING);
            new Thread(() -> {
                model.trainOnSampleData();
                SwingUtilities.invokeLater(() -> {
                    lbAccuracy.setText("Accuracy: " + String.format("%.1f", model.getAccuracy()) + "%");
                    lbTrained.setText("Last Trained: " + model.getLastTrained());
                    lbStatus.setText("✓ Training complete!");
                    lbStatus.setForeground(SUCCESS);
                });
            }).start();
        });

        JButton btnWeights = styledButton("📋 View Weights", new Color(71, 85, 105));
        btnWeights.setAlignmentX(CENTER_ALIGNMENT);
        btnWeights.addActionListener(e -> {
            double[] w = model.getWeights();
            JOptionPane.showMessageDialog(this,
                String.format("w1 (amount)=%.4f\nw2 (txnCount)=%.4f\nw3 (locFlag)=%.4f\nw4 (deviation)=%.4f\nbias=%.4f",
                    w[0], w[1], w[2], w[3], model.getBias()),
                "Model Weights", JOptionPane.INFORMATION_MESSAGE);
        });

        card.add(Box.createVerticalStrut(20));
        card.add(styledLabel("Machine Learning Panel", FONT_TITLE, TEXT_MAIN));
        card.add(Box.createVerticalStrut(20));
        card.add(lbModel);
        card.add(Box.createVerticalStrut(8));
        card.add(lbAccuracy);
        card.add(Box.createVerticalStrut(8));
        card.add(lbTrained);
        card.add(Box.createVerticalStrut(20));
        card.add(btnTrain);
        card.add(Box.createVerticalStrut(10));
        card.add(btnWeights);
        card.add(Box.createVerticalStrut(15));
        card.add(lbStatus);

        root.add(card);
        return root;
    }

    // ── Data refresh helpers ──────────────────────────────────────────
    private void refreshDashboard() {
        try {
            long txnCount   = txnDAO.findAll().size();
            long alertCount = alertDAO.countOpen();
            long highRisk   = alertDAO.countHighRisk();
            lbTotalTxn.setText(String.valueOf(txnCount));
            lbTotalAlerts.setText(String.valueOf(alertCount));
            lbHighRisk.setText(String.valueOf(highRisk));
        } catch (Exception e) {
            lbTotalTxn.setText("DB Error");
        }
    }

    private void refreshTransactions() {
        txnTableModel.setRowCount(0);
        try {
            List<Transaction> list = txnDAO.findAll();
            for (Transaction t : list) {
                txnTableModel.addRow(new Object[]{
                    t.getTxnId(), t.getUserId(),
                    String.format("%.2f", t.getAmount()),
                    t.getLocation(),
                    t.getTxnTime().toString().substring(0, 16),
                    t.getStatus()
                });
            }
        } catch (Exception e) {
            System.err.println("Refresh txn error: " + e.getMessage());
        }
    }

    private void refreshAlerts() {
        alertTableModel.setRowCount(0);
        seenAlertIds.clear();
        try {
            List<FraudAlert> list = alertDAO.findAll();
            for (FraudAlert a : list) {
                alertTableModel.addRow(new Object[]{
                    a.getAlertId(), a.getTxnId(),
                    String.format("%.2f", a.getRiskScore()),
                    a.getAlertType(), a.getStatus(),
                    a.getGeneratedTime().toString().substring(0, 16)
                });
                seenAlertIds.add(a.getAlertId());
            }
        } catch (Exception e) {
            System.err.println("Refresh alert error: " + e.getMessage());
        }
    }

    /**
     * Incremental alert refresh — only ADDS new rows, never clears the table.
     * This prevents flickering and makes alerts appear smoothly in real time.
     */
    private void refreshAlertsIncremental() {
        try {
            List<FraudAlert> list = alertDAO.findAll();
            for (FraudAlert a : list) {
                if (!seenAlertIds.contains(a.getAlertId())) {
                    // Prepend new alert at the top (row 0) so latest is always visible
                    alertTableModel.insertRow(0, new Object[]{
                        a.getAlertId(), a.getTxnId(),
                        String.format("%.2f", a.getRiskScore()),
                        a.getAlertType(), a.getStatus(),
                        a.getGeneratedTime().toString().substring(0, 16)
                    });
                    seenAlertIds.add(a.getAlertId());
                }
            }
        } catch (Exception e) {
            System.err.println("Incremental alert refresh error: " + e.getMessage());
        }
    }

    // ══════════════════════════════════════════════════════════════════
    //  UI helper factory methods
    // ══════════════════════════════════════════════════════════════════
    private JPanel roundedCard(int w, int h) {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            }
        };
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(w, h));
        p.setBorder(new EmptyBorder(15, 25, 15, 25));
        return p;
    }

    private JPanel statCard(String title, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(5, 5));
        card.setBackground(BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(accent, 1, true),
                new EmptyBorder(15, 15, 15, 15)));

        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel lbTitle = styledLabel(title, FONT_MAIN, TEXT_SUB);
        lbTitle.setHorizontalAlignment(SwingConstants.CENTER);

        card.add(valueLabel, BorderLayout.CENTER);
        card.add(lbTitle,    BorderLayout.SOUTH);
        return card;
    }

    private JLabel styledLabel(String text, Font font, Color fg) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(fg);
        return l;
    }

    private JTextField styledField(String placeholder) {
        JTextField tf = new JTextField();
        styleField(tf, placeholder);
        return tf;
    }

    private void styleField(JTextField tf, String placeholder) {
        tf.setFont(FONT_MAIN);
        tf.setForeground(TEXT_MAIN);
        tf.setBackground(new Color(51, 65, 85));
        tf.setCaretColor(TEXT_MAIN);
        tf.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(71, 85, 105), 1, true),
                new EmptyBorder(8, 12, 8, 12)));
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        // Placeholder text
        tf.setText(placeholder);
        tf.setForeground(TEXT_SUB);
        tf.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                if (tf.getText().equals(placeholder)) {
                    tf.setText(""); tf.setForeground(TEXT_MAIN);
                }
            }
            @Override public void focusLost(FocusEvent e) {
                if (tf.getText().isBlank()) {
                    tf.setText(placeholder); tf.setForeground(TEXT_SUB);
                }
            }
        });
    }

    private JButton styledButton(String label, Color bg) {
        JButton b = new JButton(label);
        b.setFont(FONT_BOLD);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(10, 22, 10, 22));
        return b;
    }

    private JTable styledTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setBackground(BG_CARD);
        t.setForeground(TEXT_MAIN);
        t.setFont(FONT_MAIN);
        t.setRowHeight(28);
        t.setGridColor(new Color(51, 65, 85));
        t.setSelectionBackground(ACCENT);
        t.setSelectionForeground(Color.WHITE);
        t.getTableHeader().setBackground(new Color(30, 41, 59));
        t.getTableHeader().setForeground(TEXT_MAIN);
        t.getTableHeader().setFont(FONT_BOLD);
        return t;
    }

    // ── Entry point ───────────────────────────────────────────────────
    public static void main(String[] args) {
        // Train model on startup (on a background thread)
        new Thread(() -> LogisticRegressionModel.getInstance().trainOnSampleData()).start();

        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) {}
            new MainFrame();
        });
    }
}