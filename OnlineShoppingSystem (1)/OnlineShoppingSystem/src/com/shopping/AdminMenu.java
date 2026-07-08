package com.shopping;

import java.sql.*;
import java.util.Scanner;

public class AdminMenu {

    private final Scanner sc;
    private final Connection con;

    public AdminMenu(Scanner sc) {
        this.sc = sc;
        this.con = DBConnection.getConnection();
    }

    /** Entry point called from Main. Handles login then shows the admin menu. */
    public void start() {
        if (!login()) {
            System.out.println("Invalid admin credentials.");
            return;
        }
        System.out.println("\nWelcome, Admin!");
        boolean running = true;
        while (running) {
            System.out.println("\n===== ADMIN MENU =====");
            System.out.println("1. Add Product");
            System.out.println("2. Update Product");
            System.out.println("3. Delete Product");
            System.out.println("4. View All Products");
            System.out.println("5. Manage Categories");
            System.out.println("6. Manage Orders");
            System.out.println("7. View Sales");
            System.out.println("0. Logout");
            System.out.print("Choose an option: ");

            int choice = readInt();
            switch (choice) {
                case 1 -> addProduct();
                case 2 -> updateProduct();
                case 3 -> deleteProduct();
                case 4 -> viewProducts();
                case 5 -> manageCategories();
                case 6 -> manageOrders();
                case 7 -> viewSales();
                case 0 -> running = false;
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private boolean login() {
        System.out.print("Admin Username: ");
        String username = sc.nextLine();
        System.out.print("Admin Password: ");
        String password = sc.nextLine();

        String query = "SELECT * FROM admin WHERE username = ? AND password = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            System.out.println("Login error: " + e.getMessage());
            return false;
        }
    }

    // ---------------- PRODUCTS ----------------

    private void addProduct() {
        try {
            System.out.print("Product Name: ");
            String name = sc.nextLine();

            viewCategories();
            System.out.print("Category ID (or 0 for none): ");
            int categoryId = readInt();

            System.out.print("Price: ");
            double price = readDouble();

            System.out.print("Stock Quantity: ");
            int stock = readInt();

            System.out.print("Description: ");
            String description = sc.nextLine();

            String query = "INSERT INTO products (product_name, category_id, price, stock, description) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setString(1, name);
                if (categoryId == 0) ps.setNull(2, Types.INTEGER); else ps.setInt(2, categoryId);
                ps.setDouble(3, price);
                ps.setInt(4, stock);
                ps.setString(5, description);
                ps.executeUpdate();
                System.out.println("Product added successfully.");
            }
        } catch (SQLException e) {
            System.out.println("Error adding product: " + e.getMessage());
        }
    }

    private void updateProduct() {
        viewProducts();
        System.out.print("Enter Product ID to update: ");
        int id = readInt();

        System.out.print("New Price (enter -1 to skip): ");
        double price = readDouble();

        System.out.print("New Stock (enter -1 to skip): ");
        int stock = readInt();

        StringBuilder query = new StringBuilder("UPDATE products SET ");
        boolean first = true;
        if (price >= 0) { query.append("price = ?"); first = false; }
        if (stock >= 0) { query.append(first ? "" : ", ").append("stock = ?"); first = false; }

        if (first) {
            System.out.println("Nothing to update.");
            return;
        }
        query.append(" WHERE product_id = ?");

        try (PreparedStatement ps = con.prepareStatement(query.toString())) {
            int idx = 1;
            if (price >= 0) ps.setDouble(idx++, price);
            if (stock >= 0) ps.setInt(idx++, stock);
            ps.setInt(idx, id);
            int rows = ps.executeUpdate();
            System.out.println(rows > 0 ? "Product updated." : "Product not found.");
        } catch (SQLException e) {
            System.out.println("Error updating product: " + e.getMessage());
        }
    }

    private void deleteProduct() {
        viewProducts();
        System.out.print("Enter Product ID to delete: ");
        int id = readInt();

        String query = "DELETE FROM products WHERE product_id = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            System.out.println(rows > 0 ? "Product deleted." : "Product not found.");
        } catch (SQLException e) {
            System.out.println("Error deleting product (it may be referenced in existing orders/cart): " + e.getMessage());
        }
    }

    private void viewProducts() {
        String query = "SELECT p.product_id, p.product_name, c.category_name, p.price, p.stock " +
                        "FROM products p LEFT JOIN categories c ON p.category_id = c.category_id";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(query)) {
            System.out.println("\n--- Products ---");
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

    // ---------------- CATEGORIES ----------------

    private void manageCategories() {
        System.out.println("\n1. Add Category  2. View Categories  3. Delete Category");
        int choice = readInt();
        switch (choice) {
            case 1 -> addCategory();
            case 2 -> viewCategories();
            case 3 -> deleteCategory();
            default -> System.out.println("Invalid option.");
        }
    }

    private void addCategory() {
        System.out.print("Category Name: ");
        String name = sc.nextLine();
        String query = "INSERT INTO categories (category_name) VALUES (?)";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, name);
            ps.executeUpdate();
            System.out.println("Category added.");
        } catch (SQLException e) {
            System.out.println("Error adding category: " + e.getMessage());
        }
    }

    private void viewCategories() {
        String query = "SELECT * FROM categories";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(query)) {
            System.out.println("\n--- Categories ---");
            while (rs.next()) {
                System.out.println(rs.getInt("category_id") + " - " + rs.getString("category_name"));
            }
        } catch (SQLException e) {
            System.out.println("Error fetching categories: " + e.getMessage());
        }
    }

    private void deleteCategory() {
        viewCategories();
        System.out.print("Enter Category ID to delete: ");
        int id = readInt();
        String query = "DELETE FROM categories WHERE category_id = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            System.out.println(rows > 0 ? "Category deleted." : "Category not found.");
        } catch (SQLException e) {
            System.out.println("Error deleting category: " + e.getMessage());
        }
    }

    // ---------------- ORDERS ----------------

    private void manageOrders() {
        String query = "SELECT o.order_id, u.name, o.order_date, o.total_amount, o.status " +
                        "FROM orders o JOIN users u ON o.user_id = u.user_id ORDER BY o.order_date DESC";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(query)) {
            System.out.println("\n--- All Orders ---");
            System.out.printf("%-5s %-15s %-20s %-10s %-10s%n", "ID", "Customer", "Date", "Total", "Status");
            while (rs.next()) {
                System.out.printf("%-5d %-15s %-20s %-10.2f %-10s%n",
                        rs.getInt("order_id"), rs.getString("name"),
                        rs.getTimestamp("order_date").toString(),
                        rs.getDouble("total_amount"), rs.getString("status"));
            }
        } catch (SQLException e) {
            System.out.println("Error fetching orders: " + e.getMessage());
            return;
        }

        System.out.print("\nEnter Order ID to update status (0 to skip): ");
        int orderId = readInt();
        if (orderId == 0) return;

        System.out.print("New Status (PLACED / SHIPPED / DELIVERED / CANCELLED): ");
        String status = sc.nextLine();

        String update = "UPDATE orders SET status = ? WHERE order_id = ?";
        try (PreparedStatement ps = con.prepareStatement(update)) {
            ps.setString(1, status.toUpperCase());
            ps.setInt(2, orderId);
            int rows = ps.executeUpdate();
            System.out.println(rows > 0 ? "Order status updated." : "Order not found.");
        } catch (SQLException e) {
            System.out.println("Error updating order: " + e.getMessage());
        }
    }

    // ---------------- SALES ----------------

    private void viewSales() {
        String totalQuery = "SELECT COUNT(*) AS total_orders, COALESCE(SUM(total_amount),0) AS total_sales FROM orders WHERE status != 'CANCELLED'";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(totalQuery)) {
            if (rs.next()) {
                System.out.println("\n--- Sales Summary ---");
                System.out.println("Total Orders: " + rs.getInt("total_orders"));
                System.out.printf("Total Sales Revenue: %.2f%n", rs.getDouble("total_sales"));
            }
        } catch (SQLException e) {
            System.out.println("Error fetching sales summary: " + e.getMessage());
        }

        String topProducts = "SELECT p.product_name, SUM(oi.quantity) AS units_sold, SUM(oi.quantity * oi.price) AS revenue " +
                              "FROM order_items oi JOIN products p ON oi.product_id = p.product_id " +
                              "GROUP BY p.product_id ORDER BY revenue DESC";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(topProducts)) {
            System.out.println("\n--- Sales By Product ---");
            System.out.printf("%-20s %-12s %-10s%n", "Product", "Units Sold", "Revenue");
            while (rs.next()) {
                System.out.printf("%-20s %-12d %-10.2f%n",
                        rs.getString("product_name"), rs.getInt("units_sold"), rs.getDouble("revenue"));
            }
        } catch (SQLException e) {
            System.out.println("Error fetching product sales: " + e.getMessage());
        }
    }

    // ---------------- HELPERS ----------------

    private int readInt() {
        while (true) {
            try {
                int val = Integer.parseInt(sc.nextLine().trim());
                return val;
            } catch (NumberFormatException e) {
                System.out.print("Please enter a valid number: ");
            }
        }
    }

    private double readDouble() {
        while (true) {
            try {
                return Double.parseDouble(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.print("Please enter a valid number: ");
            }
        }
    }
}
