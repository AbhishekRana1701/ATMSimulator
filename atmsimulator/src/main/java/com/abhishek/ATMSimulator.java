package com.abhishek;

import java.awt.*;
import java.sql.*;
import java.util.Random;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class ATMSimulator extends JFrame {
    Connection conn;
    String currentAccount;
    String currentHolderName;

    JTextField accField;
    JPasswordField pinField;

    public ATMSimulator() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        connectDB();
        loginScreen();
        setLocationRelativeTo(null);
    }

    private void connectDB() {
        try {
            conn = DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/atm_simulator",
                "root",
                "1234" 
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
        setSize(360, 230);

        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 12));
        panel.setBorder(new EmptyBorder(22, 22, 22, 22));

        panel.add(new JLabel("Account Number:"));
        accField = new JTextField();
        panel.add(accField);

        panel.add(new JLabel("PIN:"));
        pinField = new JPasswordField();
        panel.add(pinField);

        JButton signUpBtn = new JButton("Create Account");
        JButton loginBtn = new JButton("Login");

        signUpBtn.addActionListener(e -> createAccount());
        loginBtn.addActionListener(e -> login());

        panel.add(signUpBtn);
        panel.add(loginBtn);

        add(panel);
        revalidate();
        repaint();
        setVisible(true);
    }

    private void createAccount() {
        JTextField nameInput = new JTextField();
        JPasswordField pinInput = new JPasswordField();
        JTextField depositInput = new JTextField("1000");

        JPanel form = new JPanel(new GridLayout(3, 2, 6, 8));
        form.add(new JLabel("Full Name:"));
        form.add(nameInput);
        form.add(new JLabel("4-Digit PIN:"));
        form.add(pinInput);
        form.add(new JLabel("Initial Deposit (₹):"));
        form.add(depositInput);

        int choice = JOptionPane.showConfirmDialog(
            this, form, "Open New Account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );
        if (choice != JOptionPane.OK_OPTION) return;

        String name = nameInput.getText().trim();
        String pin = String.valueOf(pinInput.getPassword()).trim();
        String depStr = depositInput.getText().trim();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your full name.");
            return;
        }
        if (!pin.matches("\\d{4}")) {
            JOptionPane.showMessageDialog(this, "PIN must be exactly 4 numeric digits.");
            return;
        }

        double initialDeposit;
        try {
            initialDeposit = Double.parseDouble(depStr);
            if (initialDeposit < 0) {
                JOptionPane.showMessageDialog(this, "Initial deposit cannot be negative.");
                return;
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter a valid deposit amount.");
            return;
        }

        String newAccNo = generateUniqueAccountNumber();
        try {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO accounts(account_number, pin, holder_name, balance) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, newAccNo);
                ps.setString(2, pin);
                ps.setString(3, name);
                ps.setDouble(4, initialDeposit);
                ps.executeUpdate();
            }

            if (initialDeposit > 0) {
                try (PreparedStatement tx = conn.prepareStatement(
                        "INSERT INTO transactions(account_number, transaction_type, amount) VALUES (?, 'Deposit', ?)")) {
                    tx.setString(1, newAccNo);
                    tx.setDouble(2, initialDeposit);
                    tx.executeUpdate();
                }
            }

            accField.setText(newAccNo);
            pinField.setText("");
            JOptionPane.showMessageDialog(this,
                "Account Created!\n\nYour Account Number: " + newAccNo + "\nPlease note it down to log in.");
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error creating account: " + e.getMessage());
        }
    }

    private String generateUniqueAccountNumber() {
        Random rand = new Random();
        while (true) {
            long num = 1000000000L + (long) (rand.nextDouble() * 9000000000L);
            String candidate = String.valueOf(num);
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT 1 FROM accounts WHERE account_number=?")) {
                ps.setString(1, candidate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return candidate;
                }
            } catch (SQLException e) {
                return candidate;
            }
        }
    }

    private void login() {
        String acc = accField.getText().trim();
        String pin = String.valueOf(pinField.getPassword()).trim();

        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT holder_name FROM accounts WHERE account_number=? AND pin=?")) {
            ps.setString(1, acc);
            ps.setString(2, pin);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    currentAccount = acc;
                    currentHolderName = rs.getString("holder_name");
                    showMainMenu();
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid Account Number or PIN");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Login Error: " + e.getMessage());
        }
    }

    private void showMainMenu() {
        getContentPane().removeAll();
        setTitle("ATM Menu - " + currentHolderName);
        setSize(360, 380);

        JPanel panel = new JPanel(new GridLayout(8, 1, 8, 8));
        panel.setBorder(new EmptyBorder(15, 25, 15, 25));

        JLabel welcomeLabel = new JLabel("Welcome, " + currentHolderName, SwingConstants.CENTER);
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        panel.add(welcomeLabel);

        JButton depositBtn = new JButton("Deposit Money");
        JButton withdrawBtn = new JButton("Withdraw Money");
        JButton transferBtn = new JButton("Transfer Money");
        JButton balanceBtn = new JButton("Check Balance");
        JButton miniStmtBtn = new JButton("Mini Statement");
        JButton changePinBtn = new JButton("Change PIN");
        JButton logoutBtn = new JButton("Logout");

        depositBtn.addActionListener(e -> depositMoney());
        withdrawBtn.addActionListener(e -> withdrawMoney());
        transferBtn.addActionListener(e -> transferMoney());
        balanceBtn.addActionListener(e -> checkBalance());
        miniStmtBtn.addActionListener(e -> showMiniStatement());
        changePinBtn.addActionListener(e -> changePIN());
        logoutBtn.addActionListener(e -> loginScreen());

        panel.add(depositBtn);
        panel.add(withdrawBtn);
        panel.add(transferBtn);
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
            try (ResultSet rs = ps.executeQuery()) {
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
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Transaction Error: " + e.getMessage());
        }
    }

    private void transferMoney() {
        String recipientAcc = JOptionPane.showInputDialog(this, "Enter Recipient Account Number:");
        if (recipientAcc == null || recipientAcc.trim().isEmpty()) return;
        recipientAcc = recipientAcc.trim();

        if (recipientAcc.equals(currentAccount)) {
            JOptionPane.showMessageDialog(this, "You cannot transfer money to your own account.");
            return;
        }

        try {
            String recipientName;
            try (PreparedStatement checkRecip = conn.prepareStatement(
                    "SELECT holder_name FROM accounts WHERE account_number=?")) {
                checkRecip.setString(1, recipientAcc);
                try (ResultSet rs = checkRecip.executeQuery()) {
                    if (!rs.next()) {
                        JOptionPane.showMessageDialog(this, "Recipient account not found.");
                        return;
                    }
                    recipientName = rs.getString("holder_name");
                }
            }

            Double amt = askValidAmount("Transfer to " + recipientName + " (" + recipientAcc + ")\nEnter Amount:");
            if (amt == null) return;

            conn.setAutoCommit(false);
            try {
                double senderBalance;
                try (PreparedStatement checkBal = conn.prepareStatement(
                        "SELECT balance FROM accounts WHERE account_number=?")) {
                    checkBal.setString(1, currentAccount);
                    try (ResultSet rs = checkBal.executeQuery()) {
                        rs.next();
                        senderBalance = rs.getDouble("balance");
                    }
                }

                if (senderBalance < amt) {
                    conn.rollback();
                    JOptionPane.showMessageDialog(this, "Insufficient Balance!");
                    return;
                }

                try (PreparedStatement debit = conn.prepareStatement(
                        "UPDATE accounts SET balance=balance-? WHERE account_number=?")) {
                    debit.setDouble(1, amt);
                    debit.setString(2, currentAccount);
                    debit.executeUpdate();
                }

                try (PreparedStatement credit = conn.prepareStatement(
                        "UPDATE accounts SET balance=balance+? WHERE account_number=?")) {
                    credit.setDouble(1, amt);
                    credit.setString(2, recipientAcc);
                    credit.executeUpdate();
                }

                try (PreparedStatement txOut = conn.prepareStatement(
                        "INSERT INTO transactions(account_number, transaction_type, amount) VALUES (?, 'Withdrawal', ?)")) {
                    txOut.setString(1, currentAccount);
                    txOut.setDouble(2, amt);
                    txOut.executeUpdate();
                }

                try (PreparedStatement txIn = conn.prepareStatement(
                        "INSERT INTO transactions(account_number, transaction_type, amount) VALUES (?, 'Deposit', ?)")) {
                    txIn.setString(1, recipientAcc);
                    txIn.setDouble(2, amt);
                    txIn.executeUpdate();
                }

                conn.commit();
                JOptionPane.showMessageDialog(this,
                    "₹" + String.format("%.2f", amt) + " transferred to " + recipientName + "!");
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Transfer Error: " + e.getMessage());
        }
    }

    private void checkBalance() {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT balance FROM accounts WHERE account_number=?")) {
            ps.setString(1, currentAccount);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    double balance = rs.getDouble("balance");
                    JOptionPane.showMessageDialog(this, "Current Balance: ₹" + String.format("%.2f", balance));
                }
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

        String confirmPin = JOptionPane.showInputDialog(this, "Confirm New PIN:");
        if (confirmPin == null || !newPin.equals(confirmPin.trim())) {
            JOptionPane.showMessageDialog(this, "PINs did not match. PIN unchanged.");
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
            try (ResultSet rs = ps.executeQuery()) {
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
            }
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
