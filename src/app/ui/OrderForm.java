package app.ui;

import app.db.DBConnection;
import java.awt.Color;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.print.PrinterException;
import java.sql.*;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

public class OrderForm extends JFrame {
    JComboBox<String> cmbMenu;
    JTextField txtQty;
    JButton btnAddItem, btnPlaceOrder, btnPrint, btnClear, btnDeleteItem;
    JTable table;
    DefaultTableModel model;
    ArrayList<Integer> menuIds = new ArrayList<>();
    JTextArea txtReceipt;

    public OrderForm() {
        setTitle("Take Order");
        setSize(800, 600);
        setLayout(null);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(255, 245, 238));
        

        // --- Labels and Input Fields ---
        JLabel lblMenu = new JLabel("Menu:");
        lblMenu.setBounds(20, 20, 50, 25);
        add(lblMenu);

        cmbMenu = new JComboBox<>();
        cmbMenu.setBounds(80, 20, 300, 25);
        add(cmbMenu);

        JLabel lblQty = new JLabel("Qty:");
        lblQty.setBounds(400, 20, 30, 25);
        add(lblQty);

        txtQty = new JTextField("1");
        txtQty.setBounds(440, 20, 60, 25);
        add(txtQty);

        btnAddItem = new JButton("Add Item");
        btnAddItem.setBounds(520, 20, 120, 25);
        add(btnAddItem);

        // --- Order Table ---
        model = new DefaultTableModel(new String[]{"MenuID","Item","Price","Qty","Subtotal"},0);
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        sp.setBounds(20, 60, 620, 300);
        add(sp);

        // --- Buttons ---
        btnPlaceOrder = new JButton("Place Order");
        btnPlaceOrder.setBounds(20, 380, 120, 35);
        add(btnPlaceOrder);

        btnPrint = new JButton("Print Receipt");
        btnPrint.setBounds(160, 380, 140, 35);
        add(btnPrint);

        btnClear = new JButton("Clear All");
        btnClear.setBounds(320, 380, 100, 35);
        add(btnClear);

        // ⭐ NEW DELETE ITEM BUTTON ⭐
        btnDeleteItem = new JButton("Delete Item");
        btnDeleteItem.setBounds(440, 380, 120, 35);
        add(btnDeleteItem);

        // --- Receipt Area ---
        txtReceipt = new JTextArea();
        JScrollPane receiptSp = new JScrollPane(txtReceipt);
        receiptSp.setBounds(660, 20, 300, 500);
        add(receiptSp);

        // --- Load menu items ---
        loadMenuItems();

        // --- Button actions ---
        btnAddItem.addActionListener(e -> addItemToOrder());
        btnPlaceOrder.addActionListener(e -> placeOrder());
        btnPrint.addActionListener(e -> {
            try { txtReceipt.print(); }
            catch (PrinterException ex) {
                Logger.getLogger(OrderForm.class.getName()).log(Level.SEVERE, null, ex);
            }
        });
        btnClear.addActionListener(e -> { 
            model.setRowCount(0); 
            txtReceipt.setText(""); 
        });

        // ⭐ DELETE ONE ITEM ACTION ⭐
        btnDeleteItem.addActionListener(e -> deleteSelectedItem());
    }

    // --- Load menu items ---
    private void loadMenuItems() {
        cmbMenu.removeAllItems();
        menuIds.clear();
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM menu")) {

            while (rs.next()) {
                menuIds.add(rs.getInt("id"));
                cmbMenu.addItem(rs.getString("item_name") + " - " + rs.getDouble("price"));
            }

        } catch (Exception e) {
            Utils.showError("Could not load menu", e);
        }
    }

    // --- Add item to table ---
    private void addItemToOrder() {
        int idx = cmbMenu.getSelectedIndex();
        if (idx < 0) {
            Utils.showInfo("Select an item");
            return;
        }

        int menuId = menuIds.get(idx);
        String[] parts = cmbMenu.getItemAt(idx).split(" - ");
        String name = parts[0];
        double price = Double.parseDouble(parts[1]);
        int qty = (int) Utils.parseDouble(txtQty.getText().trim());
        double sub = price * qty;

        model.addRow(new Object[]{menuId, name, price, qty, sub});
        updateReceiptText();
    }

    // ⭐ DELETE SELECTED ITEM ⭐
    private void deleteSelectedItem() {
        int row = table.getSelectedRow();

        if (row == -1) {
            Utils.showInfo("Select a row first!");
            return;
        }

        model.removeRow(row);
        updateReceiptText();
    }

    // --- Update receipt ---
    private void updateReceiptText() {
        double total = 0;
        StringBuilder sb = new StringBuilder();

        sb.append("       Cafe Receipt\n");
        sb.append("=================================\n");

        for (int i = 0; i < model.getRowCount(); i++) {
            String name = model.getValueAt(i,1).toString();
            int qty = Integer.parseInt(model.getValueAt(i,3).toString());
            double sub = Double.parseDouble(model.getValueAt(i,4).toString());

            sb.append(String.format("%-20s %2d  %.2f\n", name, qty, sub));
            total += sub;
        }

        sb.append("=================================\n");
        sb.append(String.format("Total: %.2f\n", total));

        txtReceipt.setText(sb.toString());
    }

    // --- Place Order (same as before) ---
    // (NO CHANGES HERE)
    private void placeOrder() {
        if (model.getRowCount() == 0) {
            Utils.showInfo("No items in order");
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            // Check inventory
            for (int i = 0; i < model.getRowCount(); i++) {
                String itemName = model.getValueAt(i,1).toString();
                int qty = Integer.parseInt(model.getValueAt(i,3).toString());

                PreparedStatement pstInv = conn.prepareStatement(
                        "SELECT quantity FROM inventory WHERE item_name=?");
                pstInv.setString(1, itemName);
                ResultSet rs = pstInv.executeQuery();

                if (rs.next()) {
                    int stock = rs.getInt("quantity");
                    if (qty > stock) {
                        Utils.showInfo("Not enough stock for: " + itemName);
                        conn.rollback();
                        return;
                    }
                } else {
                    Utils.showInfo("Item not found in inventory: " + itemName);
                    conn.rollback();
                    return;
                }
            }

            // Insert order
            double total = 0;
            for (int i = 0; i < model.getRowCount(); i++) {
                total += Double.parseDouble(model.getValueAt(i,4).toString());
            }

            PreparedStatement pstOrder = conn.prepareStatement(
                    "INSERT INTO orders(total) VALUES(?)", Statement.RETURN_GENERATED_KEYS);
            pstOrder.setDouble(1, total);
            pstOrder.executeUpdate();

            ResultSet keys = pstOrder.getGeneratedKeys();
            keys.next();
            int orderId = keys.getInt(1);

            PreparedStatement pstDetail = conn.prepareStatement(
                    "INSERT INTO order_details(order_id, item_id, quantity) VALUES(?, ?, ?)");
            PreparedStatement pstUpdateInv = conn.prepareStatement(
                    "UPDATE inventory SET quantity = quantity - ? WHERE item_name=?");

            for (int i = 0; i < model.getRowCount(); i++) {
                int menuId = Integer.parseInt(model.getValueAt(i,0).toString());
                String itemName = model.getValueAt(i,1).toString();
                int qty = Integer.parseInt(model.getValueAt(i,3).toString());

                pstDetail.setInt(1, orderId);
                pstDetail.setInt(2, menuId);
                pstDetail.setInt(3, qty);
                pstDetail.addBatch();

                pstUpdateInv.setInt(1, qty);
                pstUpdateInv.setString(2, itemName);
                pstUpdateInv.addBatch();
            }

            pstDetail.executeBatch();
            pstUpdateInv.executeBatch();

            conn.commit();

            Utils.showInfo("Order placed successfully! Order ID: " + orderId);
            model.setRowCount(0);
            txtReceipt.setText("");

        } catch (Exception e) {
            e.printStackTrace();
            Utils.showError("Error placing order", e);
        }
    }
}
