package com.componentinspector.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;

/**
 * A modal, resizable dialog that shows monospaced read-only text. Its initial size fits the
 * content so no scrollbar is needed, capped at 90% of the screen (a scrollbar appears beyond that).
 */
final class ScrollableTextDialog {

    private ScrollableTextDialog() {
    }

    static void show(Component parent, String title, String text) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, area.getFont().getSize()));
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(preferredViewport(area, text));

        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(true);
        dialog.getContentPane().add(scroll, BorderLayout.CENTER);

        JButton copy = new JButton("Copy");
        copy.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(text), null));
        JButton close = new JButton("Close");
        close.addActionListener(e -> dialog.dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(copy);
        south.add(close);
        dialog.getContentPane().add(south, BorderLayout.SOUTH);

        dialog.pack();
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        dialog.setSize(Math.min(dialog.getWidth(), (int) (screen.width * 0.9)),
                Math.min(dialog.getHeight(), (int) (screen.height * 0.85)));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private static Dimension preferredViewport(JTextArea area, String text) {
        FontMetrics fm = area.getFontMetrics(area.getFont());
        String[] lines = text.isEmpty() ? new String[]{""} : text.split("\n", -1);
        int widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, fm.stringWidth(line));
        }
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int maxWidth = (int) (screen.width * 0.9);
        int maxHeight = (int) (screen.height * 0.8);
        int width = Math.min(Math.max(widest + 60, 360), maxWidth);
        int height = Math.min(lines.length * fm.getHeight() + 24, maxHeight);
        return new Dimension(width, height);
    }
}
