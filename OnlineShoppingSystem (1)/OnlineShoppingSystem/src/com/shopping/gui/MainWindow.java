package com.shopping.gui;

import java.awt.*;
import java.awt.event.*;

public class MainWindow extends Frame {

    public MainWindow() {
        super("Online Shopping System");
        setLayout(new GridBagLayout());
        setSize(420, 260);
        setLocationRelativeTo(null);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 12, 12, 12);
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Label title = new Label("Online Shopping System", Label.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        gbc.gridy = 0;
        add(title, gbc);

        Button adminBtn = new Button("Admin Login");
        adminBtn.setFont(new Font("SansSerif", Font.PLAIN, 14));
        gbc.gridy = 1;
        add(adminBtn, gbc);

        Button customerBtn = new Button("Customer");
        customerBtn.setFont(new Font("SansSerif", Font.PLAIN, 14));
        gbc.gridy = 2;
        add(customerBtn, gbc);

        Button exitBtn = new Button("Exit");
        exitBtn.setFont(new Font("SansSerif", Font.PLAIN, 14));
        gbc.gridy = 3;
        add(exitBtn, gbc);

        adminBtn.addActionListener(e -> new AdminLoginDialog(this).setVisible(true));
        customerBtn.addActionListener(e -> new CustomerAuthDialog(this).setVisible(true));
        exitBtn.addActionListener(e -> {
            dispose();
            System.exit(0);
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dispose();
                System.exit(0);
            }
        });
    }
}
