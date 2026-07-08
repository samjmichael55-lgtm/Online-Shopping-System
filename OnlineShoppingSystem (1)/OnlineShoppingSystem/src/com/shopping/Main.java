package com.shopping;

import java.sql.Connection;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        Connection con = DBConnection.getConnection();
        if (con == null) {
            System.out.println("Could not connect to the database. Check DBConnection.java settings and that MySQL is running.");
            return;
        }

        boolean running = true;
        while (running) {
            System.out.println("\n===================================");
            System.out.println("   ONLINE SHOPPING SYSTEM");
            System.out.println("===================================");
            System.out.println("1. Admin Login");
            System.out.println("2. Customer");
            System.out.println("0. Exit");
            System.out.print("Choose an option: ");

            String input = sc.nextLine().trim();
            switch (input) {
                case "1" -> new AdminMenu(sc).start();
                case "2" -> new CustomerMenu(sc).start();
                case "0" -> {
                    running = false;
                    System.out.println("Goodbye!");
                }
                default -> System.out.println("Invalid option.");
            }
        }
        sc.close();
    }
}
