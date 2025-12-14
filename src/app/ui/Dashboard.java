package app.ui;

import javax.swing.*;
import java.awt.*;

public class Dashboard extends JFrame {
    public Dashboard(String role) {
        setTitle("Cafe Management - Dashboard (" + role + ")");
        setSize(420, 300);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(null);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(255, 245, 238)); // light cafe background

        // Button Style
        Font btnFont = new Font("SansSerif", Font.BOLD, 14);
        Color btnColor = new Color(111,55 , 55); // orange buttons
        Color btnTextColor = Color.WHITE;

        JButton btnMenu = new JButton("Manage Menu");
        btnMenu.setBounds(110, 40, 200, 35);
        btnMenu.setFont(btnFont);
        btnMenu.setBackground(btnColor);
        btnMenu.setForeground(btnTextColor);
        add(btnMenu);

        JButton btnOrder = new JButton("Take Order");
        btnOrder.setBounds(110, 90, 200, 35);
        btnOrder.setFont(btnFont);
        btnOrder.setBackground(btnColor);
        btnOrder.setForeground(btnTextColor);
        add(btnOrder);

        JButton btnInventory = new JButton("Inventory");
        btnInventory.setBounds(110, 140, 200, 35);
        btnInventory.setFont(btnFont);
        btnInventory.setBackground(btnColor);
        btnInventory.setForeground(btnTextColor);
        add(btnInventory);

        JButton btnReport = new JButton("Sales Report");
        btnReport.setBounds(110, 190, 200, 35);
        btnReport.setFont(btnFont);
        btnReport.setBackground(btnColor);
        btnReport.setForeground(btnTextColor);
        add(btnReport);

        if ("staff".equals(role)) {
            btnMenu.setEnabled(false);
        }

        btnMenu.addActionListener(e -> new MenuManagement().setVisible(true));
        btnOrder.addActionListener(e -> new OrderForm().setVisible(true));
        btnInventory.addActionListener(e -> new InventoryManagement().setVisible(true));
        btnReport.addActionListener(e -> new SalesReport().setVisible(true));
    }
}
