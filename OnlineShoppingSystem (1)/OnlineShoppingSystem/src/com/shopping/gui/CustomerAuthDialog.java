package com.shopping.gui;

import com.shopping.DBConnection;

import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class CustomerAuthDialog extends Dialog {

    private final CardLayout cardLayout = new CardLayout();
    private final Panel cards = new Panel(cardLayout);

    // login fields
    private final TextField loginEmail = new TextField(18);
    private final TextField loginPassword = new TextField(18);
    private final Label loginStatus = new Label(" ");

    // register fields
    private final TextField regName = new TextField(18);
    private final TextField regEmail = new TextField(18);
    private final TextField regPassword = new TextField(18);
    private final TextField regPhone = new TextField(18);
    private final TextField regAddress = new TextField(18);
    private final Label registerStatus = new Label(" ");

    public CustomerAuthDialog(Frame parent) {
        super(parent, "Customer", true);
        setLayout(new BorderLayout());
        setSize(400, 420);
        setLocationRelativeTo(parent);

        Panel switcher = new Panel(new FlowLayout());
        Button showLogin = new Button("Login");
        Button showRegister = new Button("Register");
        switcher.add(showLogin);
        switcher.add(showRegister);
        add(switcher, BorderLayout.NORTH);

        cards.add(buildLoginPanel(), "login");
        cards.add(buildRegisterPanel(), "register");
        add(cards, BorderLayout.CENTER);

        showLogin.addActionListener(e -> cardLayout.show(cards, "login"));
        showRegister.addActionListener(e -> cardLayout.show(cards, "register"));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) { dispose(); }
        });
    }

    private Panel buildLoginPanel() {
        Panel panel = new Panel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        loginPassword.setEchoChar('*');

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new Label("Email:"), gbc);
        gbc.gridx = 1;
        panel.add(loginEmail, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new Label("Password:"), gbc);
        gbc.gridx = 1;
        panel.add(loginPassword, gbc);

        Button loginBtn = new Button("Login");
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        panel.add(loginBtn, gbc);

        loginStatus.setForeground(Color.RED);
        gbc.gridy = 3;
        panel.add(loginStatus, gbc);

        loginBtn.addActionListener(e -> attemptLogin());
        loginPassword.addActionListener(e -> attemptLogin());

        return panel;
    }

    private Panel buildRegisterPanel() {
        Panel panel = new Panel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        regPassword.setEchoChar('*');

        int y = 0;
        gbc.gridx = 0; gbc.gridy = y; panel.add(new Label("Full Name:"), gbc);
        gbc.gridx = 1; panel.add(regName, gbc);

        y++;
        gbc.gridx = 0; gbc.gridy = y; panel.add(new Label("Email:"), gbc);
        gbc.gridx = 1; panel.add(regEmail, gbc);

        y++;
        gbc.gridx = 0; gbc.gridy = y; panel.add(new Label("Password:"), gbc);
        gbc.gridx = 1; panel.add(regPassword, gbc);

        y++;
        gbc.gridx = 0; gbc.gridy = y; panel.add(new Label("Phone:"), gbc);
        gbc.gridx = 1; panel.add(regPhone, gbc);

        y++;
        gbc.gridx = 0; gbc.gridy = y; panel.add(new Label("Address:"), gbc);
        gbc.gridx = 1; panel.add(regAddress, gbc);

        y++;
        Button registerBtn = new Button("Register");
        gbc.gridx = 0; gbc.gridy = y; gbc.gridwidth = 2;
        panel.add(registerBtn, gbc);

        y++;
        registerStatus.setForeground(Color.BLUE);
        gbc.gridy = y;
        panel.add(registerStatus, gbc);

        registerBtn.addActionListener(e -> attemptRegister());

        return panel;
    }

    private void attemptLogin() {
        String email = loginEmail.getText().trim();
        String password = loginPassword.getText();

        String query = "SELECT * FROM users WHERE email = ? AND password = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setString(1, email);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int userId = rs.getInt("user_id");
                String name = rs.getString("name");
                dispose();
                new CustomerWindow(userId, name).setVisible(true);
            } else {
                loginStatus.setText("Invalid email or password.");
            }
        } catch (SQLException e) {
            loginStatus.setText("DB error: " + e.getMessage());
        }
    }

    private void attemptRegister() {
        String name = regName.getText().trim();
        String email = regEmail.getText().trim();
        String password = regPassword.getText();
        String phone = regPhone.getText().trim();
        String address = regAddress.getText().trim();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            registerStatus.setText("Name, email and password are required.");
            return;
        }

        String query = "INSERT INTO users (name, email, password, phone, address) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.setString(4, phone);
            ps.setString(5, address);
            ps.executeUpdate();
            registerStatus.setText("Registration successful! Click 'Login' to sign in.");
        } catch (SQLException e) {
            registerStatus.setText("Error (email may already be used): " + e.getMessage());
        }
    }
}
