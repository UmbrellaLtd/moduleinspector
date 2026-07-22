package com.moduleinspector.ui;

import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.analysis.Violation;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Tabulates architectural-rule violations, most severe first. */
class ViolationsPanel extends JPanel {

    private final JLabel summary = new JLabel("No project loaded");
    private final ViolationTableModel tableModel = new ViolationTableModel();
    private final JTable table = new JTable(tableModel);

    ViolationsPanel() {
        super(new BorderLayout());
        summary.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        add(summary, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    void update(Inspection inspection) {
        List<Violation> violations = new ArrayList<>(inspection.violations());
        violations.sort(Comparator.comparing(Violation::severity));
        tableModel.setViolations(violations);

        long errors = violations.stream().filter(v -> v.severity() == Violation.Severity.ERROR).count();
        long warnings = violations.stream().filter(v -> v.severity() == Violation.Severity.WARNING).count();
        if (violations.isEmpty()) {
            summary.setText("No rule violations found.");
        } else {
            summary.setText(errors + " error(s), " + warnings + " warning(s).");
        }
    }

    private static final class ViolationTableModel extends AbstractTableModel {
        private final String[] columns = {"Severity", "Rule", "From", "To", "Message"};
        private List<Violation> rows = List.of();

        void setViolations(List<Violation> violations) {
            this.rows = violations;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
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
        public Object getValueAt(int rowIndex, int columnIndex) {
            Violation v = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> v.severity();
                case 1 -> v.rule();
                case 2 -> v.fromPath();
                case 3 -> v.toPath();
                case 4 -> v.rule().getDescription();
                default -> "";
            };
        }
    }
}
