package app.ui;

import app.db.DBConnection;
import app.ui.Utils;
import java.awt.Color;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.*;
import java.time.LocalDate;

public class SalesReport extends JFrame {
    JTable table;
    DefaultTableModel model;
    JButton btnDaily;

    public SalesReport() {
        setTitle("Sales Report");
        setSize(700, 450);
        setLayout(null);
        setLocationRelativeTo(null);
         getContentPane().setBackground(new Color(255, 245, 238));
        

        btnDaily = new JButton("Today's Sales");
        btnDaily.setBounds(20, 20, 150, 30);
        add(btnDaily);

        model = new DefaultTableModel(new String[]{"OrderID","Date","Total"},0);
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        sp.setBounds(20, 70, 640, 320);
        add(sp);

        btnDaily.addActionListener(e -> loadDailySales());
    }

    private void loadDailySales() {
        model.setRowCount(0);
        LocalDate today = LocalDate.now();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement("SELECT id, order_date, total FROM orders WHERE DATE(order_date) = ?")) {
            pst.setDate(1, java.sql.Date.valueOf(today));
            ResultSet rs = pst.executeQuery();
            double grand = 0;
            while (rs.next()) {
                int id = rs.getInt("id");
                Timestamp t = rs.getTimestamp("order_date");
                double tot = rs.getDouble("total");
                grand += tot;
                model.addRow(new Object[]{id, t.toString(), tot});
            }
            Utils.showInfo("Today's total sales: " + grand);
        } catch (Exception e) {
            Utils.showError("Could not load sales", e);
        }
    }
}