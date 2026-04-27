package client.gui.dialogs;

import client.network.ServerAPI;
import common.enums.Priority;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class CreateIssueDialog extends JDialog {

    private final ServerAPI api;
    private boolean created = false;

    private JTextField titleField, projectField;
    private JTextArea descArea;
    private JComboBox<Priority> priorityCombo;
    private JLabel statusLabel;

    public CreateIssueDialog(JFrame parent, ServerAPI api) {
        super(parent, "Create New Issue", true);
        this.api = api;
        initUI();
    }

    private void initUI() {
        setSize(500, 400);
        setLocationRelativeTo(getParent());
        setResizable(false);

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel header = new JLabel("Create New Issue", SwingConstants.CENTER);
        header.setFont(new Font("Segoe UI", Font.BOLD, 16));
        header.setForeground(new Color(37, 99, 235));
        main.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 0, 5, 10);
        g.anchor = GridBagConstraints.WEST;

        titleField   = new JTextField(30);
        projectField = new JTextField(30);
        priorityCombo = new JComboBox<>(Priority.values());
        priorityCombo.setSelectedItem(Priority.MEDIUM);
        descArea = new JTextArea(5, 30);
        descArea.setLineWrap(true); descArea.setWrapStyleWord(true);
        descArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        addRow(form, g, 0, "Title *:", titleField);
        addRow(form, g, 1, "Project *:", projectField);
        addRow(form, g, 2, "Priority:", priorityCombo);

        g.gridx = 0; g.gridy = 3; form.add(new JLabel("Description:"), g);
        g.gridx = 1; g.gridy = 3;
        form.add(new JScrollPane(descArea), g);

        main.add(form, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(5, 5));
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setForeground(Color.RED);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancel");
        JButton create = new JButton("Create Issue");
        create.setBackground(new Color(37, 99, 235));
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

    private void addRow(JPanel p, GridBagConstraints g, int row, String labelText, Component comp) {
        g.gridx = 0; g.gridy = row;
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        p.add(lbl, g);
        g.gridx = 1;
        p.add(comp, g);
    }

    private void doCreate() {
        String title   = titleField.getText().trim();
        String project = projectField.getText().trim();
        String desc    = descArea.getText().trim();
        Priority prio  = (Priority) priorityCombo.getSelectedItem();

        if (title.isEmpty()) { statusLabel.setText("Title is required"); return; }
        if (project.isEmpty()) { statusLabel.setText("Project is required"); return; }

        SwingWorker<Void, Void> w = new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                api.createIssue(title, desc, prio, project);
                return null;
            }
            @Override protected void done() {
                try { get(); created = true; dispose(); }
                catch (Exception e) { statusLabel.setText(e.getMessage()); }
            }
        };
        w.execute();
    }

    public boolean wasCreated() { return created; }
}
