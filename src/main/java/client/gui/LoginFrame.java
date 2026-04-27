package client.gui;

import client.gui.panels.DashboardFrame;
import client.network.ServerAPI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

/**
 * Login / Register window — first screen of the application.
 */
public class LoginFrame extends JFrame {

    private final ServerAPI api;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JButton registerButton;
    private JLabel statusLabel;

    public LoginFrame(ServerAPI api) {
        this.api = api;
        initUI();
    }

    private void initUI() {
        setTitle("IssueTracker — Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(400, 320);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(new EmptyBorder(20, 30, 20, 30));
        main.setBackground(new Color(245, 247, 250));

        // Header
        JLabel title = new JLabel("IssueTracker", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(new Color(37, 99, 235));
        main.add(title, BorderLayout.NORTH);

        // Form
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        usernameField = new JTextField(20);
        passwordField = new JPasswordField(20);
        styleField(usernameField);
        styleField(passwordField);

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(makeLabel("Username:"), gbc);
        gbc.gridy = 1;
        form.add(usernameField, gbc);
        gbc.gridy = 2;
        form.add(makeLabel("Password:"), gbc);
        gbc.gridy = 3;
        form.add(passwordField, gbc);
        main.add(form, BorderLayout.CENTER);

        // Buttons
        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        loginButton = makeButton("Login", new Color(37, 99, 235), Color.WHITE);
        registerButton = makeButton("Register", new Color(100, 116, 139), Color.WHITE);
        buttons.add(loginButton);
        buttons.add(registerButton);

        JPanel south = new JPanel(new BorderLayout(5, 5));
        south.setOpaque(false);
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setForeground(Color.RED);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        south.add(buttons, BorderLayout.CENTER);
        south.add(statusLabel, BorderLayout.SOUTH);
        main.add(south, BorderLayout.SOUTH);

        add(main);

        // Listeners
        loginButton.addActionListener(e -> doLogin());
        registerButton.addActionListener(e -> openRegisterDialog());

        // Enter key
        passwordField.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) doLogin();
            }
        });

        // Connect to server on show
        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) { connectToServer(); }
        });
    }

    private void connectToServer() {
        statusLabel.setForeground(new Color(37, 99, 235));
        statusLabel.setText("Connecting to server...");
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                api.connect();
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    statusLabel.setText("Connected to server");
                    statusLabel.setForeground(new Color(22, 163, 74));
                    loginButton.setEnabled(true);
                    registerButton.setEnabled(true);
                } catch (Exception ex) {
                    statusLabel.setText("Cannot connect: " + ex.getCause().getMessage());
                    statusLabel.setForeground(Color.RED);
                }
            }
        };
        loginButton.setEnabled(false);
        registerButton.setEnabled(false);
        worker.execute();
    }

    private void doLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter username and password");
            return;
        }

        setFormEnabled(false);
        statusLabel.setForeground(Color.BLUE);
        statusLabel.setText("Logging in...");

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                api.login(username, password);
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    openDashboard();
                } catch (Exception ex) {
                    showError(getRootMessage(ex));
                    setFormEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void openRegisterDialog() {
        RegisterDialog dialog = new RegisterDialog(this, api);
        dialog.setVisible(true);
    }

    private void openDashboard() {
        DashboardFrame dashboard = new DashboardFrame(api);
        dashboard.setVisible(true);
        dispose();
    }

    // --- UI Helpers ---
    private void showError(String msg) {
        statusLabel.setForeground(Color.RED);
        statusLabel.setText(msg);
    }

    private void setFormEnabled(boolean enabled) {
        usernameField.setEnabled(enabled);
        passwordField.setEnabled(enabled);
        loginButton.setEnabled(enabled);
        registerButton.setEnabled(enabled);
    }

    private JLabel makeLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(new Color(71, 85, 105));
        return l;
    }

    private void styleField(JTextField f) {
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                new EmptyBorder(5, 8, 5, 8)));
        f.setPreferredSize(new Dimension(0, 36));
    }

    private JButton makeButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.setBorderPainted(false);
        return b;
    }

    private String getRootMessage(Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) t = t.getCause();
        return t.getMessage() != null ? t.getMessage() : ex.getMessage();
    }
}
