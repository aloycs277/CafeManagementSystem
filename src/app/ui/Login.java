package app.ui;

import app.db.DBConnection;
import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class Login extends JFrame {
    JTextField txtUser;
    JPasswordField txtPass;
    JButton btnLogin;

    public Login() {
        setTitle("Cafe Management - Login");
        setSize(320, 220);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(null);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(255, 245, 238)); // light cream background

        JLabel lblUser = new JLabel("Username:");
        lblUser.setBounds(30, 30, 80, 25);
        lblUser.setFont(new Font("SansSerif", Font.BOLD, 12));
        add(lblUser);

        txtUser = new JTextField();
        txtUser.setBounds(120, 30, 150, 25);
        add(txtUser);

        JLabel lblPass = new JLabel("Password:");
        lblPass.setBounds(30, 70, 80, 25);
        lblPass.setFont(new Font("SansSerif", Font.BOLD, 12));
        add(lblPass);

        txtPass = new JPasswordField();
        txtPass.setBounds(120, 70, 150, 25);
        add(txtPass);

        btnLogin = new JButton("Login");
        btnLogin.setBounds(110, 120, 90, 30);
        btnLogin.setBackground(new Color(111,55 , 55));
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setFont(new Font("SansSerif", Font.BOLD, 14));
        add(btnLogin);

        btnLogin.addActionListener(e -> loginUser());

        setVisible(true);
    }

    private void loginUser() {
        String user = txtUser.getText().trim();
        String pass = new String(txtPass.getPassword()).trim();
        if (user.isEmpty() || pass.isEmpty()) {
            Utils.showInfo("Enter username and password.");
            return;
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement("SELECT * FROM users WHERE username=? AND password=?")) {
            pst.setString(1, user);
            pst.setString(2, pass);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                String role = rs.getString("role");
                Utils.showInfo("Login successful (" + role + ")");
                dispose();
                new Dashboard(role).setVisible(true);
            } else {
                Utils.showInfo("Invalid credentials");
            }
        } catch (Exception e) {
            Utils.showError("Database error on login", e);
        }
    }
}
