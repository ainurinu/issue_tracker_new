package client.gui;

import client.network.ServerAPI;
import common.enums.Role;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class RegisterDialog extends JDialog {

    private final ServerAPI api;
    private JTextField usernameField, emailField, fullNameField;
    private JPasswordField passwordField, confirmField;
    private JComboBox<Role> roleCombo;
    private JLabel statusLabel;

    public RegisterDialog(JFrame parent, ServerAPI api) {
        super(parent, "Register New Account", true);
        this.api = api;
        initUI();
    }

    private void initUI() {
        setSize(420, 430);
        setLocationRelativeTo(getParent());
        setResizable(false);

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(new EmptyBorder(20, 25, 15, 25));
        main.setBackground(new Color(248, 250, 252));

        JLabel title = new JLabel("Create Account", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(new Color(30, 64, 175));
        main.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(7, 2, 8, 8));
        form.setOpaque(false);

        usernameField = new JTextField();
        emailField    = new JTextField();
        fullNameField = new JTextField();
        passwordField = new JPasswordField();
        confirmField  = new JPasswordField();
        roleCombo     = new JComboBox<>(Role.values());
        roleCombo.setSelectedItem(Role.DEVELOPER);

        form.add(label("Username:")); form.add(usernameField);
        form.add(label("Full Name:")); form.add(fullNameField);
        form.add(label("Email:")); form.add(emailField);
        form.add(label("Password:")); form.add(passwordField);
        form.add(label("Confirm Password:")); form.add(confirmField);
        form.add(label("Role:")); form.add(roleCombo);
        main.add(form, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(5, 5));
        south.setOpaque(false);
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setForeground(Color.RED);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        JButton registerBtn = new JButton("Create Account");
        registerBtn.setBackground(new Color(37, 99, 235));
        registerBtn.setForeground(Color.WHITE);
        registerBtn.setFocusPainted(false);
        registerBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        registerBtn.setBorderPainted(false);
        registerBtn.setOpaque(true);
        registerBtn.addActionListener(e -> doRegister());

        south.add(statusLabel, BorderLayout.NORTH);
        south.add(registerBtn, BorderLayout.CENTER);
        main.add(south, BorderLayout.SOUTH);
        add(main);
    }

    private void doRegister() {
        String username  = usernameField.getText().trim();
        String fullName  = fullNameField.getText().trim();
        String email     = emailField.getText().trim();
        String password  = new String(passwordField.getPassword());
        String confirm   = new String(confirmField.getPassword());
        Role role        = (Role) roleCombo.getSelectedItem();

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            showError("All fields are required");
            return;
        }
        if (!password.equals(confirm)) {
            showError("Passwords do not match");
            return;
        }

        SwingWorker<Void, Void> w = new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                api.register(username, password, email, fullName, role);
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(RegisterDialog.this,
                            "Account created! You can now log in.", "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (Exception ex) {
                    showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        };
        w.execute();
    }

    private void showError(String msg) {
        statusLabel.setForeground(Color.RED);
        statusLabel.setText(msg);
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(new Color(71, 85, 105));
        return l;
    }
}
