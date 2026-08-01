package com.componentinspector.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Modal editor for the set of source-set names treated as test source sets (one per line).
 * Their configurations (e.g. {@code integrationTestImplementation}) are then recognised as
 * test dependencies.
 */
final class TestSourceSetsDialog extends JDialog {

    private final JTextArea textArea = new JTextArea();
    private Set<String> result;

    private TestSourceSetsDialog(Frame owner, Set<String> current) {
        super(owner, "Test source sets", true);

        textArea.setText(String.join("\n", current));
        JLabel hint = new JLabel("<html>One source-set name per line (e.g. <b>test</b>, "
                + "<b>integrationTest</b>). A dependency counts as a test dependency when its "
                + "configuration starts with one of these names.</html>");
        hint.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JButton ok = new JButton("OK");
        ok.addActionListener(e -> {
            result = parseLines();
            dispose();
        });
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(ok);
        buttons.add(cancel);

        add(hint, BorderLayout.NORTH);
        add(new JScrollPane(textArea), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(380, 300);
        setLocationRelativeTo(owner);
    }

    private Set<String> parseLines() {
        Set<String> names = new LinkedHashSet<>();
        for (String line : textArea.getText().split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                names.add(trimmed);
            }
        }
        if (names.isEmpty()) {
            names.add("test"); // never leave the project with no test source set
        }
        return names;
    }

    /** Shows the dialog; returns the edited names, or {@code null} if cancelled. */
    static Set<String> edit(Frame owner, Set<String> current) {
        TestSourceSetsDialog dialog = new TestSourceSetsDialog(owner, current);
        dialog.setVisible(true);
        return dialog.result;
    }
}
