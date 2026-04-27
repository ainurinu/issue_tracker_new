package client.gui.dialogs;

import client.network.ServerAPI;
import common.dto.UserDTO;
import common.enums.Role;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin-only dialog for managing users.
 * Allows changing roles and deleting users.
 */
public class ManageUsersDialog extends JDialog {

    private final ServerAPI api;
    private JTable usersTable;
    private UsersTableModel tableModel;
    private JLabel statusLabel;

    private static final Color ADMIN_COLOR   = new Color(0, 61, 153);
    private static final Color BTN_BLUE      = new Color(0, 82, 204);
    private static final Color BTN_RED       = new Color(197, 53, 39);
    private static final Color BTN_GREEN     = new Color(81, 152, 57);

    public ManageUsersDialog(JFrame parent, ServerAPI api) {
        super(parent, "Manage Users", true);
        this.api = api;
        initUI();
        loadUsers();
    }

    private void initUI() {
        setSize(680, 460);
        setLocationRelativeTo(getParent());
        setResizable(false);

        JPanel main = new JPanel(new BorderLayout(0, 10));
        main.setBackground(new Color(245, 247, 250));
        main.setBorder(new EmptyBorder(15, 15, 15, 15));

        // Header
        JLabel header = new JLabel("👥  User Management");
        header.setFont(new Font("Segoe UI", Font.BOLD, 18));
        header.setForeground(ADMIN_COLOR);
        header.setBorder(new EmptyBorder(0, 0, 5, 0));
        main.add(header, BorderLayout.NORTH);

        // Table
        tableModel = new UsersTableModel();
        usersTable = new JTable(tableModel) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        usersTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        usersTable.setRowHeight(34);
        usersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        usersTable.setShowHorizontalLines(true);
        usersTable.setShowVerticalLines(false);
        usersTable.setGridColor(new Color(226, 232, 240));
        usersTable.setSelectionBackground(new Color(0, 121, 191, 40));
        usersTable.setSelectionForeground(Color.BLACK);

        JTableHeader header2 = usersTable.getTableHeader();
        header2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        header2.setBackground(new Color(241, 245, 249));
        header2.setForeground(new Color(94, 108, 132));
        header2.setReorderingAllowed(false);

        // Column widths
        int[] widths = {40, 130, 180, 100, 120};
        for (int i = 0; i < widths.length; i++)
            usersTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        usersTable.getColumnModel().getColumn(3).setCellRenderer(new RoleRenderer());

        JScrollPane scroll = new JScrollPane(usersTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));
        main.add(scroll, BorderLayout.CENTER);

        // Bottom panel
        JPanel bottom = new JPanel(new BorderLayout(10, 0));
        bottom.setOpaque(false);

        statusLabel = new JLabel(" ");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLabel.setForeground(new Color(100, 116, 139));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        JButton promoteBtn = roundedBtn("⬆ Set Role", BTN_BLUE, Color.WHITE);
        JButton deleteBtn  = roundedBtn("🗑 Delete User", BTN_RED, Color.WHITE);
        JButton createBtn  = roundedBtn("+ Add User", BTN_GREEN, Color.WHITE);
        JButton closeBtn   = roundedBtn("Close", new Color(220, 220, 230), new Color(60, 60, 80));

        promoteBtn.addActionListener(e -> changeRole());
        deleteBtn.addActionListener(e -> deleteUser());
        createBtn.addActionListener(e -> addUser());
        closeBtn.addActionListener(e -> dispose());

        buttons.add(createBtn);
        buttons.add(promoteBtn);
        buttons.add(deleteBtn);
        buttons.add(closeBtn);

        bottom.add(statusLabel, BorderLayout.WEST);
        bottom.add(buttons, BorderLayout.EAST);
        main.add(bottom, BorderLayout.SOUTH);

        add(main);
    }

    private void loadUsers() {
        SwingWorker<List<UserDTO>, Void> w = new SwingWorker<>() {
            @Override protected List<UserDTO> doInBackground() throws Exception {
                return api.getUsers();
            }
            @Override protected void done() {
                try {
                    tableModel.setUsers(get());
                    setStatus("Loaded " + tableModel.getRowCount() + " users");
                } catch (Exception e) {
                    setStatus("Error: " + e.getMessage());
                }
            }
        };
        w.execute();
    }

    private void changeRole() {
        UserDTO selected = getSelected();
        if (selected == null) { setStatus("Select a user first"); return; }
        if (selected.getUsername().equals(api.getCurrentUser().getUsername())) {
            setStatus("Cannot change your own role"); return;
        }

        Role[] roles = Role.values();
        Role chosen = (Role) JOptionPane.showInputDialog(
                this,
                "Select new role for: " + selected.getUsername(),
                "Change Role",
                JOptionPane.PLAIN_MESSAGE,
                null,
                roles,
                selected.getRole()
        );
        if (chosen == null || chosen == selected.getRole()) return;

        SwingWorker<Void, Void> w = new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                api.changeUserRole(selected.getUsername(), chosen);
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    setStatus("✓ Role changed to " + chosen + " for " + selected.getUsername());
                    loadUsers();
                } catch (Exception e) {
                    setStatus("Error: " + e.getMessage());
                }
            }
        };
        w.execute();
    }

    private void deleteUser() {
        UserDTO selected = getSelected();
        if (selected == null) { setStatus("Select a user first"); return; }
        if (selected.getUsername().equals(api.getCurrentUser().getUsername())) {
            setStatus("Cannot delete yourself"); return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete user: " + selected.getUsername() + " (" + selected.getFullName() + ")?\nThis cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        SwingWorker<Void, Void> w = new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                api.deleteUser(selected.getUsername());
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    setStatus("✓ User deleted: " + selected.getUsername());
                    loadUsers();
                } catch (Exception e) {
                    setStatus("Error: " + e.getMessage());
                }
            }
        };
        w.execute();
    }

    private void addUser() {
        AddUserDialog d = new AddUserDialog((JFrame) getParent(), api);
        d.setVisible(true);
        if (d.wasCreated()) loadUsers();
    }

    private UserDTO getSelected() {
        int row = usersTable.getSelectedRow();
        return row < 0 ? null : tableModel.getUserAt(row);
    }

    private void setStatus(String msg) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(msg));
    }

    private JButton roundedBtn(String text, Color bg, Color fg) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? bg.darker() : bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(fg);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setBorder(new EmptyBorder(6, 14, 6, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // ── Table model ──────────────────────────────────────────────────────────
    static class UsersTableModel extends AbstractTableModel {
        private final String[] COLS = {"#", "Username", "Full Name", "Role", "Email"};
        private List<UserDTO> users = new ArrayList<>();

        public void setUsers(List<UserDTO> list) {
            this.users = new ArrayList<>(list);
            fireTableDataChanged();
        }

        public UserDTO getUserAt(int row) { return users.get(row); }

        @Override public int getRowCount()    { return users.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int col) { return COLS[col]; }

        @Override public Object getValueAt(int row, int col) {
            UserDTO u = users.get(row);
            switch (col) {
                case 0: return row + 1;
                case 1: return u.getUsername();
                case 2: return u.getFullName();
                case 3: return u.getRole();
                case 4: return u.getEmail();
                default: return "";
            }
        }
    }

    // ── Role color renderer ──────────────────────────────────────────────────
    static class RoleRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(
                JTable t, Object v, boolean sel, boolean foc, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, foc, row, col);
            setHorizontalAlignment(CENTER);
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            String s = v != null ? v.toString() : "";
            if (!sel) {
                switch (s) {
                    case "ADMIN":   setBackground(new Color(235,241,255)); setForeground(new Color(0,61,153));   break;
                    case "MANAGER": setBackground(new Color(255,248,220)); setForeground(new Color(172,110,0));  break;
                    case "USER":    setBackground(new Color(225,254,233)); setForeground(new Color(0,102,68));   break;
                    default:        setBackground(Color.WHITE); setForeground(Color.DARK_GRAY);
                }
            }
            return this;
        }
    }
}
