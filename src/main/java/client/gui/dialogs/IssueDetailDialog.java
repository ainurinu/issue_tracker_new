package client.gui.dialogs;

import client.network.ServerAPI;
import common.dto.*;
import common.enums.*;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Full issue detail dialog with tabs: Details, Comments, History.
 * Demonstrates: JTabbedPane, nested panels, async data loading, role-based UI.
 */
public class IssueDetailDialog extends JDialog {

    private final ServerAPI api;
    private IssueDTO issue;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Detail tab
    private JTextField titleField;
    private JTextArea descArea;
    private JComboBox<Priority> priorityCombo;
    private JComboBox<IssueStatus> statusCombo;
    private JComboBox<String> assigneeCombo;
    private JLabel infoLabel;

    // Comments tab
    private JTextArea commentsArea, newCommentArea;

    // History tab
    private JTextArea historyArea;

    public IssueDetailDialog(JFrame parent, ServerAPI api, IssueDTO issue) {
        super(parent, "Issue #" + issue.getId() + " — " + issue.getTitle(), true);
        this.api = api;
        this.issue = issue;
        initUI();
        loadExtras();
    }

    private void initUI() {
        setSize(680, 520);
        setLocationRelativeTo(getParent());

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabs.addTab("📋 Details", buildDetailsTab());
        tabs.addTab("💬 Comments", buildCommentsTab());
        tabs.addTab("📜 History", buildHistoryTab());

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        south.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));

        JButton saveBtn  = styledBtn("💾 Save Changes", new Color(37, 99, 235));
        JButton closeBtn = styledBtn("Close", new Color(100, 116, 139));
        saveBtn.addActionListener(e -> saveDetails());
        closeBtn.addActionListener(e -> dispose());

        south.add(saveBtn); south.add(closeBtn);

        add(tabs, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }

    private JPanel buildDetailsTab() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(new EmptyBorder(15, 20, 10, 20));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 0, 5, 10);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        titleField = new JTextField(issue.getTitle(), 35);
        descArea   = new JTextArea(issue.getDescription() != null ? issue.getDescription() : "", 5, 35);
        descArea.setLineWrap(true); descArea.setWrapStyleWord(true);
        descArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        priorityCombo = new JComboBox<>(Priority.values());
        priorityCombo.setSelectedItem(issue.getPriority());

        statusCombo = new JComboBox<>(IssueStatus.values());
        statusCombo.setSelectedItem(issue.getStatus());

        assigneeCombo = new JComboBox<>();
        assigneeCombo.addItem("— Unassigned —");
        // Users loaded async
        loadUsers();

        infoLabel = new JLabel(String.format(
                "<html><small><b>Reporter:</b> %s &nbsp; | &nbsp; <b>Project:</b> %s &nbsp; | &nbsp; <b>Created:</b> %s</small></html>",
                issue.getReporterUsername(), issue.getProjectName(),
                issue.getCreatedAt() != null ? issue.getCreatedAt().format(FMT) : "—"));
        infoLabel.setForeground(new Color(100, 116, 139));

        int row = 0;
        addRow(p, g, row++, "Title:", titleField);
        addRow(p, g, row++, "Status:", statusCombo);
        addRow(p, g, row++, "Priority:", priorityCombo);
        addRow(p, g, row++, "Assignee:", assigneeCombo);

        g.gridx = 0; g.gridy = row++;
        p.add(new JLabel("Description:"), g);
        g.gridx = 1;
        p.add(new JScrollPane(descArea), g);

        g.gridx = 0; g.gridy = row; g.gridwidth = 2;
        p.add(infoLabel, g);

        return p;
    }

    private JPanel buildCommentsTab() {
        JPanel p = new JPanel(new BorderLayout(5, 5));
        p.setBorder(new EmptyBorder(10, 15, 10, 15));

        commentsArea = new JTextArea();
        commentsArea.setEditable(false);
        commentsArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        commentsArea.setLineWrap(true);
        commentsArea.setWrapStyleWord(true);

        JPanel addPanel = new JPanel(new BorderLayout(5, 5));
        addPanel.setBorder(BorderFactory.createTitledBorder("Add Comment"));
        newCommentArea = new JTextArea(3, 40);
        newCommentArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        newCommentArea.setLineWrap(true);
        JButton sendBtn = styledBtn("Post Comment", new Color(99, 102, 241));
        sendBtn.addActionListener(e -> postComment());
        addPanel.add(new JScrollPane(newCommentArea), BorderLayout.CENTER);
        addPanel.add(sendBtn, BorderLayout.EAST);

        p.add(new JScrollPane(commentsArea), BorderLayout.CENTER);
        p.add(addPanel, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildHistoryTab() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(new EmptyBorder(10, 15, 10, 15));
        historyArea = new JTextArea();
        historyArea.setEditable(false);
        historyArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        p.add(new JScrollPane(historyArea), BorderLayout.CENTER);
        return p;
    }

    // --- Data loading ---
    private void loadUsers() {
        SwingWorker<List<UserDTO>, Void> w = new SwingWorker<>() {
            @Override protected List<UserDTO> doInBackground() throws Exception { return api.getUsers(); }
            @Override protected void done() {
                try {
                    for (UserDTO u : get()) assigneeCombo.addItem(u.getUsername());
                    // Select current assignee
                    if (issue.getAssigneeUsername() != null) assigneeCombo.setSelectedItem(issue.getAssigneeUsername());
                } catch (Exception ignored) {}
            }
        };
        w.execute();
    }

    private void loadExtras() {
        // Load comments
        new SwingWorker<List<CommentDTO>, Void>() {
            @Override protected List<CommentDTO> doInBackground() throws Exception { return api.getComments(issue.getId()); }
            @Override protected void done() {
                try {
                    StringBuilder sb = new StringBuilder();
                    for (CommentDTO c : get()) {
                        sb.append(String.format("[%s] @%s:\n%s\n\n",
                                c.getCreatedAt() != null ? c.getCreatedAt().format(FMT) : "?",
                                c.getAuthorUsername(), c.getText()));
                    }
                    commentsArea.setText(sb.length() > 0 ? sb.toString() : "(No comments yet)");
                } catch (Exception ignored) {}
            }
        }.execute();

        // Load history
        new SwingWorker<List<HistoryEntryDTO>, Void>() {
            @Override protected List<HistoryEntryDTO> doInBackground() throws Exception { return api.getHistory(issue.getId()); }
            @Override protected void done() {
                try {
                    StringBuilder sb = new StringBuilder();
                    for (HistoryEntryDTO h : get()) {
                        sb.append(String.format("[%s] @%s changed '%s': %s → %s\n",
                                h.getChangedAt() != null ? h.getChangedAt().format(FMT) : "?",
                                h.getChangedByUsername(), h.getFieldChanged(),
                                h.getOldValue(), h.getNewValue()));
                    }
                    historyArea.setText(sb.length() > 0 ? sb.toString() : "(No history)");
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // --- Actions ---
    private void saveDetails() {
        String title = titleField.getText().trim();
        Priority priority = (Priority) priorityCombo.getSelectedItem();
        IssueStatus newStatus = (IssueStatus) statusCombo.getSelectedItem();
        String desc = descArea.getText().trim();
        String assignee = (String) assigneeCombo.getSelectedItem();

        SwingWorker<Void, Void> w = new SwingWorker<>() {
            Exception error = null;
            @Override protected Void doInBackground() {
                try {
                    // Update fields
                    api.updateIssue(issue.getId(), title, desc, priority);
                    // Change status if different
                    if (newStatus != issue.getStatus()) {
                        api.changeStatus(issue.getId(), newStatus);
                    }
                    // Assign
                    String finalAssignee = (assignee == null || assignee.startsWith("—")) ? null : assignee;
                    api.assignIssue(issue.getId(), finalAssignee);
                } catch (Exception e) { error = e; }
                return null;
            }
            @Override protected void done() {
                if (error != null) {
                    JOptionPane.showMessageDialog(IssueDetailDialog.this,
                            "Error: " + error.getMessage(), "Save Failed", JOptionPane.ERROR_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(IssueDetailDialog.this,
                            "Issue updated successfully!", "Saved", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                }
            }
        };
        w.execute();
    }

    private void postComment() {
        String text = newCommentArea.getText().trim();
        if (text.isEmpty()) return;
        SwingWorker<Void, Void> w = new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                api.addComment(issue.getId(), text);
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    newCommentArea.setText("");
                    loadExtras();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(IssueDetailDialog.this,
                            e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        w.execute();
    }

    // --- Helpers ---
    private void addRow(JPanel p, GridBagConstraints g, int row, String label, Component comp) {
        g.gridx = 0; g.gridy = row;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        p.add(lbl, g);
        g.gridx = 1;
        p.add(comp, g);
    }

    private JButton styledBtn(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(6, 14, 6, 14));
        return b;
    }
}
