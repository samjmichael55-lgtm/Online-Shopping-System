package com.shopping.gui;

import com.shopping.DBConnection;

import java.awt.*;

/**
 * Entry point for the AWT GUI version of the Online Shopping System.
 * Run this class instead of com.shopping.Main to use the graphical interface.
 */
public class GuiMain {
    public static void main(String[] args) {
        if (DBConnection.getConnection() == null) {
            System.out.println("Could not connect to the database. Check DBConnection.java settings and that MySQL is running.");
            return;
        }
        EventQueue.invokeLater(() -> new MainWindow().setVisible(true));
    }
}
