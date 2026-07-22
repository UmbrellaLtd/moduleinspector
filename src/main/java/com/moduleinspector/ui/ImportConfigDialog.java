package com.moduleinspector.ui;

import com.moduleinspector.config.AppConfig;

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
 * Modal dialog for importing an application configuration by pasting its JSON. On Save the JSON is
 * parsed; if a configuration already exists the user is asked to confirm the overwrite before the
 * imported configuration is applied via the supplied callback.
 */
final class ImportConfigDialog extends JDialog {

    private ImportConfigDialog(Frame owner, Function<String, AppConfig> parser,
            boolean configExists, Consumer<AppConfig> onImport) {
        super(owner, "Import configuration", true);

        JTextArea area = new JTextArea();
        area.setLineWrap(false);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(560, 360));

        JLabel hint = new JLabel("Paste the configuration JSON below, then click Save.");
        hint.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        JButton save = new JButton("Save");
        save.addActionListener(e -> {
            AppConfig parsed;
            try {
                parsed = parser.apply(area.getText());
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this, "Could not parse the JSON:\n" + ex.getMessage(),
                        "Invalid JSON", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (parsed == null) {
                JOptionPane.showMessageDialog(this, "The text is empty or is not a configuration.",
                        "Invalid JSON", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (configExists) {
                int choice = JOptionPane.showConfirmDialog(this,
                        "A configuration already exists and will be overwritten.\nAre you sure?",
                        "Overwrite configuration?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            onImport.accept(parsed);
            dispose();
        });
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(save);
        buttons.add(cancel);

        add(hint, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(600, 460);
        setLocationRelativeTo(owner);
    }

    static void open(Frame owner, Function<String, AppConfig> parser,
            boolean configExists, Consumer<AppConfig> onImport) {
        new ImportConfigDialog(owner, parser, configExists, onImport).setVisible(true);
    }
}
