package com.componentinspector.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Modal editor for the set of components excluded from cycle detection. Lists every
 * known component as a checkbox, pre-checking the currently ignored ones.
 */
final class IgnoredComponentsDialog extends JDialog {

    private final List<JCheckBox> checkBoxes = new ArrayList<>();
    private Set<String> result;

    private IgnoredComponentsDialog(Frame owner, Set<String> allComponents, Set<String> ignored) {
        super(owner, "Ignore components (for cycle detection)", true);

        // Union so any stale ignored names (no longer present) are still shown and editable.
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        names.addAll(allComponents);
        names.addAll(ignored);

        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        if (names.isEmpty()) {
            list.add(new JLabel("No components discovered yet."));
        }
        for (String name : names) {
            JCheckBox box = new JCheckBox(name, ignored.contains(name));
            box.setActionCommand(name);
            checkBoxes.add(box);
            list.add(box);
        }

        JScrollPane scroll = new JScrollPane(list,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        JLabel hint = new JLabel("Ignored components are excluded from cycle detection only; "
                + "they still appear in the other views.");
        hint.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        JButton ok = new JButton("OK");
        ok.addActionListener(e -> {
            result = collectChecked();
            dispose();
        });
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(ok);
        buttons.add(cancel);

        JPanel top = new JPanel(new BorderLayout());
        top.add(hint, BorderLayout.NORTH);
        top.add(Box.createVerticalStrut(0), BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(420, 420);
        setLocationRelativeTo(owner);
    }

    private Set<String> collectChecked() {
        Set<String> selected = new LinkedHashSet<>();
        for (JCheckBox box : checkBoxes) {
            if (box.isSelected()) {
                selected.add(box.getActionCommand());
            }
        }
        return selected;
    }

    /** Shows the dialog; returns the edited ignored set, or {@code null} if cancelled. */
    static Set<String> edit(Frame owner, Set<String> allComponents, Set<String> ignored) {
        IgnoredComponentsDialog dialog = new IgnoredComponentsDialog(owner, allComponents, ignored);
        dialog.setVisible(true);
        return dialog.result;
    }
}
