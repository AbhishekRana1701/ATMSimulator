package com.abhishek;

import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

public class ATMSimulator extends JFrame {
    Connection conn;
    String currentAccount;
    String currentHolderName;

    JTextField accField;
    JPasswordField pinField;

    public ATMSimulator() {
        connectDB();
        loginScreen();
    }

    private void connectDB() {
        try {
            conn = DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/atm_simulator",
                "root",
                "1234" // <-- Update with your MySQL password
            );
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database Connection Failed:\n" + e.getMessage());
            System.exit(1);
        }
    }

    private void loginScreen() {
        getContentPane().removeAll();
        currentAccount = null;
        currentHolderName = null;

        setTitle("ATM Login");
        setSize(340, 210);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 10));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        panel.add(new JLabel("Account Number:"));
        accField = new JTextField();
        panel.add(accField);

        panel.add(new JLabel("PIN:"));
        pinField = new JPasswordField();
        panel.add(pinField);

        panel.add(new JLabel());
        JButton loginBtn = new JButton("Login");
        loginBtn.addActionListener(e -> login());
        panel.add(loginBtn);

        add(panel);
        revalidate();
        repaint();
        setVisible(true);
    }

    private void login() {
        String acc = accField.getText().trim();
        String pin = String.valueOf(pinField.getPassword()).trim();

        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT holder_name FROM accounts WHERE account_number=? AND pin=?")) {
            ps.setString(1, acc);
            ps.setString(2, pin);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                currentAccount = acc;
                currentHolderName = rs.getString("holder_name");
                showMainMenu();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid Account Number or PIN");
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Login Error: " + e.getMessage());
        }
    }

    private void showMainMenu() {
        getContentPane().removeAll();
        setTitle("ATM Menu - " + currentHolderName);
        setSize(350, 340);

        JPanel panel = new JPanel(new GridLayout(7, 1, 8, 8));
        panel.setBorder(new EmptyBorder(15, 25, 15, 25));

        JLabel welcomeLabel = new JLabel("Welcome, " + currentHolderName, SwingConstants.CENTER);
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        panel.add(welcomeLabel);

        JButton depositBtn = new JButton("Deposit Money");
        JButton withdrawBtn = new JButton("Withdraw Money");
        JButton balanceBtn = new JButton("Check Balance");
        JButton miniStmtBtn = new JButton("Mini Statement");
        JButton changePinBtn = new JButton("Change PIN");
        JButton logoutBtn = new JButton("Logout");

        depositBtn.addActionListener(e -> depositMoney());
        withdrawBtn.addActionListener(e -> withdrawMoney());
        balanceBtn.addActionListener(e -> checkBalance());
        miniStmtBtn.addActionListener(e -> showMiniStatement());
        changePinBtn.addActionListener(e -> changePIN());
        logoutBtn.addActionListener(e -> loginScreen());

        panel.add(depositBtn);
        panel.add(withdrawBtn);
        panel.add(balanceBtn);
        panel.add(miniStmtBtn);
        panel.add(changePinBtn);
        panel.add(logoutBtn);

        add(panel);
        revalidate();
        repaint();
    }

    private void depositMoney() {
        Double amt = askValidAmount("Enter Amount to Deposit:");
        if (amt == null) return;

        try {
            try (PreparedStatement update = conn.prepareStatement(
                    "UPDATE accounts SET balance=balance+? WHERE account_number=?")) {
                update.setDouble(1, amt);
                update.setString(2, currentAccount);
                update.executeUpdate();
            }

            try (PreparedStatement tx = conn.prepareStatement(
                    "INSERT INTO transactions(account_number, transaction_type, amount) VALUES (?, 'Deposit', ?)")) {
                tx.setString(1, currentAccount);
                tx.setDouble(2, amt);
                tx.executeUpdate();
            }

            JOptionPane.showMessageDialog(this, "₹" + String.format("%.2f", amt) + " Deposited Successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Deposit Error: " + e.getMessage());
        }
    }

    private void withdrawMoney() {
        Double amt = askValidAmount("Enter Amount to Withdraw:");
        if (amt == null) return;

        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT balance FROM accounts WHERE account_number=?")) {
            ps.setString(1, currentAccount);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                double balance = rs.getDouble("balance");
                if (balance >= amt) {
                    try (PreparedStatement update = conn.prepareStatement(
                            "UPDATE accounts SET balance=balance-? WHERE account_number=?")) {
                        update.setDouble(1, amt);
                        update.setString(2, currentAccount);
                        update.executeUpdate();
                    }

                    try (PreparedStatement tx = conn.prepareStatement(
                            "INSERT INTO transactions(account_number, transaction_type, amount) VALUES (?, 'Withdrawal', ?)")) {
                        tx.setString(1, currentAccount);
                        tx.setDouble(2, amt);
                        tx.executeUpdate();
                    }

                    JOptionPane.showMessageDialog(this,
                        "Withdraw Successful!\nNew Balance: ₹" + String.format("%.2f", (balance - amt)));
                } else {
                    JOptionPane.showMessageDialog(this, "Insufficient Balance!");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Transaction Error: " + e.getMessage());
        }
    }

    private void checkBalance() {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT balance FROM accounts WHERE account_number=?")) {
            ps.setString(1, currentAccount);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                double balance = rs.getDouble("balance");
                JOptionPane.showMessageDialog(this, "Current Balance: ₹" + String.format("%.2f", balance));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void changePIN() {
        String newPin = JOptionPane.showInputDialog(this, "Enter New PIN (4 digits):");
        if (newPin == null) return;
        newPin = newPin.trim();

        if (!newPin.matches("\\d{4}")) {
            JOptionPane.showMessageDialog(this, "Invalid PIN. Please enter exactly 4 numeric digits.");
            return;
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE accounts SET pin=? WHERE account_number=?")) {
            ps.setString(1, newPin);
            ps.setString(2, currentAccount);
            ps.executeUpdate();

            try (PreparedStatement tx = conn.prepareStatement(
                    "INSERT INTO transactions(account_number, transaction_type, amount) VALUES (?, 'PIN Change', 0.00)")) {
                tx.setString(1, currentAccount);
                tx.executeUpdate();
            }

            JOptionPane.showMessageDialog(this, "PIN Changed Successfully!");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showMiniStatement() {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT transaction_type, amount, transaction_date FROM transactions WHERE account_number=? ORDER BY transaction_id DESC LIMIT 5")) {
            ps.setString(1, currentAccount);
            ResultSet rs = ps.executeQuery();

            StringBuilder stmt = new StringBuilder("Last 5 Transactions:\n\n");
            boolean hasRows = false;
            while (rs.next()) {
                hasRows = true;
                stmt.append(rs.getString("transaction_date")).append("  |  ")
                    .append(rs.getString("transaction_type")).append(": ₹")
                    .append(String.format("%.2f", rs.getDouble("amount"))).append("\n");
            }

            if (!hasRows) {
                stmt.append("No transactions found yet.");
            }

            JOptionPane.showMessageDialog(this, stmt.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Double askValidAmount(String prompt) {
        String amtStr = JOptionPane.showInputDialog(this, prompt);
        if (amtStr == null || amtStr.trim().isEmpty()) return null;

        try {
            double amt = Double.parseDouble(amtStr.trim());
            if (amt <= 0) {
                JOptionPane.showMessageDialog(this, "Please enter an amount greater than 0.");
                return null;
            }
            return amt;
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid input. Please enter numbers only.");
            return null;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ATMSimulator::new);
    }
}
