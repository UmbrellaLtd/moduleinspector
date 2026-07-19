package com.moduleinspector.ui;

import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.analysis.InspectionService;
import com.moduleinspector.config.AppConfig;
import com.moduleinspector.config.ConfigStore;
import com.moduleinspector.config.ProjectConfig;
import com.moduleinspector.config.SuffixConfig;

import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Main application window: menu-driven project selection with tabbed inspection views. */
public class MainFrame extends JFrame {

    private final ConfigStore configStore = new ConfigStore();
    private final AppConfig appConfig;
    private final InspectionService inspectionService = new InspectionService();

    private final ModulesPanel modulesPanel = new ModulesPanel();
    private final ComponentGraphPanel componentGraphPanel = new ComponentGraphPanel();
    private final CyclesPanel cyclesPanel = new CyclesPanel();
    private final ViolationsPanel violationsPanel = new ViolationsPanel();
    private final JLabel status = new JLabel("Open a Gradle project to begin.");
    private final JMenu recentMenu = new JMenu("Open Recent");
    private final JMenuItem rescanItem = new JMenuItem("Rescan");
    private final JMenuItem configureItem = new JMenuItem("Configure suffixes…");

    private ProjectConfig currentProject;

    public MainFrame() {
        super("Module Inspector");
        this.appConfig = configStore.load();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 640));
        setLocationByPlatform(true);

        setJMenuBar(buildMenuBar());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Modules", modulesPanel);
        tabs.addTab("Component graph", componentGraphPanel);
        tabs.addTab("Cycles", cyclesPanel);
        tabs.addTab("Violations", violationsPanel);
        add(tabs, BorderLayout.CENTER);

        status.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        add(status, BorderLayout.SOUTH);

        rescanItem.setEnabled(false);
        configureItem.setEnabled(false);
        rebuildRecentMenu();
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu file = new JMenu("File");
        JMenuItem open = new JMenuItem("Open Project…");
        open.addActionListener(e -> chooseAndOpen());
        JMenuItem exit = new JMenuItem("Exit");
        exit.addActionListener(e -> dispose());
        file.add(open);
        file.add(recentMenu);
        file.addSeparator();
        file.add(exit);

        JMenu project = new JMenu("Project");
        rescanItem.addActionListener(e -> {
            if (currentProject != null) {
                inspect(currentProject);
            }
        });
        configureItem.addActionListener(e -> configureSuffixes());
        project.add(rescanItem);
        project.add(configureItem);

        bar.add(file);
        bar.add(project);
        return bar;
    }

    /** Opens the given project directory on startup, e.g. when a path is passed on the command line. */
    public void openProjectOnStartup(Path root) {
        if (root != null && root.toFile().isDirectory()) {
            openPath(root);
        }
    }

    private void chooseAndOpen() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("Select the root of the Gradle project to inspect");
        if (appConfig.lastOpenedPath() != null) {
            File last = new File(appConfig.lastOpenedPath());
            if (last.isDirectory()) {
                chooser.setCurrentDirectory(last.getParentFile());
                chooser.setSelectedFile(last);
            }
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            openPath(chooser.getSelectedFile().toPath());
        }
    }

    private void openPath(Path root) {
        String rootPath = root.toAbsolutePath().toString();
        ProjectConfig config = appConfig.findByRoot(rootPath);
        if (config == null) {
            config = ProjectConfig.forNewProject(root.getFileName().toString(), rootPath);
            appConfig.put(config);
        }
        appConfig.setLastOpenedPath(rootPath);
        configStore.save(appConfig);
        rebuildRecentMenu();
        inspect(config);
    }

    private void inspect(ProjectConfig config) {
        this.currentProject = config;
        Path root = Path.of(config.rootPath());
        SuffixConfig suffixConfig = config.suffixConfig();
        status.setText("Scanning " + root + " …");
        rescanItem.setEnabled(false);
        configureItem.setEnabled(false);

        new SwingWorker<Inspection, Void>() {
            @Override
            protected Inspection doInBackground() throws Exception {
                return inspectionService.inspect(root, suffixConfig);
            }

            @Override
            protected void done() {
                try {
                    Inspection inspection = get();
                    modulesPanel.update(inspection);
                    componentGraphPanel.update(inspection);
                    cyclesPanel.update(inspection);
                    violationsPanel.update(inspection);
                    setTitle("Module Inspector — " + config.name());
                    status.setText(inspection.model().modules().size() + " modules, "
                            + inspection.model().components().size() + " components, "
                            + inspection.cycles().size() + " cycle(s), "
                            + inspection.violations().size() + " violation(s).");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    status.setText("Scan failed: " + cause.getMessage());
                    JOptionPane.showMessageDialog(MainFrame.this,
                            cause.getMessage(), "Scan failed", JOptionPane.ERROR_MESSAGE);
                } finally {
                    rescanItem.setEnabled(true);
                    configureItem.setEnabled(true);
                }
            }
        }.execute();
    }

    private void configureSuffixes() {
        if (currentProject == null) {
            return;
        }
        SuffixConfig edited = SuffixConfigDialog.edit(this, currentProject.suffixConfig());
        if (edited != null) {
            currentProject.setSuffixConfig(edited);
            configStore.save(appConfig);
            inspect(currentProject);
        }
    }

    private void rebuildRecentMenu() {
        recentMenu.removeAll();
        List<ProjectConfig> projects = appConfig.projects();
        if (projects.isEmpty()) {
            JMenuItem none = new JMenuItem("(none)");
            none.setEnabled(false);
            recentMenu.add(none);
            return;
        }
        for (ProjectConfig project : projects) {
            JMenuItem item = new JMenuItem(project.name() + "  —  " + project.rootPath());
            item.addActionListener(e -> {
                Path root = Path.of(project.rootPath());
                if (root.toFile().isDirectory()) {
                    openPath(root);
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Project directory no longer exists:\n" + project.rootPath(),
                            "Not found", JOptionPane.WARNING_MESSAGE);
                }
            });
            recentMenu.add(item);
        }
    }
}
