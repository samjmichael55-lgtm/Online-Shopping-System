package com.shopping.gui;

import com.shopping.DBConnection;

import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class CustomerWindow extends Frame {

    private final int userId;
    private final String userName;

    private final CardLayout cardLayout = new CardLayout();
    private final Panel cards = new Panel(cardLayout);

    // Browse panel
    private final java.awt.List browseList = new java.awt.List(14);
    private final TextField qtyField = new TextField(5);
    private final Label browseStatus = new Label(" ");

    // Cart panel
    private final java.awt.List cartList = new java.awt.List(14);
    private final Label cartTotalLabel = new Label(" ");
    private final Label cartStatus = new Label(" ");

    // Orders panel
    private final TextArea ordersArea = new TextArea(20, 60);

    public CustomerWindow(int userId, String userName) {
        super("Customer - " + userName);
        this.userId = userId;
        this.userName = userName;

        setLayout(new BorderLayout());
        setSize(820, 560);
        setLocationRelativeTo(null);

        Panel nav = new Panel(new GridLayout(5, 1, 5, 5));
        Button browseBtn = new Button("Browse Products");
        Button cartBtn = new Button("My Cart");
        Button ordersBtn = new Button("My Orders");
        Button logoutBtn = new Button("Logout");
        nav.add(new Label("Hi, " + userName, Label.CENTER));
        nav.add(browseBtn);
        nav.add(cartBtn);
        nav.add(ordersBtn);
        nav.add(logoutBtn);
        add(nav, BorderLayout.WEST);

        cards.add(buildBrowsePanel(), "browse");
        cards.add(buildCartPanel(), "cart");
        cards.add(buildOrdersPanel(), "orders");
        add(cards, BorderLayout.CENTER);

        browseBtn.addActionListener(e -> { refreshBrowse(); cardLayout.show(cards, "browse"); });
        cartBtn.addActionListener(e -> { refreshCart(); cardLayout.show(cards, "cart"); });
        ordersBtn.addActionListener(e -> { refreshOrders(); cardLayout.show(cards, "orders"); });
        logoutBtn.addActionListener(e -> {
            dispose();
            new MainWindow().setVisible(true);
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) { dispose(); }
        });

        refreshBrowse();
        cardLayout.show(cards, "browse");
    }

    // ================= BROWSE =================

    private Panel buildBrowsePanel() {
        Panel panel = new Panel(new BorderLayout(8, 8));
        panel.add(new Label("Available Products", Label.CENTER), BorderLayout.NORTH);
        panel.add(browseList, BorderLayout.CENTER);

        Panel form = new Panel(new FlowLayout());
        form.add(new Label("Quantity:"));
        qtyField.setText("1");
        form.add(qtyField);
        Button addToCartBtn = new Button("Add to Cart");
        Button refreshBtn = new Button("Refresh");
        form.add(addToCartBtn);
        form.add(refreshBtn);

        Panel south = new Panel(new BorderLayout());
        south.add(form, BorderLayout.CENTER);
        browseStatus.setForeground(Color.BLUE);
        south.add(browseStatus, BorderLayout.SOUTH);
        panel.add(south, BorderLayout.SOUTH);

        addToCartBtn.addActionListener(e -> addToCart());
        refreshBtn.addActionListener(e -> refreshBrowse());

        return panel;
    }

    private void refreshBrowse() {
        browseList.removeAll();
        String query = "SELECT p.product_id, p.product_name, c.category_name, p.price, p.stock " +
                        "FROM products p LEFT JOIN categories c ON p.category_id = c.category_id " +
                        "WHERE p.stock > 0 ORDER BY p.product_id";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                String row = String.format("#%d | %-20s | %-12s | $%.2f | stock:%d",
                        rs.getInt("product_id"), rs.getString("product_name"),
                        rs.getString("category_name") == null ? "-" : rs.getString("category_name"),
                        rs.getDouble("price"), rs.getInt("stock"));
                browseList.add(row);
            }
        } catch (SQLException e) {
            browseStatus.setText("Error: " + e.getMessage());
        }
    }

    private void addToCart() {
        String selected = browseList.getSelectedItem();
        if (selected == null) {
            browseStatus.setText("Select a product first.");
            return;
        }
        int productId = Integer.parseInt(selected.substring(1, selected.indexOf(" |")));

        int qty;
        try {
            qty = Integer.parseInt(qtyField.getText().trim());
            if (qty <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            browseStatus.setText("Enter a valid quantity.");
            return;
        }

        String stockQuery = "SELECT stock FROM products WHERE product_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(stockQuery)) {
            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next() || rs.getInt("stock") < qty) {
                browseStatus.setText("Insufficient stock available.");
                return;
            }
        } catch (SQLException e) {
            browseStatus.setText("Error: " + e.getMessage());
            return;
        }

        String query = "INSERT INTO cart (user_id, product_id, quantity) VALUES (?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.setInt(3, qty);
            ps.executeUpdate();
            browseStatus.setText("Added to cart.");
        } catch (SQLException e) {
            browseStatus.setText("Error adding to cart: " + e.getMessage());
        }
    }

    // ================= CART =================

    private Panel buildCartPanel() {
        Panel panel = new Panel(new BorderLayout(8, 8));
        panel.add(new Label("My Cart", Label.CENTER), BorderLayout.NORTH);
        panel.add(cartList, BorderLayout.CENTER);

        Panel form = new Panel(new FlowLayout());
        Button removeBtn = new Button("Remove Selected");
        Button placeOrderBtn = new Button("Place Order");
        Button refreshBtn = new Button("Refresh");
        form.add(removeBtn);
        form.add(placeOrderBtn);
        form.add(refreshBtn);

        Panel south = new Panel(new BorderLayout());
        Panel labels = new Panel(new GridLayout(2, 1));
        cartTotalLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        cartStatus.setForeground(Color.BLUE);
        labels.add(cartTotalLabel);
        labels.add(cartStatus);
        south.add(labels, BorderLayout.NORTH);
        south.add(form, BorderLayout.SOUTH);
        panel.add(south, BorderLayout.SOUTH);

        removeBtn.addActionListener(e -> removeFromCart());
        placeOrderBtn.addActionListener(e -> placeOrder());
        refreshBtn.addActionListener(e -> refreshCart());

        return panel;
    }

    private void refreshCart() {
        cartList.removeAll();
        String query = "SELECT c.cart_id, p.product_name, p.price, c.quantity, (p.price * c.quantity) AS subtotal " +
                        "FROM cart c JOIN products p ON c.product_id = p.product_id WHERE c.user_id = ?";
        double total = 0;
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                double subtotal = rs.getDouble("subtotal");
                total += subtotal;
                String row = String.format("cart#%d | %-20s | $%.2f x %d = $%.2f",
                        rs.getInt("cart_id"), rs.getString("product_name"),
                        rs.getDouble("price"), rs.getInt("quantity"), subtotal);
                cartList.add(row);
            }
        } catch (SQLException e) {
            cartStatus.setText("Error: " + e.getMessage());
        }
        cartTotalLabel.setText(String.format("Cart Total: $%.2f", total));
    }

    private void removeFromCart() {
        String selected = cartList.getSelectedItem();
        if (selected == null) {
            cartStatus.setText("Select a cart item first.");
            return;
        }
        int cartId = Integer.parseInt(selected.substring(5, selected.indexOf(" |")));
        String query = "DELETE FROM cart WHERE cart_id = ? AND user_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setInt(1, cartId);
            ps.setInt(2, userId);
            ps.executeUpdate();
            cartStatus.setText("Removed from cart.");
            refreshCart();
        } catch (SQLException e) {
            cartStatus.setText("Error: " + e.getMessage());
        }
    }

    private void placeOrder() {
        Connection con = DBConnection.getConnection();
        String cartQuery = "SELECT c.product_id, p.product_name, p.price, c.quantity, p.stock " +
                            "FROM cart c JOIN products p ON c.product_id = p.product_id WHERE c.user_id = ?";
        try (PreparedStatement ps = con.prepareStatement(cartQuery)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();

            double total = 0;
            boolean hasItems = false;
            con.setAutoCommit(false);

            int orderId;
            String orderQuery = "INSERT INTO orders (user_id, total_amount, status) VALUES (?, 0, 'PLACED')";
            try (PreparedStatement ops = con.prepareStatement(orderQuery, Statement.RETURN_GENERATED_KEYS)) {
                ops.setInt(1, userId);
                ops.executeUpdate();
                ResultSet keys = ops.getGeneratedKeys();
                keys.next();
                orderId = keys.getInt(1);
            }

            while (rs.next()) {
                int productId = rs.getInt("product_id");
                double price = rs.getDouble("price");
                int qty = rs.getInt("quantity");
                int stock = rs.getInt("stock");

                if (stock < qty) {
                    cartStatus.setText("Skipped " + rs.getString("product_name") + " - insufficient stock.");
                    continue;
                }
                hasItems = true;
                total += price * qty;

                try (PreparedStatement ips = con.prepareStatement(
                        "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)")) {
                    ips.setInt(1, orderId);
                    ips.setInt(2, productId);
                    ips.setInt(3, qty);
                    ips.setDouble(4, price);
                    ips.executeUpdate();
                }
                try (PreparedStatement sps = con.prepareStatement("UPDATE products SET stock = ? WHERE product_id = ?")) {
                    sps.setInt(1, stock - qty);
                    sps.setInt(2, productId);
                    sps.executeUpdate();
                }
            }

            if (!hasItems) {
                con.rollback();
                con.setAutoCommit(true);
                cartStatus.setText("Cart is empty or all items are out of stock.");
                return;
            }

            try (PreparedStatement tps = con.prepareStatement("UPDATE orders SET total_amount = ? WHERE order_id = ?")) {
                tps.setDouble(1, total);
                tps.setInt(2, orderId);
                tps.executeUpdate();
            }
            try (PreparedStatement cps = con.prepareStatement("DELETE FROM cart WHERE user_id = ?")) {
                cps.setInt(1, userId);
                cps.executeUpdate();
            }

            con.commit();
            con.setAutoCommit(true);
            cartStatus.setText(String.format("Order #%d placed! Total: $%.2f", orderId, total));
            refreshCart();
        } catch (SQLException e) {
            try { con.rollback(); con.setAutoCommit(true); } catch (SQLException ex) { /* ignore */ }
            cartStatus.setText("Error placing order: " + e.getMessage());
        }
    }

    // ================= ORDERS =================

    private Panel buildOrdersPanel() {
        Panel panel = new Panel(new BorderLayout(8, 8));
        panel.add(new Label("My Orders", Label.CENTER), BorderLayout.NORTH);
        ordersArea.setEditable(false);
        panel.add(ordersArea, BorderLayout.CENTER);
        Button refreshBtn = new Button("Refresh");
        refreshBtn.addActionListener(e -> refreshOrders());
        panel.add(refreshBtn, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshOrders() {
        StringBuilder sb = new StringBuilder();
        String query = "SELECT order_id, order_date, total_amount, status FROM orders WHERE user_id = ? ORDER BY order_date DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int orderId = rs.getInt("order_id");
                sb.append(String.format("Order #%d | Date: %s | Total: $%.2f | Status: %s%n",
                        orderId, rs.getTimestamp("order_date"), rs.getDouble("total_amount"), rs.getString("status")));
                appendOrderItems(sb, orderId);
                sb.append("\n");
            }
        } catch (SQLException e) {
            sb.append("Error fetching orders: ").append(e.getMessage());
        }
        ordersArea.setText(sb.toString());
    }

    private void appendOrderItems(StringBuilder sb, int orderId) {
        String query = "SELECT p.product_name, oi.quantity, oi.price FROM order_items oi " +
                        "JOIN products p ON oi.product_id = p.product_id WHERE oi.order_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(query)) {
            ps.setInt(1, orderId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                sb.append(String.format("    - %s x%d @ $%.2f%n",
                        rs.getString("product_name"), rs.getInt("quantity"), rs.getDouble("price")));
            }
        } catch (SQLException e) {
            sb.append("    Error loading items: ").append(e.getMessage()).append("\n");
        }
    }
}
