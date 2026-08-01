package com.componentinspector.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Modal dialog for importing a configuration by pasting its JSON. On Save the JSON is parsed and,
 * when {@code confirmOverwrite} is set, the user is asked to confirm before the parsed value is
 * applied via the supplied callback.
 */
final class ImportConfigDialog {

    private ImportConfigDialog() {
    }

    static <T> void open(Frame owner, Function<String, T> parser,
            boolean confirmOverwrite, Consumer<T> onImport) {
        JDialog dialog = new JDialog(owner, "Import configuration", true);

        JTextArea area = new JTextArea();
        area.setLineWrap(false);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(560, 360));

        JLabel hint = new JLabel("Paste the configuration JSON below, then click Save.");
        hint.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        JButton save = new JButton("Save");
        save.addActionListener(e -> {
            T parsed;
            try {
                parsed = parser.apply(area.getText());
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(dialog, "Could not parse the JSON:\n" + ex.getMessage(),
                        "Invalid JSON", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (parsed == null) {
                JOptionPane.showMessageDialog(dialog, "The text is empty or is not a configuration.",
                        "Invalid JSON", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (confirmOverwrite) {
                int choice = JOptionPane.showConfirmDialog(dialog,
                        "A configuration already exists and will be overwritten.\nAre you sure?",
                        "Overwrite configuration?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            onImport.accept(parsed);
            dialog.dispose();
        });
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(save);
        buttons.add(cancel);

        dialog.add(hint, BorderLayout.NORTH);
        dialog.add(scroll, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setSize(600, 460);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
