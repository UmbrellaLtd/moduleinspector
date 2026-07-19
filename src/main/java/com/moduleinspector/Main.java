package com.moduleinspector;

import com.moduleinspector.ui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;

/**
 * Entry point for the Module Inspector Swing application.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // fall back to the default look and feel
            }
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
            if (args.length > 0) {
                frame.openProjectOnStartup(Path.of(args[0]));
            }
        });
    }
}
