package client.gui.dialogs;

import client.network.ServerAPI;
import common.enums.Role;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Dialog for Admin to create accounts with any role including Manager and Admin.
 */
public class AddUserDialog extends JDialog {

    private final ServerAPI api;
    private boolean created = false;

    private JTextField usernameField, emailField, fullNameField;
    private JPasswordField passwordField;
    private JComboBox<Role> roleCombo;
    private JLabel statusLabel;

    public AddUserDialog(JFrame parent, ServerAPI api) {
        super(parent, "Add New User", true);
        this.api = api;
        initUI();
    }

    private void initUI() {
        setSize(400, 360);
        setLocationRelativeTo(getParent());
        setResizable(false);

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(new EmptyBorder(20, 25, 15, 25));
        main.setBackground(new Color(248, 250, 252));

        JLabel title = new JLabel("Create New User", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(new Color(0, 61, 153));
        main.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 10));
        form.setOpaque(false);

        usernameField = new JTextField();
        fullNameField = new JTextField();
        emailField    = new JTextField();
        passwordField = new JPasswordField();
        roleCombo     = new JComboBox<>(Role.values());
        roleCombo.setSelectedItem(Role.USER);

        form.add(label("Username:"));  form.add(usernameField);
        form.add(label("Full Name:")); form.add(fullNameField);
        form.add(label("Email:"));     form.add(emailField);
        form.add(label("Password:")); form.add(passwordField);
        form.add(label("Role:"));      form.add(roleCombo);

        main.add(form, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(5, 5));
        south.setOpaque(false);
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setForeground(Color.RED);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = new JButton("Cancel");
        JButton create = new JButton("Create");
        create.setBackground(new Color(0, 82, 204));
        create.setForeground(Color.WHITE);
        create.setFocusPainted(false);
        create.setBorderPainted(false);
        create.setOpaque(true);
        create.setFont(new Font("Segoe UI", Font.BOLD, 12));
        cancel.addActionListener(e -> dispose());
        create.addActionListener(e -> doCreate());
        btns.add(cancel); btns.add(create);

        south.add(statusLabel, BorderLayout.NORTH);
        south.add(btns, BorderLayout.CENTER);
        main.add(south, BorderLayout.SOUTH);
        add(main);
    }

    private void doCreate() {
        String username = usernameField.getText().trim();
        String fullName = fullNameField.getText().trim();
        String email    = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        Role role       = (Role) roleCombo.getSelectedItem();

        if (username.isEmpty() || email.isEmpty() || password.isEmpty() || fullName.isEmpty()) {
            statusLabel.setText("All fields are required"); return;
        }

        SwingWorker<Void, Void> w = new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                api.registerWithRole(username, password, email, fullName, role);
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    created = true;
                    JOptionPane.showMessageDialog(AddUserDialog.this,
                            "User created: " + username + " [" + role + "]",
                            "Success", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (Exception e) {
                    statusLabel.setText(e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
                }
            }
        };
        w.execute();
    }

    public boolean wasCreated() { return created; }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(new Color(71, 85, 105));
        return l;
    }
}
