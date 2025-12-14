package app.ui;

import app.db.DBConnection;
import java.awt.Color;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.event.*;
import java.sql.*;

public class MenuManagement extends JFrame {
    JTextField txtName, txtPrice;
    JButton btnAdd, btnUpdate, btnDelete, btnRefresh, btnBack;
    JTable table;
    DefaultTableModel model;
    int selectedId = -1;

    public MenuManagement() {
        setTitle("Menu Management");
        setSize(600, 400);
        setLayout(null);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(255, 245, 238));

        JLabel lblName = new JLabel("Item Name:");
        lblName.setBounds(20, 20, 80, 25);
        Color btnColor = new Color(111,55 , 55);
        add(lblName);

        txtName = new JTextField();
        txtName.setBounds(100, 20, 200, 25);
        add(txtName);

        JLabel lblPrice = new JLabel("Price:");
        lblPrice.setBounds(320, 20, 40, 25);
        add(lblPrice);

        txtPrice = new JTextField();
        txtPrice.setBounds(370, 20, 100, 25);
        add(txtPrice);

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

        model = new DefaultTableModel(new String[]{"ID", "Item", "Price"}, 0);
        table = new JTable(model);

        JScrollPane sp = new JScrollPane(table);
        sp.setBounds(20, 110, 540, 220);
        add(sp);

        loadMenu();

        btnAdd.addActionListener(e -> addMenu());
        btnUpdate.addActionListener(e -> updateMenu());
        btnDelete.addActionListener(e -> deleteMenu());
        btnRefresh.addActionListener(e -> loadMenu());
        btnBack.addActionListener(e -> this.dispose());

        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int r = table.getSelectedRow();
                if (r >= 0) {
                    selectedId = Integer.parseInt(model.getValueAt(r, 0).toString());
                    txtName.setText(model.getValueAt(r, 1).toString());
                    txtPrice.setText(model.getValueAt(r, 2).toString());
                }
            }
        });
    }

    // Check if item exists (Case-insensitive)
    private boolean itemExists(String name) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(
                     "SELECT COUNT(*) FROM menu WHERE LOWER(item_name) = LOWER(?)")) {

            pst.setString(1, name);
            ResultSet rs = pst.executeQuery();

            if (rs.next()) return rs.getInt(1) > 0;

        } catch (Exception e) {
            Utils.showError("Error checking duplicates", e);
        }
        return false;
    }

    private void loadMenu() {
        model.setRowCount(0);
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM menu")) {

            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("item_name"),
                        rs.getDouble("price")
                });
            }

        } catch (Exception e) {
            Utils.showError("Could not load menu", e);
        }
    }

    private void addMenu() {
        String name = txtName.getText().trim();
        double price = Utils.parseDouble(txtPrice.getText().trim());

        if (name.isEmpty()) {
            Utils.showInfo("Enter item name");
            return;
        }

        // Duplicate check
        if (itemExists(name)) {
            Utils.showInfo("Item already exists!");
            return;
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(
                     "INSERT INTO menu (item_name, price) VALUES (?, ?)")) {

            pst.setString(1, name);
            pst.setDouble(2, price);
            pst.executeUpdate();

            Utils.showInfo("Item added");
            loadMenu();

        } catch (Exception e) {
            Utils.showError("Add failed", e);
        }
    }

    private void updateMenu() {
        if (selectedId == -1) {
            Utils.showInfo("Select an item first");
            return;
        }

        String name = txtName.getText().trim();
        double price = Utils.parseDouble(txtPrice.getText().trim());

        // Duplicate check while updating
        if (itemExists(name)) {
            int row = table.getSelectedRow();
            String oldName = model.getValueAt(row, 1).toString();

            if (!oldName.equalsIgnoreCase(name)) {
                Utils.showInfo("Another item with this name already exists!");
                return;
            }
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(
                     "UPDATE menu SET item_name=?, price=? WHERE id=?")) {

            pst.setString(1, name);
            pst.setDouble(2, price);
            pst.setInt(3, selectedId);
            pst.executeUpdate();

            Utils.showInfo("Updated");
            loadMenu();

        } catch (Exception e) {
            Utils.showError("Update failed", e);
        }
    }

    private void deleteMenu() {
        if (selectedId == -1) {
            Utils.showInfo("Select an item first");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this, "Delete selected item?",
                "Confirm", JOptionPane.YES_NO_OPTION
        );

        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection conn = DBConnection.getConnection()) {

            // Delete item
            PreparedStatement pst = conn.prepareStatement(
                    "DELETE FROM menu WHERE id=?");
            pst.setInt(1, selectedId);
            pst.executeUpdate();
            pst.close();

            // Reset auto-increment
            PreparedStatement pst2 = conn.prepareStatement(
                    "ALTER TABLE menu AUTO_INCREMENT = 1");
            pst2.execute();
            pst2.close();

            Utils.showInfo("Deleted");
            loadMenu();

            selectedId = -1;
            txtName.setText("");
            txtPrice.setText("");

        } catch (Exception e) {
            Utils.showError("Delete failed", e);
        }
    }
}
