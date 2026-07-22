package com.moduleinspector.ui;

import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.analysis.Violation;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.BorderLayout;
import java.awt.Component;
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

        sizeColumnsToContent();

        long errors = violations.stream().filter(v -> v.severity() == Violation.Severity.ERROR).count();
        long warnings = violations.stream().filter(v -> v.severity() == Violation.Severity.WARNING).count();
        if (violations.isEmpty()) {
            summary.setText("No rule violations found.");
        } else {
            summary.setText(errors + " error(s), " + warnings + " warning(s).");
        }
    }

    /**
     * Sizes each column to fit its header and cell content. Every column except the last
     * (Message) also gets a minimum width equal to its content width, so those columns always
     * show their full text; the Message column (via {@code AUTO_RESIZE_LAST_COLUMN}) grows to
     * fill spare width and is the only one squeezed when the window is too narrow.
     */
    private void sizeColumnsToContent() {
        int lastColumn = table.getColumnCount() - 1;
        for (int col = 0; col < table.getColumnCount(); col++) {
            TableColumn column = table.getColumnModel().getColumn(col);

            TableCellRenderer headerRenderer = column.getHeaderRenderer();
            if (headerRenderer == null) {
                headerRenderer = table.getTableHeader().getDefaultRenderer();
            }
            Component header = headerRenderer.getTableCellRendererComponent(
                    table, column.getHeaderValue(), false, false, -1, col);
            int width = header.getPreferredSize().width;

            for (int row = 0; row < table.getRowCount(); row++) {
                Component cell = table.prepareRenderer(table.getCellRenderer(row, col), row, col);
                width = Math.max(width, cell.getPreferredSize().width);
            }
            width += 10; // small padding beyond the exact text width
            column.setPreferredWidth(width);
            if (col != lastColumn) {
                column.setMinWidth(width); // keep the fixed columns fully visible
            }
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
