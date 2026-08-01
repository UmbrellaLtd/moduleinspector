package com.componentinspector;

import com.componentinspector.ui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;

/**
 * Entry point for the Component Inspector Swing application.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        // Safety net on Linux: use client-side offscreen buffers instead of server-side X
        // pixmaps, which can fail with "OutOfMemoryError: Can't create offscreen surface"
        // under X pixmap pressure. Must be set before any AWT/Java2D class initializes.
        if (System.getProperty("sun.java2d.pmoffscreen") == null) {
            System.setProperty("sun.java2d.pmoffscreen", "false");
        }
        SwingUtilities.invokeLater(() -> {
            installLookAndFeel();
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
            if (args.length > 0) {
                frame.openProjectOnStartup(Path.of(args[0]));
            }
        });
    }

    /**
     * Installs a cross-platform look and feel (Nimbus, falling back to the default
     * cross-platform L&F). The native GTK L&F is deliberately avoided: its native
     * painting is unstable on Linux and can fail while rendering trees/tables.
     */
    private static void installLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // Keep whatever look and feel is already active.
        }
    }
}
