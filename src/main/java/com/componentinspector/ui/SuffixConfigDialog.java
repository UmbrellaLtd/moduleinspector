package com.componentinspector.ui;

import com.componentinspector.config.SuffixConfig;
import com.componentinspector.model.ModuleRole;

import javax.swing.DefaultCellEditor;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Modal editor for a project's suffix→role mappings. */
final class SuffixConfigDialog extends JDialog {

    private final SuffixTableModel tableModel;
    private SuffixConfig result;

    private SuffixConfigDialog(Frame owner, SuffixConfig current) {
        super(owner, "Configure suffixes", true);
        this.tableModel = new SuffixTableModel(current);

        JTable table = new JTable(tableModel);
        JComboBox<ModuleRole> roleEditor = new JComboBox<>(ModuleRole.values());
        // Render roles by their display name (getName()) in both the drop-down and the cell.
        roleEditor.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof ModuleRole role) {
                    setText(role.getName());
                }
                return this;
            }
        });
        table.getColumnModel().getColumn(1).setCellEditor(new DefaultCellEditor(roleEditor));
        table.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                setText(value instanceof ModuleRole role ? role.getName()
                        : (value == null ? "" : value.toString()));
            }
        });

        JButton add = new JButton("Add");
        add.addActionListener(e -> tableModel.addRow());
        JButton remove = new JButton("Remove");
        remove.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                if (table.isEditing()) {
                    table.getCellEditor().stopCellEditing();
                }
                tableModel.removeRow(row);
            }
        });
        JButton restore = new JButton("Restore defaults");
        restore.addActionListener(e -> tableModel.setFrom(SuffixConfig.defaults()));

        JButton ok = new JButton("OK");
        ok.addActionListener(e -> {
            if (table.isEditing()) {
                table.getCellEditor().stopCellEditing();
            }
            SuffixConfig built = tableModel.build();
            if (built == null) {
                JOptionPane.showMessageDialog(this,
                        "Suffixes must be non-empty and unique.", "Invalid configuration",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            result = built;
            dispose();
        });
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT));
        left.add(add);
        left.add(remove);
        left.add(restore);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        right.add(ok);
        right.add(cancel);
        JPanel buttons = new JPanel(new BorderLayout());
        buttons.add(left, BorderLayout.WEST);
        buttons.add(right, BorderLayout.EAST);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(420, 360);
        setLocationRelativeTo(owner);
    }

    /** Shows the dialog; returns the edited config, or {@code null} if cancelled. */
    static SuffixConfig edit(Frame owner, SuffixConfig current) {
        SuffixConfigDialog dialog = new SuffixConfigDialog(owner, current);
        dialog.setVisible(true);
        return dialog.result;
    }

    private static final class SuffixTableModel extends AbstractTableModel {
        private final String[] columns = {"Suffix", "Role"};
        private final List<String> suffixes = new ArrayList<>();
        private final List<ModuleRole> roles = new ArrayList<>();

        SuffixTableModel(SuffixConfig config) {
            setFrom(config);
        }

        void setFrom(SuffixConfig config) {
            suffixes.clear();
            roles.clear();
            config.mappings().forEach((suffix, role) -> {
                suffixes.add(suffix);
                roles.add(role);
            });
            fireTableDataChanged();
        }

        void addRow() {
            suffixes.add("");
            roles.add(ModuleRole.UNKNOWN);
            fireTableRowsInserted(suffixes.size() - 1, suffixes.size() - 1);
        }

        void removeRow(int row) {
            suffixes.remove(row);
            roles.remove(row);
            fireTableRowsDeleted(row, row);
        }

        /** Builds a config, or {@code null} if any suffix is blank or duplicated. */
        SuffixConfig build() {
            Map<String, ModuleRole> map = new LinkedHashMap<>();
            for (int i = 0; i < suffixes.size(); i++) {
                String suffix = suffixes.get(i).trim();
                if (suffix.isEmpty() || map.containsKey(suffix)) {
                    return null;
                }
                map.put(suffix, roles.get(i));
            }
            return new SuffixConfig(map);
        }

        @Override
        public int getRowCount() {
            return suffixes.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return true;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 1 ? ModuleRole.class : String.class;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            return columnIndex == 0 ? suffixes.get(rowIndex) : roles.get(rowIndex);
        }

        @Override
        public void setValueAt(Object value, int rowIndex, int columnIndex) {
            if (columnIndex == 0) {
                suffixes.set(rowIndex, value == null ? "" : value.toString());
            } else if (value instanceof ModuleRole role) {
                roles.set(rowIndex, role);
            }
            fireTableCellUpdated(rowIndex, columnIndex);
        }
    }
}
