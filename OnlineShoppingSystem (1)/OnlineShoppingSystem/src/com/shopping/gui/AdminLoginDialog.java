package com.shopping.gui;

import com.shopping.DBConnection;

import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class AdminLoginDialog extends Dialog {

    private final TextField usernameField = new TextField(18);
    private final TextField passwordField = new TextField(18);
    private final Label statusLabel = new Label(" ");

    public AdminLoginDialog(Frame parent) {
        super(parent, "Admin Login", true);
        setLayout(new GridBagLayout());
        setSize(340, 220);
        setLocationRelativeTo(parent);
        passwordField.setEchoChar('*');

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        add(new Label("Username:"), gbc);
        gbc.gridx = 1;
        add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        add(new Label("Password:"), gbc);
        gbc.gridx = 1;
        add(passwordField, gbc);

        Button loginBtn = new Button("Login");
        Button cancelBtn = new Button("Cancel");
        Panel btnPanel = new Panel(new FlowLayout());
        btnPanel.add(loginBtn);
        btnPanel.add(cancelBtn);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        add(btnPanel, gbc);

        statusLabel.setForeground(Color.RED);
        gbc.gridy = 3;
        add(statusLabel, gbc);

        loginBtn.addActionListener(e -> attemptLogin());
        cancelBtn.addActionListener(e -> dispose());
        passwordField.addActionListener(e -> attemptLogin());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) { dispose(); }
        });
    }

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        String query = "SELECT * FROM admin WHERE username = ? AND password = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                dispose();
                new AdminWindow().setVisible(true);
            } else {
                statusLabel.setText("Invalid username or password.");
            }
        } catch (SQLException e) {
            statusLabel.setText("DB error: " + e.getMessage());
        }
    }
}
