package client.gui.panels;

import client.gui.LoginFrame;
import client.gui.dialogs.CreateIssueDialog;
import client.gui.dialogs.IssueDetailDialog;
import client.gui.dialogs.ManageUsersDialog;
import client.network.ServerAPI;
import common.dto.IssueDTO;
import common.dto.UserDTO;
import common.enums.IssueStatus;
import common.enums.Priority;
import common.enums.Role;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

public class DashboardFrame extends JFrame {

    private final ServerAPI api;
    private final UserDTO currentUser;

    private JTable issueTable;
    private IssueTableModel tableModel;
    private JTextField searchField;
    private JComboBox<String> statusFilter, priorityFilter;
    private JLabel statusBar;
    private JButton createBtn, editBtn, deleteBtn, refreshBtn;

    private static final Color TRELLO_BLUE_DARK  = new Color(0,  61, 153);
    private static final Color TRELLO_BG_START   = new Color(0, 121, 191);
    private static final Color TRELLO_BG_END     = new Color(131, 68, 167);
    private static final Color CARD_BG           = new Color(255, 255, 255);
    private static final Color BTN_GREEN         = new Color(81,  152,  57);
    private static final Color BTN_YELLOW        = new Color(230, 168,   0);
    private static final Color BTN_RED           = new Color(197,  53,  39);
    private static final Color BTN_GRAY          = new Color(107, 119, 140);
    private static final Color TRELLO_BLUE       = new Color(0,   82, 204);

    private static final Font FONT_BOLD  = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font FONT_PLAIN = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD,  17);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MM/dd HH:mm");

    public DashboardFrame(ServerAPI api) {
        this.api = api;
        this.currentUser = api.getCurrentUser();
        initUI();
        loadIssues();
    }

    private void initUI() {
        setTitle("IssueTracker — " + currentUser.getFullName() + " [" + currentUser.getRole() + "]");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1150, 680);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(900, 500));
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { onExit(); }
        });

        GradientPanel root = new GradientPanel(TRELLO_BG_START, TRELLO_BG_END);
        root.setLayout(new BorderLayout(0, 0));
        root.add(buildTopBar(),     BorderLayout.NORTH);
        root.add(buildMainContent(), BorderLayout.CENTER);
        root.add(buildStatusBar(),  BorderLayout.SOUTH);
        add(root);
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(TRELLO_BLUE_DARK);
        bar.setBorder(new EmptyBorder(10, 18, 10, 18));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel logo = new JLabel("⬛");
        logo.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        logo.setForeground(Color.WHITE);
        JLabel appName = new JLabel("IssueTracker");
        appName.setFont(FONT_TITLE);
        appName.setForeground(Color.WHITE);
        JLabel sep = new JLabel("|");
        sep.setForeground(new Color(255, 255, 255, 100));
        sep.setFont(FONT_BOLD);
        JLabel boardName = new JLabel(currentUser.getFullName() + "'s Board");
        boardName.setFont(FONT_BOLD);
        boardName.setForeground(new Color(255, 255, 255, 200));
        left.add(logo); left.add(appName); left.add(sep); left.add(boardName);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        createBtn  = navBtn("+ Create",  BTN_GREEN);
        editBtn    = navBtn("✏ Edit",    BTN_YELLOW);
        deleteBtn  = navBtn("🗑 Delete",  BTN_RED);
        refreshBtn = navBtn("⟳ Refresh", BTN_GRAY);
        JButton usersBtn  = navBtn("👥 Users", new Color(101, 78, 163));
        JButton logoutBtn = navBtn("Logout", BTN_GRAY);
        deleteBtn.setVisible(currentUser.getRole() == Role.ADMIN);
        editBtn.setVisible(currentUser.getRole() != Role.USER);
        usersBtn.setVisible(currentUser.getRole() == Role.ADMIN);
        usersBtn.addActionListener(e -> openManageUsers());
        createBtn.addActionListener(e  -> openCreateDialog());
        editBtn.addActionListener(e    -> openEditDialog());
        deleteBtn.addActionListener(e  -> deleteSelectedIssue());
        refreshBtn.addActionListener(e -> loadIssues());
        logoutBtn.addActionListener(e  -> onLogout());
        right.add(createBtn); right.add(editBtn);
        if (currentUser.getRole() == Role.ADMIN) right.add(deleteBtn);
        if (currentUser.getRole() == Role.ADMIN) right.add(usersBtn);
        right.add(refreshBtn); right.add(logoutBtn);

        bar.add(left,  BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildMainContent() {
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(16, 18, 8, 18));
        content.add(buildFilterCard(), BorderLayout.NORTH);
        content.add(buildTableCard(),  BorderLayout.CENTER);
        return content;
    }

    private JPanel buildFilterCard() {
        RoundedPanel card = new RoundedPanel(12, CARD_BG);
        card.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 10));
        card.setBorder(new EmptyBorder(4, 12, 4, 12));

        searchField = new JTextField(16);
        searchField.setFont(FONT_PLAIN);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(190, 190, 210), 1, true),
                new EmptyBorder(4, 8, 4, 8)));
        searchField.setPreferredSize(new Dimension(180, 30));

        statusFilter = new JComboBox<>();
        statusFilter.addItem("All Statuses");
        for (IssueStatus s : IssueStatus.values()) statusFilter.addItem(s.name());
        styleCombo(statusFilter);

        priorityFilter = new JComboBox<>();
        priorityFilter.addItem("All Priorities");
        for (Priority p : Priority.values()) priorityFilter.addItem(p.name());
        styleCombo(priorityFilter);

        JButton applyBtn = roundedBtn("Filter",   TRELLO_BLUE,              Color.WHITE);
        JButton clearBtn = roundedBtn("Clear",    new Color(230, 230, 240), new Color(80, 80, 100));
        applyBtn.addActionListener(e -> applyFilters());
        clearBtn.addActionListener(e -> { searchField.setText(""); statusFilter.setSelectedIndex(0);
                priorityFilter.setSelectedIndex(0); loadIssues(); });

        card.add(new JLabel("🔍")); card.add(searchField);
        card.add(filterLabel("Status:"));   card.add(statusFilter);
        card.add(filterLabel("Priority:")); card.add(priorityFilter);
        card.add(applyBtn); card.add(clearBtn);
        return card;
    }

    private JPanel buildTableCard() {
        RoundedPanel card = new RoundedPanel(12, CARD_BG);
        card.setLayout(new BorderLayout());

        tableModel = new IssueTableModel();
        issueTable = new JTable(tableModel) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        issueTable.setFont(FONT_PLAIN);
        issueTable.setRowHeight(38);
        issueTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        issueTable.setShowHorizontalLines(true);
        issueTable.setShowVerticalLines(false);
        issueTable.setGridColor(new Color(235, 236, 240));
        issueTable.setSelectionBackground(new Color(0, 121, 191, 40));
        issueTable.setSelectionForeground(Color.BLACK);
        issueTable.setIntercellSpacing(new Dimension(0, 1));
        issueTable.setAutoCreateRowSorter(true);

        JTableHeader header = issueTable.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 11));
        header.setBackground(new Color(244, 245, 247));
        header.setForeground(new Color(94, 108, 132));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(220, 221, 226)));
        header.setPreferredSize(new Dimension(0, 36));
        header.setReorderingAllowed(false);

        int[] widths = {50, 280, 110, 100, 120, 120, 110, 100};
        for (int i = 0; i < widths.length; i++)
            issueTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        issueTable.getColumnModel().getColumn(0).setCellRenderer(new IdRenderer());
        issueTable.getColumnModel().getColumn(2).setCellRenderer(new StatusRenderer());
        issueTable.getColumnModel().getColumn(3).setCellRenderer(new PriorityRenderer());

        issueTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openDetailDialog();
            }
        });

        JScrollPane scroll = new JScrollPane(issueTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(4, 18, 8, 18));
        statusBar = new JLabel("Ready");
        statusBar.setFont(FONT_SMALL);
        statusBar.setForeground(new Color(255, 255, 255, 180));
        JLabel roleLabel = new JLabel("Role: " + currentUser.getRole());
        roleLabel.setFont(FONT_SMALL);
        roleLabel.setForeground(new Color(255, 255, 255, 150));
        bar.add(statusBar,  BorderLayout.WEST);
        bar.add(roleLabel,  BorderLayout.EAST);
        return bar;
    }

    // ── Actions (unchanged) ──────────────────────────────────────────────────
    private void loadIssues() {
        setStatus("Loading...");
        SwingWorker<List<IssueDTO>, Void> w = new SwingWorker<>() {
            @Override protected List<IssueDTO> doInBackground() throws Exception { return api.getAllIssues(); }
            @Override protected void done() {
                try { List<IssueDTO> issues = get(); tableModel.setIssues(issues);
                    setStatus("✓  " + issues.size() + " issues loaded");
                } catch (Exception e) { setStatus("Error: " + e.getMessage()); showError("Failed to load issues: " + e.getMessage()); }
            }
        };
        w.execute();
    }

    private void applyFilters() {
        String kw = searchField.getText().trim();
        String statusStr   = (String) statusFilter.getSelectedItem();
        String priorityStr = (String) priorityFilter.getSelectedItem();
        IssueStatus status = statusStr.equals("All Statuses")     ? null : IssueStatus.valueOf(statusStr);
        Priority priority  = priorityStr.equals("All Priorities") ? null : Priority.valueOf(priorityStr);
        setStatus("Filtering...");
        SwingWorker<List<IssueDTO>, Void> w = new SwingWorker<>() {
            @Override protected List<IssueDTO> doInBackground() throws Exception {
                return api.searchIssues(kw, status, priority, null, null); }
            @Override protected void done() {
                try { List<IssueDTO> issues = get(); tableModel.setIssues(issues);
                    setStatus("✓  Found " + issues.size() + " issues");
                } catch (Exception e) { setStatus("Filter error: " + e.getMessage()); }
            }
        };
        w.execute();
    }

    private void openCreateDialog()  { CreateIssueDialog d = new CreateIssueDialog(this, api); d.setVisible(true); if (d.wasCreated()) loadIssues(); }
    private void openEditDialog()    { IssueDTO s = getSelectedIssue(); if (s == null) { showError("Select an issue first"); return; } new IssueDetailDialog(this, api, s).setVisible(true); loadIssues(); }
    private void openDetailDialog()  { IssueDTO s = getSelectedIssue(); if (s == null) return; new IssueDetailDialog(this, api, s).setVisible(true); loadIssues(); }

    private void deleteSelectedIssue() {
        IssueDTO s = getSelectedIssue();
        if (s == null) { showError("Select an issue first"); return; }
        if (JOptionPane.showConfirmDialog(this, "Delete issue #" + s.getId() + ": " + s.getTitle() + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception { api.deleteIssue(s.getId()); return null; }
            @Override protected void done() { try { get(); loadIssues(); } catch (Exception e) { showError("Delete failed: " + e.getMessage()); } }
        }.execute();
    }

    private void openManageUsers() {
        ManageUsersDialog d = new ManageUsersDialog(this, api);
        d.setVisible(true);
    }

    private void onLogout() { try { api.logout(); } catch (Exception ignored) {} new LoginFrame(api).setVisible(true); dispose(); }
    private void onExit()   { try { api.logout(); api.disconnect(); } catch (Exception ignored) {} System.exit(0); }

    private IssueDTO getSelectedIssue() {
        int row = issueTable.getSelectedRow();
        return row < 0 ? null : tableModel.getIssueAt(issueTable.convertRowIndexToModel(row));
    }
    private void setStatus(String msg) { SwingUtilities.invokeLater(() -> statusBar.setText(msg)); }
    private void showError(String msg) { JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE); }

    private JButton navBtn(String text, Color bg) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? bg.darker() : bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 6, 6));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(Color.WHITE); b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setFocusPainted(false); b.setBorderPainted(false); b.setContentAreaFilled(false); b.setOpaque(false);
        b.setBorder(new EmptyBorder(6, 14, 6, 14)); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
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
        b.setForeground(fg); b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setFocusPainted(false); b.setBorderPainted(false); b.setContentAreaFilled(false); b.setOpaque(false);
        b.setBorder(new EmptyBorder(5, 14, 5, 14)); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JLabel filterLabel(String text) {
        JLabel l = new JLabel(text); l.setFont(new Font("Segoe UI", Font.BOLD, 11));
        l.setForeground(new Color(94, 108, 132)); return l;
    }

    private void styleCombo(JComboBox<String> c) {
        c.setFont(FONT_PLAIN); c.setBackground(Color.WHITE);
        c.setBorder(BorderFactory.createLineBorder(new Color(190, 190, 210), 1));
        c.setPreferredSize(new Dimension(130, 30)); c.setFocusable(false);
    }

    // ===================== Inner UI Components =====================

    static class GradientPanel extends JPanel {
        private final Color s, e;
        GradientPanel(Color s, Color e) { this.s = s; this.e = e; setOpaque(true); }
        @Override protected void paintComponent(Graphics g) {
            ((Graphics2D) g).setPaint(new GradientPaint(0, 0, s, getWidth(), getHeight(), e));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    static class RoundedPanel extends JPanel {
        private final int r; private final Color bg;
        RoundedPanel(int r, Color bg) { this.r = r; this.bg = bg; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg); g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), r, r));
            g2.setColor(new Color(0, 0, 0, 18)); g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, r, r);
            g2.dispose();
        }
    }

    static class IssueTableModel extends AbstractTableModel {
        private final String[] COLS = {"#","Title","Status","Priority","Reporter","Assignee","Project","Updated"};
        private List<IssueDTO> issues = new ArrayList<>();
        public void setIssues(List<IssueDTO> list) { this.issues = new ArrayList<>(list); fireTableDataChanged(); }
        public IssueDTO getIssueAt(int row) { return issues.get(row); }
        @Override public int getRowCount()    { return issues.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int col) { return COLS[col]; }
        @Override public Class<?> getColumnClass(int col) { return String.class; }
        @Override public Object getValueAt(int row, int col) {
            IssueDTO i = issues.get(row);
            switch (col) {
                case 0: return "#"+i.getId();
                case 1: return i.getTitle();
                case 2: return i.getStatus()   != null ? i.getStatus().getDisplayName()   : "";
                case 3: return i.getPriority() != null ? i.getPriority().getDisplayName() : "";
                case 4: return i.getReporterUsername() != null ? i.getReporterUsername() : "";
                case 5: return i.getAssigneeUsername() != null ? i.getAssigneeUsername() : "—";
                case 6: return i.getProjectName()      != null ? i.getProjectName()      : "";
                case 7: return i.getUpdatedAt()        != null ? i.getUpdatedAt().format(DateTimeFormatter.ofPattern("MM/dd HH:mm")) : "";
                default: return "";
            }
        }
    }

    static class IdRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, foc, row, col);
            setHorizontalAlignment(CENTER); setFont(new Font("Segoe UI", Font.BOLD, 11));
            if (!sel) { setForeground(new Color(94,108,132)); setBackground(Color.WHITE); } return this;
        }
    }

    static class StatusRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, foc, row, col);
            setHorizontalAlignment(CENTER); setFont(new Font("Segoe UI", Font.BOLD, 11));
            String s = v != null ? v.toString() : "";
            if (!sel) { switch (s) {
                case "To Do":       setBackground(new Color(235,241,255)); setForeground(new Color(0,82,204));   break;
                case "In Progress": setBackground(new Color(255,248,220)); setForeground(new Color(172,110,0));  break;
                case "Done":        setBackground(new Color(225,254,233)); setForeground(new Color(0,102,68));   break;
                case "Blocked":     setBackground(new Color(255,235,230)); setForeground(new Color(191,38,0));   break;
                default:            setBackground(Color.WHITE); setForeground(Color.DARK_GRAY);
            }} return this;
        }
    }

    static class PriorityRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, foc, row, col);
            setHorizontalAlignment(CENTER); String s = v != null ? v.toString() : "";
            if (!sel) { setBackground(Color.WHITE); switch (s) {
                case "Critical": setForeground(new Color(191,38,0));   setFont(new Font("Segoe UI",Font.BOLD,11));  break;
                case "High":     setForeground(new Color(255,102,0));  setFont(new Font("Segoe UI",Font.BOLD,11));  break;
                case "Medium":   setForeground(new Color(255,153,31)); setFont(new Font("Segoe UI",Font.PLAIN,11)); break;
                case "Low":      setForeground(new Color(54,179,126)); setFont(new Font("Segoe UI",Font.PLAIN,11)); break;
                default:         setForeground(Color.DARK_GRAY);       setFont(new Font("Segoe UI",Font.PLAIN,11));
            }} return this;
        }
    }
}