package com.shopping.gui;

import com.shopping.DBConnection;

import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class AdminWindow extends Frame {

    private final CardLayout cardLayout = new CardLayout();
    private final Panel cards = new Panel(cardLayout);

    // ---- Products panel components ----
    private final java.awt.List productList = new java.awt.List(12);
    private final TextField prodNameField = new TextField(15);
    private final Choice prodCategoryChoice = new Choice();
    private final TextField prodPriceField = new TextField(8);
    private final TextField prodStockField = new TextField(6);
    private final TextField prodDescField = new TextField(20);
    private final TextField prodIdField = new TextField(5); // selected product id (read-only-ish)
    private final Label productStatus = new Label(" ");

    // ---- Categories panel components ----
    private final java.awt.List categoryList = new java.awt.List(12);
    private final TextField categoryNameField = new TextField(18);
    private final Label categoryStatus = new Label(" ");

    // ---- Orders panel components ----
    private final java.awt.List orderList = new java.awt.List(12);
    private final TextField orderIdField = new TextField(5);
    private final Choice statusChoice = new Choice();
    private final Label orderStatus = new Label(" ");

    // ---- Sales panel components ----
    private final TextArea salesArea = new TextArea(18, 50);

    public AdminWindow() {
        super("Admin Dashboard");
        setLayout(new BorderLayout());
        setSize(820, 560);
        setLocationRelativeTo(null);

        // Left navigation
        Panel nav = new Panel(new GridLayout(6, 1, 5, 5));
        Button productsBtn = new Button("Products");
        Button categoriesBtn = new Button("Categories");
        Button ordersBtn = new Button("Orders");
        Button salesBtn = new Button("View Sales");
        Button logoutBtn = new Button("Logout");
        nav.add(productsBtn);
        nav.add(categoriesBtn);
        nav.add(ordersBtn);
        nav.add(salesBtn);
        nav.add(logoutBtn);
        add(nav, BorderLayout.WEST);

        cards.add(buildProductsPanel(), "products");
        cards.add(buildCategoriesPanel(), "categories");
        cards.add(buildOrdersPanel(), "orders");
        cards.add(buildSalesPanel(), "sales");
        add(cards, BorderLayout.CENTER);

        productsBtn.addActionListener(e -> { refreshProducts(); refreshCategoryChoice(); cardLayout.show(cards, "products"); });
        categoriesBtn.addActionListener(e -> { refreshCategories(); cardLayout.show(cards, "categories"); });
        ordersBtn.addActionListener(e -> { refreshOrders(); cardLayout.show(cards, "orders"); });
        salesBtn.addActionListener(e -> { refreshSales(); cardLayout.show(cards, "sales"); });
        logoutBtn.addActionListener(e -> {
            dispose();
            new MainWindow().setVisible(true);
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) { dispose(); }
        });

        refreshProducts();
        refreshCategoryChoice();
        cardLayout.show(cards, "products");
    }

    // ================= PRODUCTS =================

    private Panel buildProductsPanel() {
        Panel panel = new Panel(new BorderLayout(8, 8));
        panel.add(new Label("Products", Label.CENTER), BorderLayout.NORTH);
        panel.add(productList, BorderLayout.CENTER);

        Panel form = new Panel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int y = 0;
        gbc.gridx = 0; gbc.gridy = y; form.add(new Label("Product ID:"), gbc);
        gbc.gridx = 1; prodIdField.setEditable(false); form.add(prodIdField, gbc);

        y++;
        gbc.gridx = 0; gbc.gridy = y; form.add(new Label("Name:"), gbc);
        gbc.gridx = 1; form.add(prodNameField, gbc);

        y++;
        gbc.gridx = 0; gbc.gridy = y; form.add(new Label("Category:"), gbc);
        gbc.gridx = 1; form.add(prodCategoryChoice, gbc);

        y++;
        gbc.gridx = 0; gbc.gridy = y; form.add(new Label("Price:"), gbc);
        gbc.gridx = 1; form.add(prodPriceField, gbc);

        y++;
        gbc.gridx = 0; gbc.gridy = y; form.add(new Label("Stock:"), gbc);
        gbc.gridx = 1; form.add(prodStockField, gbc);

        y++;
        gbc.gridx = 0; gbc.gridy = y; form.add(new Label("Description:"), gbc);
        gbc.gridx = 1; form.add(prodDescField, gbc);

        y++;
        Panel btnPanel = new Panel(new FlowLayout());
        Button addBtn = new Button("Add");
        Button updateBtn = new Button("Update");
        Button deleteBtn = new Button("Delete");
        Button clearBtn = new Button("Clear");
        Button refreshBtn = new Button("Refresh");
        btnPanel.add(addBtn);
        btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(clearBtn);
        btnPanel.add(refreshBtn);
        gbc.gridx = 0; gbc.gridy = y; gbc.gridwidth = 2;
        form.add(btnPanel, gbc);

        y++;
        productStatus.setForeground(Color.BLUE);
        gbc.gridy = y;
        form.add(productStatus, gbc);

        panel.add(form, BorderLayout.SOUTH);

        productList.addItemListener(e -> loadSelectedProductIntoForm());
        addBtn.addActionListener(e -> addProduct());
        updateBtn.addActionListener(e -> updateProduct());
        deleteBtn.addActionListener(e -> deleteProduct());
        clearBtn.addActionListener(e -> clearProductForm());
        refreshBtn.addActionListener(e -> { refreshProducts(); refreshCategoryChoice(); });

        return panel;
    }

    private void refreshCategoryChoice() {
        prodCategoryChoice.removeAll();
        prodCategoryChoice.add("-- none --");
        String query = "SELECT category_id, category_name FROM categories";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                prodCategoryChoice.add(rs.getInt("category_id") + " - " + rs.getString("category_name"));
            }
        } catch (SQLException e) {
            productStatus.setText("Error loading categories: " + e.getMessage());
        }
    }

    private void refreshProducts() {
        productList.removeAll();
        String query = "SELECT p.product_id, p.product_name, c.category_name, p.price, p.stock " +
                        "FROM products p LEFT JOIN categories c ON p.category_id = c.category_id " +
                        "ORDER BY p.product_id";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                String row = String.format("#%d | %-20s | %-12s | $%.2f | stock:%d",
                        rs.getInt("product_id"), rs.getString("product_name"),
                        rs.getString("category_name") == null ? "-" : rs.getString("category_name"),
                        rs.getDouble("price"), rs.getInt("stock"));
                productList.add(row);
            }
        } catch (SQLException e) {
            productStatus.setText("Error loading products: " + e.getMessage());
        }
    }

    private void loadSelectedProductIntoForm() {
        String selected = productList.getSelectedItem();
        if (selected == null) return;
        int id = Integer.parseInt(selected.substring(1, selected.indexOf(" |")));
        String query = "SELECT * FROM products WHERE product_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                prodIdField.setText(String.valueOf(id));
                prodNameField.setText(rs.getString("product_name"));
                prodPriceField.setText(String.valueOf(rs.getDouble("price")));
                prodStockField.setText(String.valueOf(rs.getInt("stock")));
                prodDescField.setText(rs.getString("description") == null ? "" : rs.getString("description"));

                Integer catId = (Integer) rs.getObject("category_id");
                if (catId == null) {
                    prodCategoryChoice.select("-- none --");
                } else {
                    for (int i = 0; i < prodCategoryChoice.getItemCount(); i++) {
                        if (prodCategoryChoice.getItem(i).startsWith(catId + " - ")) {
                            prodCategoryChoice.select(i);
                            break;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            productStatus.setText("Error loading product: " + e.getMessage());
        }
    }

    private void clearProductForm() {
        prodIdField.setText("");
        prodNameField.setText("");
        prodPriceField.setText("");
        prodStockField.setText("");
        prodDescField.setText("");
        prodCategoryChoice.select(0);
        productList.deselect(productList.getSelectedIndex());
    }

    private Integer selectedCategoryId() {
        String sel = prodCategoryChoice.getSelectedItem();
        if (sel == null || sel.equals("-- none --")) return null;
        return Integer.parseInt(sel.substring(0, sel.indexOf(" - ")));
    }

    private void addProduct() {
        try {
            String name = prodNameField.getText().trim();
            double price = Double.parseDouble(prodPriceField.getText().trim());
            int stock = Integer.parseInt(prodStockField.getText().trim());
            String desc = prodDescField.getText().trim();
            Integer catId = selectedCategoryId();

            if (name.isEmpty()) {
                productStatus.setText("Product name is required.");
                return;
            }

            String query = "INSERT INTO products (product_name, category_id, price, stock, description) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
                ps.setString(1, name);
                if (catId == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, catId);
                ps.setDouble(3, price);
                ps.setInt(4, stock);
                ps.setString(5, desc);
                ps.executeUpdate();
            }
            productStatus.setText("Product added.");
            clearProductForm();
            refreshProducts();
        } catch (NumberFormatException ex) {
            productStatus.setText("Price and Stock must be numbers.");
        } catch (SQLException e) {
            productStatus.setText("Error: " + e.getMessage());
        }
    }

    private void updateProduct() {
        if (prodIdField.getText().isEmpty()) {
            productStatus.setText("Select a product from the list first.");
            return;
        }
        try {
            int id = Integer.parseInt(prodIdField.getText().trim());
            String name = prodNameField.getText().trim();
            double price = Double.parseDouble(prodPriceField.getText().trim());
            int stock = Integer.parseInt(prodStockField.getText().trim());
            String desc = prodDescField.getText().trim();
            Integer catId = selectedCategoryId();

            String query = "UPDATE products SET product_name=?, category_id=?, price=?, stock=?, description=? WHERE product_id=?";
            try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
                ps.setString(1, name);
                if (catId == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, catId);
                ps.setDouble(3, price);
                ps.setInt(4, stock);
                ps.setString(5, desc);
                ps.setInt(6, id);
                int rows = ps.executeUpdate();
                productStatus.setText(rows > 0 ? "Product updated." : "Product not found.");
            }
            clearProductForm();
            refreshProducts();
        } catch (NumberFormatException ex) {
            productStatus.setText("Price and Stock must be numbers.");
        } catch (SQLException e) {
            productStatus.setText("Error: " + e.getMessage());
        }
    }

    private void deleteProduct() {
        if (prodIdField.getText().isEmpty()) {
            productStatus.setText("Select a product from the list first.");
            return;
        }
        int id = Integer.parseInt(prodIdField.getText().trim());
        String query = "DELETE FROM products WHERE product_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            productStatus.setText(rows > 0 ? "Product deleted." : "Product not found.");
            clearProductForm();
            refreshProducts();
        } catch (SQLException e) {
            productStatus.setText("Cannot delete (may be referenced in cart/orders): " + e.getMessage());
        }
    }

    // ================= CATEGORIES =================

    private Panel buildCategoriesPanel() {
        Panel panel = new Panel(new BorderLayout(8, 8));
        panel.add(new Label("Categories", Label.CENTER), BorderLayout.NORTH);
        panel.add(categoryList, BorderLayout.CENTER);

        Panel form = new Panel(new FlowLayout());
        form.add(new Label("Category Name:"));
        form.add(categoryNameField);
        Button addBtn = new Button("Add");
        Button deleteBtn = new Button("Delete Selected");
        Button refreshBtn = new Button("Refresh");
        form.add(addBtn);
        form.add(deleteBtn);
        form.add(refreshBtn);

        Panel south = new Panel(new BorderLayout());
        south.add(form, BorderLayout.CENTER);
        categoryStatus.setForeground(Color.BLUE);
        south.add(categoryStatus, BorderLayout.SOUTH);
        panel.add(south, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> addCategory());
        deleteBtn.addActionListener(e -> deleteCategory());
        refreshBtn.addActionListener(e -> refreshCategories());

        return panel;
    }

    private void refreshCategories() {
        categoryList.removeAll();
        String query = "SELECT * FROM categories ORDER BY category_id";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                categoryList.add(rs.getInt("category_id") + " - " + rs.getString("category_name"));
            }
        } catch (SQLException e) {
            categoryStatus.setText("Error: " + e.getMessage());
        }
    }

    private void addCategory() {
        String name = categoryNameField.getText().trim();
        if (name.isEmpty()) {
            categoryStatus.setText("Enter a category name.");
            return;
        }
        String query = "INSERT INTO categories (category_name) VALUES (?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setString(1, name);
            ps.executeUpdate();
            categoryStatus.setText("Category added.");
            categoryNameField.setText("");
            refreshCategories();
        } catch (SQLException e) {
            categoryStatus.setText("Error: " + e.getMessage());
        }
    }

    private void deleteCategory() {
        String selected = categoryList.getSelectedItem();
        if (selected == null) {
            categoryStatus.setText("Select a category first.");
            return;
        }
        int id = Integer.parseInt(selected.substring(0, selected.indexOf(" - ")));
        String query = "DELETE FROM categories WHERE category_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setInt(1, id);
            ps.executeUpdate();
            categoryStatus.setText("Category deleted.");
            refreshCategories();
        } catch (SQLException e) {
            categoryStatus.setText("Cannot delete (in use by products): " + e.getMessage());
        }
    }

    // ================= ORDERS =================

    private Panel buildOrdersPanel() {
        Panel panel = new Panel(new BorderLayout(8, 8));
        panel.add(new Label("All Orders", Label.CENTER), BorderLayout.NORTH);
        panel.add(orderList, BorderLayout.CENTER);

        Panel form = new Panel(new FlowLayout());
        form.add(new Label("Order ID:"));
        orderIdField.setEditable(false);
        form.add(orderIdField);
        form.add(new Label("New Status:"));
        statusChoice.add("PLACED");
        statusChoice.add("SHIPPED");
        statusChoice.add("DELIVERED");
        statusChoice.add("CANCELLED");
        form.add(statusChoice);
        Button updateBtn = new Button("Update Status");
        Button refreshBtn = new Button("Refresh");
        form.add(updateBtn);
        form.add(refreshBtn);

        Panel south = new Panel(new BorderLayout());
        south.add(form, BorderLayout.CENTER);
        orderStatus.setForeground(Color.BLUE);
        south.add(orderStatus, BorderLayout.SOUTH);
        panel.add(south, BorderLayout.SOUTH);

        orderList.addItemListener(e -> {
            String selected = orderList.getSelectedItem();
            if (selected != null) {
                orderIdField.setText(selected.substring(1, selected.indexOf(" |")));
            }
        });
        updateBtn.addActionListener(e -> updateOrderStatus());
        refreshBtn.addActionListener(e -> refreshOrders());

        return panel;
    }

    private void refreshOrders() {
        orderList.removeAll();
        String query = "SELECT o.order_id, u.name, o.order_date, o.total_amount, o.status " +
                        "FROM orders o JOIN users u ON o.user_id = u.user_id ORDER BY o.order_date DESC";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                String row = String.format("#%d | %-15s | %s | $%.2f | %s",
                        rs.getInt("order_id"), rs.getString("name"),
                        rs.getTimestamp("order_date"), rs.getDouble("total_amount"), rs.getString("status"));
                orderList.add(row);
            }
        } catch (SQLException e) {
            orderStatus.setText("Error: " + e.getMessage());
        }
    }

    private void updateOrderStatus() {
        if (orderIdField.getText().isEmpty()) {
            orderStatus.setText("Select an order first.");
            return;
        }
        int id = Integer.parseInt(orderIdField.getText());
        String status = statusChoice.getSelectedItem();
        String query = "UPDATE orders SET status = ? WHERE order_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            int rows = ps.executeUpdate();
            orderStatus.setText(rows > 0 ? "Order status updated." : "Order not found.");
            refreshOrders();
        } catch (SQLException e) {
            orderStatus.setText("Error: " + e.getMessage());
        }
    }

    // ================= SALES =================

    private Panel buildSalesPanel() {
        Panel panel = new Panel(new BorderLayout(8, 8));
        panel.add(new Label("Sales Report", Label.CENTER), BorderLayout.NORTH);
        salesArea.setEditable(false);
        panel.add(salesArea, BorderLayout.CENTER);
        Button refreshBtn = new Button("Refresh");
        refreshBtn.addActionListener(e -> refreshSales());
        panel.add(refreshBtn, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshSales() {
        StringBuilder sb = new StringBuilder();
        String totalQuery = "SELECT COUNT(*) AS total_orders, COALESCE(SUM(total_amount),0) AS total_sales " +
                             "FROM orders WHERE status != 'CANCELLED'";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(totalQuery)) {
            if (rs.next()) {
                sb.append("=== Sales Summary ===\n");
                sb.append("Total Orders: ").append(rs.getInt("total_orders")).append("\n");
                sb.append(String.format("Total Sales Revenue: $%.2f%n%n", rs.getDouble("total_sales")));
            }
        } catch (SQLException e) {
            sb.append("Error fetching summary: ").append(e.getMessage()).append("\n");
        }

        sb.append("=== Sales By Product ===\n");
        sb.append(String.format("%-25s %-12s %-10s%n", "Product", "Units Sold", "Revenue"));
        String query = "SELECT p.product_name, SUM(oi.quantity) AS units_sold, SUM(oi.quantity * oi.price) AS revenue " +
                        "FROM order_items oi JOIN products p ON oi.product_id = p.product_id " +
                        "GROUP BY p.product_id ORDER BY revenue DESC";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                sb.append(String.format("%-25s %-12d $%-10.2f%n",
                        rs.getString("product_name"), rs.getInt("units_sold"), rs.getDouble("revenue")));
            }
        } catch (SQLException e) {
            sb.append("Error fetching product sales: ").append(e.getMessage()).append("\n");
        }

        salesArea.setText(sb.toString());
    }
}
