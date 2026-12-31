package com.abhishek;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.util.Random;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;

public class ATMSimulator extends JFrame {
    // Dark-Blue ATM Color Palette
    private static final Color BG_DARK = new Color(15, 23, 42);       // Deep Navy (#0F172A)
    private static final Color CARD_BG = new Color(30, 41, 59);       // Slate Navy (#1E293B)
    private static final Color HEADER_BG = new Color(10, 15, 30);     // Darker Header (#0A0F1E)
    private static final Color BTN_PRIMARY = new Color(37, 99, 235);  // Royal Blue (#2563EB)
    private static final Color BTN_HOVER = new Color(59, 130, 246);   // Bright Blue (#3B82F6)
    private static final Color BTN_SECONDARY = new Color(51, 65, 85); // Muted Slate (#334155)
    private static final Color BTN_SEC_HOVER = new Color(71, 85, 105);
    private static final Color BTN_DANGER = new Color(185, 28, 28);   // Crimson (#B91C1C)
    private static final Color BTN_DANGER_HOVER = new Color(220, 38, 38);
    private static final Color TEXT_PRIMARY = new Color(248, 250, 252);
    private static final Color TEXT_MUTED = new Color(148, 163, 184);
    private static final Color BORDER_COLOR = new Color(51, 65, 85);

    Connection conn;
    String currentAccount;
    String currentHolderName;

    JTextField accField;
    JPasswordField pinField;

    public ATMSimulator() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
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

    private JPanel createHeader(String subtitle) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_BG);
        header.setBorder(new CompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
            new EmptyBorder(14, 20, 14, 20)
        ));

        JLabel title = new JLabel("NATIONAL ATM KIOSK");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setForeground(new Color(96, 165, 250)); // Soft Sky Blue

        JLabel sub = new JLabel(subtitle);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(TEXT_MUTED);

        header.add(title, BorderLayout.NORTH);
        header.add(sub, BorderLayout.SOUTH);
        return header;
    }

    private JButton createStyledButton(String text, Color baseColor, Color hoverColor) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setForeground(TEXT_PRIMARY);
        btn.setBackground(baseColor);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(10, 16, 10, 16));

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(hoverColor);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(baseColor);
            }
        });
        return btn;
    }

    private void styleTextField(JTextField field) {
        field.setBackground(BG_DARK);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        field.setBorder(new CompoundBorder(
            new LineBorder(BORDER_COLOR, 1),
            new EmptyBorder(6, 10, 6, 10)
        ));
    }

    private void loginScreen() {
        getContentPane().removeAll();
        currentAccount = null;
        currentHolderName = null;

        setTitle("ATM Kiosk - Login");
        setSize(400, 320);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_DARK);

        add(createHeader("Insert card details or open a new account"), BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 10, 14));
        formPanel.setBackground(CARD_BG);
        formPanel.setBorder(new EmptyBorder(24, 24, 24, 24));

        JLabel accLabel = new JLabel("Account Number:");
        accLabel.setForeground(TEXT_PRIMARY);
        accLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        formPanel.add(accLabel);

        accField = new JTextField();
        styleTextField(accField);
        formPanel.add(accField);

        JLabel pinLabel = new JLabel("4-Digit PIN:");
        pinLabel.setForeground(TEXT_PRIMARY);
        pinLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        formPanel.add(pinLabel);

        pinField = new JPasswordField();
        styleTextField(pinField);
        formPanel.add(pinField);

        JButton signUpBtn = createStyledButton("Create Account", BTN_SECONDARY, BTN_SEC_HOVER);
        JButton loginBtn = createStyledButton("Login", BTN_PRIMARY, BTN_HOVER);

        signUpBtn.addActionListener(e -> createAccount());
        loginBtn.addActionListener(e -> login());

        formPanel.add(signUpBtn);
        formPanel.add(loginBtn);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(BG_DARK);
        wrapper.setBorder(new EmptyBorder(16, 16, 16, 16));
        wrapper.add(formPanel, BorderLayout.CENTER);

        add(wrapper, BorderLayout.CENTER);
        getRootPane().setDefaultButton(loginBtn); // Allows pressing Enter to login
        revalidate();
        repaint();
        setVisible(true);
    }

    private void createAccount() {
        JTextField nameInput = new JTextField();
        JPasswordField pinInput = new JPasswordField();
        JTextField depositInput = new JTextField("1000");

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 10));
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
        setTitle("ATM Kiosk - " + currentHolderName);
        setSize(450, 390);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_DARK);

        add(createHeader("Welcome, " + currentHolderName + "  |  A/C: " + currentAccount), BorderLayout.NORTH);

        JPanel gridPanel = new JPanel(new GridLayout(4, 2, 12, 12));
        gridPanel.setBackground(BG_DARK);
        gridPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JButton depositBtn = createStyledButton("Deposit Money", BTN_PRIMARY, BTN_HOVER);
        JButton withdrawBtn = createStyledButton("Withdraw Money", BTN_PRIMARY, BTN_HOVER);
        JButton transferBtn = createStyledButton("Transfer Money", BTN_SECONDARY, BTN_SEC_HOVER);
        JButton balanceBtn = createStyledButton("Check Balance", BTN_SECONDARY, BTN_SEC_HOVER);
        JButton miniStmtBtn = createStyledButton("Mini Statement", BTN_SECONDARY, BTN_SEC_HOVER);
        JButton changePinBtn = createStyledButton("Change PIN", BTN_SECONDARY, BTN_SEC_HOVER);
        JButton logoutBtn = createStyledButton("Logout", BTN_DANGER, BTN_DANGER_HOVER);

        depositBtn.addActionListener(e -> depositMoney());
        withdrawBtn.addActionListener(e -> withdrawMoney());
        transferBtn.addActionListener(e -> transferMoney());
        balanceBtn.addActionListener(e -> checkBalance());
        miniStmtBtn.addActionListener(e -> showMiniStatement());
        changePinBtn.addActionListener(e -> changePIN());
        logoutBtn.addActionListener(e -> loginScreen());

        gridPanel.add(depositBtn);
        gridPanel.add(withdrawBtn);
        gridPanel.add(transferBtn);
        gridPanel.add(balanceBtn);
        gridPanel.add(miniStmtBtn);
        gridPanel.add(changePinBtn);
        gridPanel.add(new JLabel()); // Spacer cell
        gridPanel.add(logoutBtn);

        add(gridPanel, BorderLayout.CENTER);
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
                "SELECT transaction_date, transaction_type, amount FROM transactions WHERE account_number=? ORDER BY transaction_id DESC LIMIT 5")) {
            ps.setString(1, currentAccount);
            try (ResultSet rs = ps.executeQuery()) {
                String[] columns = {"Date & Time", "Type", "Amount (₹)"};
                DefaultTableModel model = new DefaultTableModel(columns, 0);

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getString("transaction_date"),
                        rs.getString("transaction_type"),
                        String.format("%.2f", rs.getDouble("amount"))
                    });
                }

                if (model.getRowCount() == 0) {
                    JOptionPane.showMessageDialog(this, "No transactions found yet.");
                    return;
                }

                JTable table = new JTable(model);
                table.setEnabled(false);
                table.setRowHeight(24);
                table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));

                JScrollPane scrollPane = new JScrollPane(table);
                scrollPane.setPreferredSize(new Dimension(400, 155));

                JOptionPane.showMessageDialog(this, scrollPane, "Mini Statement (Last 5)", JOptionPane.PLAIN_MESSAGE);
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
