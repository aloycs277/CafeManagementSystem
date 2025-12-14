package app.ui;

import app.db.DBConnection;
import app.ui.Utils;
import java.awt.Color;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.event.*;
import java.sql.*;

public class InventoryManagement extends JFrame {
    private JTextField txtItem, txtQty;
    private JButton btnAdd, btnUpdate, btnDelete, btnRefresh, btnBack;
    private JTable table;
    private DefaultTableModel model;
    private int selectedId = -1;

    public InventoryManagement() {
        setTitle("Inventory Management");
        setSize(600, 450);
        setLayout(null);
        setLocationRelativeTo(null);
         getContentPane().setBackground(new Color(255, 245, 238));
        

        // Labels and TextFields
        JLabel lblItem = new JLabel("Item:");
        lblItem.setBounds(20, 20, 60, 25);
        add(lblItem);

        txtItem = new JTextField();
        txtItem.setBounds(80, 20, 200, 25);
        add(txtItem);

        JLabel lblQty = new JLabel("Qty:");
        lblQty.setBounds(300, 20, 40, 25);
        add(lblQty);

        txtQty = new JTextField();
        txtQty.setBounds(350, 20, 80, 25);
        add(txtQty);

        // Buttons
        btnAdd = new JButton("Add");
        btnAdd.setBounds(20, 60, 90, 30);
        add(btnAdd);

        btnUpdate = new JButton("Update");
        btnUpdate.setBounds(120, 60, 90, 30);
        add(btnUpdate);

        btnDelete = new JButton("Delete");
        btnDelete.setBounds(220, 60, 90, 30);
        add(btnDelete);

        btnRefresh = new JButton("Refresh");
        btnRefresh.setBounds(320, 60, 90, 30);
        add(btnRefresh);

        btnBack = new JButton("Back");
        btnBack.setBounds(420, 60, 90, 30);
        add(btnBack);

        // Table
        model = new DefaultTableModel(new String[]{"ID", "Item", "Qty"}, 0);
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        sp.setBounds(20, 110, 540, 280);
        add(sp);

        loadInventory();

        // Button Actions
        btnAdd.addActionListener(e -> addInventory());
        btnUpdate.addActionListener(e -> updateInventory());
        btnDelete.addActionListener(e -> deleteInventory());
        btnRefresh.addActionListener(e -> loadInventory());
        btnBack.addActionListener(e -> this.dispose());

        // Table row click
        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int r = table.getSelectedRow();
                if (r >= 0) {
                    selectedId = Integer.parseInt(model.getValueAt(r, 0).toString());
                    txtItem.setText(model.getValueAt(r, 1).toString());
                    txtQty.setText(model.getValueAt(r, 2).toString());
                }
            }
        });
    }

    // ---------------------- Duplicate Check -------------------------

    private boolean itemExists(String item) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(
                     "SELECT COUNT(*) FROM inventory WHERE LOWER(item_name)=LOWER(?)")) {

            pst.setString(1, item);
            ResultSet rs = pst.executeQuery();

            if (rs.next()) return rs.getInt(1) > 0;

        } catch (Exception e) {
            Utils.showError("Error checking duplicates", e);
        }
        return false;
    }

    // ---------------------- Database Operations ------------------------

    private void loadInventory() {
        model.setRowCount(0);
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM inventory")) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("item_name"),
                    rs.getInt("quantity")
                });
            }
        } catch (Exception e) {
            Utils.showError("Could not load inventory", e);
        }
    }

    private void addInventory() {
        String item = txtItem.getText().trim();
        int qty = (int) Utils.parseDouble(txtQty.getText().trim());

        if (item.isEmpty()) {
            Utils.showInfo("Enter item name");
            return;
        }

        // Duplicate name check
        if (itemExists(item)) {
            Utils.showInfo("This item already exists!");
            return;
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(
                     "INSERT INTO inventory (item_name, quantity) VALUES (?, ?)")) {

            pst.setString(1, item);
            pst.setInt(2, qty);
            pst.executeUpdate();

            Utils.showInfo("Inventory item added successfully!");
            clearFields();
            loadInventory();
        } catch (Exception e) {
            Utils.showError("Add failed", e);
        }
    }

    private void updateInventory() {
        if (selectedId == -1) {
            Utils.showInfo("Select an inventory item first");
            return;
        }

        String item = txtItem.getText().trim();
        int qty = (int) Utils.parseDouble(txtQty.getText().trim());

        // Duplicate name check (except itself)
        if (itemExists(item)) {
            int row = table.getSelectedRow();
            String oldName = model.getValueAt(row, 1).toString();

            if (!oldName.equalsIgnoreCase(item)) {
                Utils.showInfo("Another item with this name already exists!");
                return;
            }
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(
                     "UPDATE inventory SET item_name=?, quantity=? WHERE id=?")) {

            pst.setString(1, item);
            pst.setInt(2, qty);
            pst.setInt(3, selectedId);
            pst.executeUpdate();

            Utils.showInfo("Inventory item updated successfully!");
            clearFields();
            loadInventory();
        } catch (Exception e) {
            Utils.showError("Update failed", e);
        }
    }

    private void deleteInventory() {
        if (selectedId == -1) {
            Utils.showInfo("Select an inventory item first");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this, "Are you sure you want to delete this item?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);

        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection conn = DBConnection.getConnection()) {

            // Delete record
            PreparedStatement pst = conn.prepareStatement(
                    "DELETE FROM inventory WHERE id=?");
            pst.setInt(1, selectedId);
            pst.executeUpdate();
            pst.close();

            // Reset AUTO_INCREMENT (important)
            PreparedStatement pst2 = conn.prepareStatement(
                    "ALTER TABLE inventory AUTO_INCREMENT = 1");
            pst2.execute();
            pst2.close();

            Utils.showInfo("Inventory item deleted successfully!");
            clearFields();
            loadInventory();

        } catch (Exception e) {
            Utils.showError("Delete failed", e);
        }
    }

    // ---------------------- Helper Methods ------------------------

    private void clearFields() {
        txtItem.setText("");
        txtQty.setText("");
        selectedId = -1;
    }

    // Reduce stock when placing order
    public static void reduceInventoryByItemName(String name, int qtyToReduce) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(
                     "UPDATE inventory SET quantity = quantity - ? WHERE item_name = ?")) {

            pst.setInt(1, qtyToReduce);
            pst.setString(2, name);
            pst.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
