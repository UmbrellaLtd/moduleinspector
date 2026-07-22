package com.moduleinspector.ui;

import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.analysis.InspectionService;
import com.moduleinspector.config.AppConfig;
import com.moduleinspector.config.ConfigStore;
import com.moduleinspector.config.ProjectConfig;
import com.moduleinspector.config.ScanOptions;
import com.moduleinspector.config.SuffixConfig;

import javax.swing.BorderFactory;
import javax.swing.JCheckBoxMenuItem;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;

/** Main application window: menu-driven project selection with tabbed inspection views. */
public class MainFrame extends JFrame {

    private final ConfigStore configStore = new ConfigStore();
    private final AppConfig appConfig;
    private final InspectionService inspectionService = new InspectionService();

    private final ModuleDependencyPanel moduleDependencyPanel = new ModuleDependencyPanel(false);
    private final ModuleDependencyPanel reversedModuleDependencyPanel = new ModuleDependencyPanel(true);
    private final ModulesPanel modulesPanel = new ModulesPanel();
    private final ComponentGraphPanel componentGraphPanel = new ComponentGraphPanel();
    private final ComponentGraphPanel reversedComponentGraphPanel = new ComponentGraphPanel(true);
    private final CyclesPanel cyclesPanel = new CyclesPanel();
    private final ViolationsPanel violationsPanel = new ViolationsPanel();
    private final JLabel status = new JLabel("Open a Gradle project to begin.");
    private final JMenu recentMenu = new JMenu("Open Recent");
    private final JMenuItem rescanItem = new JMenuItem("Rescan");
    private final JMenuItem configureItem = new JMenuItem("Configure suffixes…");
    private final JMenuItem ignoreComponentsItem = new JMenuItem("Ignore components…");
    private final JCheckBoxMenuItem skipTestDepsItem =
            new JCheckBoxMenuItem("Skip test dependencies", true);
    private final JCheckBoxMenuItem skipTestHelpersItem =
            new JCheckBoxMenuItem("Skip test-helper modules", true);
    private final JMenuItem testSourceSetsItem = new JMenuItem("Test source sets…");

    private ProjectConfig currentProject;
    private final List<String> lastComponentNames = new ArrayList<>();

    public MainFrame() {
        super("Module Inspector");
        this.appConfig = configStore.load();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 640));
        setLocationByPlatform(true);

        setJMenuBar(buildMenuBar());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Module deps", moduleDependencyPanel);
        tabs.addTab("Reversed module deps", reversedModuleDependencyPanel);
        tabs.addTab("Components", modulesPanel);
        tabs.addTab("Component deps", componentGraphPanel);
        tabs.addTab("Reversed component deps", reversedComponentGraphPanel);
        tabs.addTab("Cycles", cyclesPanel);
        tabs.addTab("Violations", violationsPanel);
        add(tabs, BorderLayout.CENTER);

        status.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        add(status, BorderLayout.SOUTH);

        setActionsEnabled(false);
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
        ignoreComponentsItem.addActionListener(e -> configureIgnoredComponents());
        testSourceSetsItem.addActionListener(e -> configureTestSourceSets());
        JMenuItem importConfigItem = new JMenuItem("Import config…"); // always enabled
        importConfigItem.addActionListener(e -> importConfig());
        JMenuItem viewConfigItem = new JMenuItem("View config…"); // always enabled
        viewConfigItem.addActionListener(e -> viewConfig());
        project.add(rescanItem);
        project.add(configureItem);
        project.add(ignoreComponentsItem);
        project.add(testSourceSetsItem);
        project.addSeparator();
        project.add(importConfigItem);
        project.add(viewConfigItem);

        JMenu options = new JMenu("Options");
        skipTestDepsItem.addActionListener(e -> applyScanOptions());
        skipTestHelpersItem.addActionListener(e -> applyScanOptions());
        options.add(skipTestDepsItem);
        options.add(skipTestHelpersItem);

        bar.add(file);
        bar.add(project);
        bar.add(options);
        return bar;
    }

    /** Persists the checkbox state to the current project and re-scans with the new options. */
    private void applyScanOptions() {
        if (currentProject == null) {
            return;
        }
        // Preserve the configured test source sets when toggling the checkboxes.
        Set<String> testSourceSets = currentProject.scanOptions().testSourceSets();
        currentProject.setScanOptions(new ScanOptions(
                skipTestDepsItem.isSelected(), skipTestHelpersItem.isSelected(), testSourceSets));
        configStore.saveProject(currentProject);
        inspect(currentProject);
    }

    private void importConfig() {
        boolean configExists = configStore.hasStoredProjects();
        // The imported name is ignored: keep the existing name per root path (captured now).
        Map<String, String> existingNameByRoot = new HashMap<>();
        for (ProjectConfig project : appConfig.projects()) {
            existingNameByRoot.put(project.rootPath(), project.name());
        }
        ImportConfigDialog.open(this, configStore::parse, configExists, imported -> {
            appConfig.projects().clear();
            for (ProjectConfig project : imported.projects()) {
                String existing = existingNameByRoot.get(project.rootPath());
                if (existing != null) {
                    project.setName(existing);
                } else {
                    String derived = deriveName(project.rootPath());
                    if (derived != null) {
                        project.setName(derived);
                    }
                }
                appConfig.projects().add(project);
            }
            appConfig.setLastOpenedPath(imported.lastOpenedPath());
            configStore.saveAll(appConfig);
            rebuildRecentMenu();
            status.setText("Configuration imported: " + appConfig.projects().size()
                    + " project(s). Open one from File → Open Recent.");
        });
    }

    /** The project name derived from a root path (its last path segment). */
    private static String deriveName(String rootPath) {
        if (rootPath == null || rootPath.isBlank()) {
            return null;
        }
        Path fileName = Path.of(rootPath).getFileName();
        return fileName != null ? fileName.toString() : rootPath;
    }

    private void viewConfig() {
        ScrollableTextDialog.show(this, "Configuration — " + configStore.baseDir(),
                configStore.toJson(appConfig));
    }

    private void configureTestSourceSets() {
        if (currentProject == null) {
            return;
        }
        ScanOptions current = currentProject.scanOptions();
        Set<String> edited = TestSourceSetsDialog.edit(this, current.testSourceSets());
        if (edited != null) {
            currentProject.setScanOptions(new ScanOptions(
                    current.skipTestDependencies(), current.skipTestHelpers(), edited));
            configStore.saveProject(currentProject);
            inspect(currentProject);
        }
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
        configStore.saveProject(config);
        configStore.saveLastOpened(rootPath);
        rebuildRecentMenu();
        inspect(config);
    }

    private void inspect(ProjectConfig config) {
        this.currentProject = config;
        Path root = Path.of(config.rootPath());
        SuffixConfig suffixConfig = config.suffixConfig();
        ScanOptions options = config.scanOptions();
        Set<String> ignored = config.ignoredComponents();
        skipTestDepsItem.setSelected(options.skipTestDependencies());
        skipTestHelpersItem.setSelected(options.skipTestHelpers());
        status.setText("Scanning " + root + " …");
        setActionsEnabled(false);

        new SwingWorker<Inspection, Void>() {
            @Override
            protected Inspection doInBackground() throws Exception {
                return inspectionService.inspect(root, suffixConfig, options, ignored);
            }

            @Override
            protected void done() {
                try {
                    Inspection inspection = get();
                    lastComponentNames.clear();
                    inspection.model().components()
                            .forEach(c -> lastComponentNames.add(c.name()));
                    moduleDependencyPanel.update(inspection);
                    reversedModuleDependencyPanel.update(inspection);
                    modulesPanel.update(inspection);
                    componentGraphPanel.update(inspection);
                    reversedComponentGraphPanel.update(inspection);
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
                    setActionsEnabled(true);
                }
            }
        }.execute();
    }

    private void setActionsEnabled(boolean enabled) {
        rescanItem.setEnabled(enabled);
        configureItem.setEnabled(enabled);
        ignoreComponentsItem.setEnabled(enabled);
        skipTestDepsItem.setEnabled(enabled);
        skipTestHelpersItem.setEnabled(enabled);
        testSourceSetsItem.setEnabled(enabled);
    }

    private void configureIgnoredComponents() {
        if (currentProject == null) {
            return;
        }
        Set<String> edited = IgnoredComponentsDialog.edit(
                this, new LinkedHashSet<>(lastComponentNames), currentProject.ignoredComponents());
        if (edited != null) {
            currentProject.setIgnoredComponents(edited);
            configStore.saveProject(currentProject);
            inspect(currentProject);
        }
    }

    private void configureSuffixes() {
        if (currentProject == null) {
            return;
        }
        SuffixConfig edited = SuffixConfigDialog.edit(this, currentProject.suffixConfig());
        if (edited != null) {
            currentProject.setSuffixConfig(edited);
            configStore.saveProject(currentProject);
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
