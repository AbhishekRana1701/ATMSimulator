package com.abhishek;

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
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class ATMSimulator extends JFrame {
    Connection conn;
    String currentAccount;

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
                "1234" // 
            );
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database Connection Failed:\n" + e.getMessage());
            System.exit(1);
        }
    }

    private void loginScreen() {
        setTitle("ATM Login");
        setLayout(new GridLayout(3, 2, 5, 5));
        setSize(320, 180);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        add(new JLabel("Account Number:"));
        accField = new JTextField();
        add(accField);

        add(new JLabel("PIN:"));
        pinField = new JPasswordField();
        add(pinField);

        add(new JLabel()); // Empty spacer cell
        JButton loginBtn = new JButton("Login");
        loginBtn.addActionListener(e -> login());
        add(loginBtn);

        setVisible(true);
    }

    private void login() {
        String acc = accField.getText().trim();
        String pin = String.valueOf(pinField.getPassword()).trim();

        try {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM accounts WHERE account_number=? AND pin=?"
            );
            ps.setString(1, acc);
            ps.setString(2, pin);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                currentAccount = acc;
                showMainMenu();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid Account or PIN");
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Login Error: " + e.getMessage());
        }
    }

    private void showMainMenu() {
        getContentPane().removeAll();
        setTitle("ATM Menu");
        setLayout(new GridLayout(4, 1, 5, 5));
        setSize(300, 250);

        JButton withdrawBtn = new JButton("Withdraw Money");
        JButton balanceBtn = new JButton("Check Balance");
        JButton changePinBtn = new JButton("Change PIN");
        JButton miniStmtBtn = new JButton("Mini Statement");

        withdrawBtn.addActionListener(e -> withdrawMoney());
        balanceBtn.addActionListener(e -> checkBalance());
        changePinBtn.addActionListener(e -> changePIN());
        miniStmtBtn.addActionListener(e -> showMiniStatement());

        add(withdrawBtn);
        add(balanceBtn);
        add(changePinBtn);
        add(miniStmtBtn);

        revalidate();
        repaint();
    }

    private void withdrawMoney() {
        String amtStr = JOptionPane.showInputDialog(this, "Enter Amount to Withdraw:");
        if (amtStr == null || amtStr.trim().isEmpty()) return;

        double amt;
        try {
            amt = Double.parseDouble(amtStr.trim());
            if (amt <= 0) {
                JOptionPane.showMessageDialog(this, "Enter a positive amount.");
                return;
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter a valid number.");
            return;
        }

        try {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT balance FROM accounts WHERE account_number=?"
            );
            ps.setString(1, currentAccount);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                double balance = rs.getDouble("balance");
                if (balance >= amt) {
                    PreparedStatement update = conn.prepareStatement(
                        "UPDATE accounts SET balance=balance-? WHERE account_number=?"
                    );
                    update.setDouble(1, amt);
                    update.setString(2, currentAccount);
                    update.executeUpdate();

                    PreparedStatement tx = conn.prepareStatement(
                        "INSERT INTO transactions(account_number, transaction_type, amount) VALUES (?, 'Withdrawal', ?)"
                    );
                    tx.setString(1, currentAccount);
                    tx.setDouble(2, amt);
                    tx.executeUpdate();

                    JOptionPane.showMessageDialog(this, "Withdraw Successful. New Balance: ₹" + (balance - amt));
                } else {
                    JOptionPane.showMessageDialog(this, "Insufficient Balance");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Transaction Error: " + e.getMessage());
        }
    }

    private void checkBalance() {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT balance FROM accounts WHERE account_number=?"
            );
            ps.setString(1, currentAccount);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                double balance = rs.getDouble("balance");
                JOptionPane.showMessageDialog(this, "Current Balance: ₹" + balance);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void changePIN() {
        String newPin = JOptionPane.showInputDialog(this, "Enter New PIN (at least 4 digits):");
        if (newPin == null) return;
        newPin = newPin.trim();

        if (newPin.length() < 4 || !newPin.matches("\\d+")) {
            JOptionPane.showMessageDialog(this, "Invalid PIN. Must be at least 4 numeric digits.");
            return;
        }

        try {
            PreparedStatement ps = conn.prepareStatement(
                "UPDATE accounts SET pin=? WHERE account_number=?"
            );
            ps.setString(1, newPin);
            ps.setString(2, currentAccount);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "PIN Changed Successfully.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showMiniStatement() {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT transaction_type, amount, transaction_date FROM transactions WHERE account_number=? ORDER BY transaction_date DESC LIMIT 5"
            );
            ps.setString(1, currentAccount);
            ResultSet rs = ps.executeQuery();

            StringBuilder stmt = new StringBuilder("Mini Statement:\n\n");
            while (rs.next()) {
                stmt.append(rs.getString("transaction_date")).append(" - ")
                    .append(rs.getString("transaction_type")).append(": ₹")
                    .append(rs.getDouble("amount")).append("\n");
            }

            JOptionPane.showMessageDialog(this, stmt.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ATMSimulator::new);
    }
}
