package com.shopping;

import java.sql.*;
import java.util.Scanner;

public class CustomerMenu {

    private final Scanner sc;
    private final Connection con;
    private int loggedInUserId = -1;
    private String loggedInUserName = "";

    public CustomerMenu(Scanner sc) {
        this.sc = sc;
        this.con = DBConnection.getConnection();
    }

    /** Entry point called from Main. Offers Register / Login, then shows customer menu. */
    public void start() {
        System.out.println("\n1. Register  2. Login  0. Back");
        int choice = readInt();
        if (choice == 1) {
            register();
            if (!login()) return;
        } else if (choice == 2) {
            if (!login()) {
                System.out.println("Invalid credentials.");
                return;
            }
        } else {
            return;
        }

        System.out.println("\nWelcome, " + loggedInUserName + "!");
        boolean running = true;
        while (running) {
            System.out.println("\n===== CUSTOMER MENU =====");
            System.out.println("1. Browse Products");
            System.out.println("2. Add to Cart");
            System.out.println("3. View Cart");
            System.out.println("4. Place Order");
            System.out.println("5. View My Orders");
            System.out.println("0. Logout");
            System.out.print("Choose an option: ");

            int c = readInt();
            switch (c) {
                case 1 -> browseProducts();
                case 2 -> addToCart();
                case 3 -> viewCart();
                case 4 -> placeOrder();
                case 5 -> viewOrders();
                case 0 -> running = false;
                default -> System.out.println("Invalid option.");
            }
        }
    }

    // ---------------- AUTH ----------------

    private void register() {
        System.out.print("Full Name: ");
        String name = sc.nextLine();
        System.out.print("Email: ");
        String email = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();
        System.out.print("Phone: ");
        String phone = sc.nextLine();
        System.out.print("Address: ");
        String address = sc.nextLine();

        String query = "INSERT INTO users (name, email, password, phone, address) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.setString(4, phone);
            ps.setString(5, address);
            ps.executeUpdate();
            System.out.println("Registration successful. Please log in.");
        } catch (SQLException e) {
            System.out.println("Error registering (email may already be in use): " + e.getMessage());
        }
    }

    private boolean login() {
        System.out.print("Email: ");
        String email = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();

        String query = "SELECT * FROM users WHERE email = ? AND password = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, email);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                loggedInUserId = rs.getInt("user_id");
                loggedInUserName = rs.getString("name");
                return true;
            }
            return false;
        } catch (SQLException e) {
            System.out.println("Login error: " + e.getMessage());
            return false;
        }
    }

    // ---------------- BROWSE ----------------

    private void browseProducts() {
        String query = "SELECT p.product_id, p.product_name, c.category_name, p.price, p.stock " +
                        "FROM products p LEFT JOIN categories c ON p.category_id = c.category_id " +
                        "WHERE p.stock > 0";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(query)) {
            System.out.println("\n--- Available Products ---");
            System.out.printf("%-5s %-20s %-15s %-10s %-6s%n", "ID", "Name", "Category", "Price", "Stock");
            while (rs.next()) {
                System.out.printf("%-5d %-20s %-15s %-10.2f %-6d%n",
                        rs.getInt("product_id"), rs.getString("product_name"),
                        rs.getString("category_name"), rs.getDouble("price"), rs.getInt("stock"));
            }
        } catch (SQLException e) {
            System.out.println("Error fetching products: " + e.getMessage());
        }
    }

    // ---------------- CART ----------------

    private void addToCart() {
        browseProducts();
        System.out.print("Enter Product ID to add to cart: ");
        int productId = readInt();
        System.out.print("Quantity: ");
        int qty = readInt();

        // Check stock availability
        String stockQuery = "SELECT stock FROM products WHERE product_id = ?";
        try (PreparedStatement ps = con.prepareStatement(stockQuery)) {
            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                System.out.println("Product not found.");
                return;
            }
            if (rs.getInt("stock") < qty) {
                System.out.println("Insufficient stock available.");
                return;
            }
        } catch (SQLException e) {
            System.out.println("Error checking stock: " + e.getMessage());
            return;
        }

        String query = "INSERT INTO cart (user_id, product_id, quantity) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, loggedInUserId);
            ps.setInt(2, productId);
            ps.setInt(3, qty);
            ps.executeUpdate();
            System.out.println("Added to cart.");
        } catch (SQLException e) {
            System.out.println("Error adding to cart: " + e.getMessage());
        }
    }

    private void viewCart() {
        String query = "SELECT c.cart_id, p.product_name, p.price, c.quantity, (p.price * c.quantity) AS subtotal " +
                        "FROM cart c JOIN products p ON c.product_id = p.product_id WHERE c.user_id = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, loggedInUserId);
            ResultSet rs = ps.executeQuery();
            System.out.println("\n--- My Cart ---");
            System.out.printf("%-8s %-20s %-10s %-8s %-10s%n", "CartID", "Product", "Price", "Qty", "Subtotal");
            double total = 0;
            while (rs.next()) {
                System.out.printf("%-8d %-20s %-10.2f %-8d %-10.2f%n",
                        rs.getInt("cart_id"), rs.getString("product_name"),
                        rs.getDouble("price"), rs.getInt("quantity"), rs.getDouble("subtotal"));
                total += rs.getDouble("subtotal");
            }
            System.out.printf("Cart Total: %.2f%n", total);
        } catch (SQLException e) {
            System.out.println("Error fetching cart: " + e.getMessage());
        }
    }

    // ---------------- ORDER ----------------

    private void placeOrder() {
        String cartQuery = "SELECT c.product_id, p.product_name, p.price, c.quantity, p.stock " +
                            "FROM cart c JOIN products p ON c.product_id = p.product_id WHERE c.user_id = ?";
        try (PreparedStatement ps = con.prepareStatement(cartQuery)) {
            ps.setInt(1, loggedInUserId);
            ResultSet rs = ps.executeQuery();

            double total = 0;
            boolean hasItems = false;
            con.setAutoCommit(false);

            int orderId = insertOrderShell(); // create order row first, total updated after

            while (rs.next()) {
                hasItems = true;
                int productId = rs.getInt("product_id");
                double price = rs.getDouble("price");
                int qty = rs.getInt("quantity");
                int stock = rs.getInt("stock");

                if (stock < qty) {
                    System.out.println("Skipping " + rs.getString("product_name") + " - insufficient stock.");
                    continue;
                }

                total += price * qty;
                insertOrderItem(orderId, productId, qty, price);
                updateStock(productId, stock - qty);
            }

            if (!hasItems) {
                System.out.println("Your cart is empty.");
                con.rollback();
                con.setAutoCommit(true);
                return;
            }

            updateOrderTotal(orderId, total);
            clearCart();

            con.commit();
            con.setAutoCommit(true);
            System.out.println("Order placed successfully! Order ID: " + orderId + ", Total: " + total);

        } catch (SQLException e) {
            try { con.rollback(); con.setAutoCommit(true); } catch (SQLException ex) { /* ignore */ }
            System.out.println("Error placing order: " + e.getMessage());
        }
    }

    private int insertOrderShell() throws SQLException {
        String query = "INSERT INTO orders (user_id, total_amount, status) VALUES (?, 0, 'PLACED')";
        try (PreparedStatement ps = con.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, loggedInUserId);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            keys.next();
            return keys.getInt(1);
        }
    }

    private void insertOrderItem(int orderId, int productId, int qty, double price) throws SQLException {
        String query = "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, orderId);
            ps.setInt(2, productId);
            ps.setInt(3, qty);
            ps.setDouble(4, price);
            ps.executeUpdate();
        }
    }

    private void updateStock(int productId, int newStock) throws SQLException {
        String query = "UPDATE products SET stock = ? WHERE product_id = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, newStock);
            ps.setInt(2, productId);
            ps.executeUpdate();
        }
    }

    private void updateOrderTotal(int orderId, double total) throws SQLException {
        String query = "UPDATE orders SET total_amount = ? WHERE order_id = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setDouble(1, total);
            ps.setInt(2, orderId);
            ps.executeUpdate();
        }
    }

    private void clearCart() throws SQLException {
        String query = "DELETE FROM cart WHERE user_id = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, loggedInUserId);
            ps.executeUpdate();
        }
    }

    private void viewOrders() {
        String query = "SELECT order_id, order_date, total_amount, status FROM orders WHERE user_id = ? ORDER BY order_date DESC";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, loggedInUserId);
            ResultSet rs = ps.executeQuery();
            System.out.println("\n--- My Orders ---");
            while (rs.next()) {
                int orderId = rs.getInt("order_id");
                System.out.printf("Order #%d | Date: %s | Total: %.2f | Status: %s%n",
                        orderId, rs.getTimestamp("order_date"), rs.getDouble("total_amount"), rs.getString("status"));
                printOrderItems(orderId);
            }
        } catch (SQLException e) {
            System.out.println("Error fetching orders: " + e.getMessage());
        }
    }

    private void printOrderItems(int orderId) {
        String query = "SELECT p.product_name, oi.quantity, oi.price FROM order_items oi " +
                        "JOIN products p ON oi.product_id = p.product_id WHERE oi.order_id = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, orderId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                System.out.printf("    - %s x%d @ %.2f%n",
                        rs.getString("product_name"), rs.getInt("quantity"), rs.getDouble("price"));
            }
        } catch (SQLException e) {
            System.out.println("Error fetching order items: " + e.getMessage());
        }
    }

    // ---------------- HELPERS ----------------

    private int readInt() {
        while (true) {
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.print("Please enter a valid number: ");
            }
        }
    }
}
