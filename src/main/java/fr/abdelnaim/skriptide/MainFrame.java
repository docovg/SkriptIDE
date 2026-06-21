package fr.abdelnaim.skriptide;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String APP_NAME = "Skript IDE";

    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel statusLabel = new JLabel("", SwingConstants.LEFT);
    private final JFileChooser fileChooser = new JFileChooser();
    private final SkriptHighlighter highlighter = new SkriptHighlighter();
    private final EditorPreferences preferences = new EditorPreferences();
    private final Map<EditorTab, JLabel> tabLabels = new IdentityHashMap<>();
    private final Path projectDirectory;
    private final Runnable returnToWelcome;
    private final ProjectSettingsStore settingsStore;
    private final AddonCatalogService addonService;
    private final ProjectIndex projectIndex;
    private final CompletionEngine completionEngine;
    private final CompileService compileService;
    private final CompilationPanel compilationPanel = new CompilationPanel();
    private final Timer indexRefreshTimer;
    private ProjectExplorerPanel projectExplorer;
    private ProjectSettings projectSettings;

    private SyntaxPalette lightPalette;
    private SyntaxPalette darkPalette;
    private EditorTheme currentTheme;
    private JRadioButtonMenuItem lightThemeItem;
    private JRadioButtonMenuItem darkThemeItem;

    public MainFrame(Path projectDirectory, Runnable returnToWelcome) {
        super(APP_NAME);
        this.projectDirectory = projectDirectory.toAbsolutePath().normalize();
        this.returnToWelcome = returnToWelcome;
        settingsStore = new ProjectSettingsStore(this.projectDirectory);
        addonService = new AddonCatalogService(this.projectDirectory);
        projectIndex = new ProjectIndex(this.projectDirectory);
        completionEngine = new CompletionEngine(projectIndex);
        compileService = new CompileService(this.projectDirectory);
        projectSettings = settingsStore.load();
        indexRefreshTimer = new Timer(350, event -> refreshProjectIndex());
        indexRefreshTimer.setRepeats(false);

        currentTheme = preferences.loadTheme();
        lightPalette = preferences.loadPalette(EditorTheme.LIGHT);
        darkPalette = preferences.loadPalette(EditorTheme.DARK);

        configureWindow();
        configureFileChooser();
        configureTabs();
        loadAddonConfiguration();

        setJMenuBar(createMenuBar());
        add(createWorkspace(), BorderLayout.CENTER);
        add(createStatusBar(), BorderLayout.SOUTH);

        openInitialProjectFile();
        applyTheme(currentTheme);
        updateActiveState();
    }

    private JSplitPane createWorkspace() {
        projectExplorer = new ProjectExplorerPanel(
                projectDirectory,
                this::openFile,
                this::projectStructureChanged,
                this::projectPathMoved,
                this::projectPathDeleted
        );
        JSplitPane horizontal = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                projectExplorer,
                tabs
        );
        horizontal.setDividerLocation(240);
        horizontal.setResizeWeight(0.0);

        JSplitPane vertical = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                horizontal,
                compilationPanel
        );
        vertical.setDividerLocation(535);
        vertical.setResizeWeight(0.82);
        return vertical;
    }

    private void configureWindow() {
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(680, 480));
        setSize(1000, 720);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        setIconImages(AppIcon.windowIcons());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                exitApplication();
            }
        });
    }

    private void configureFileChooser() {
        fileChooser.setAcceptAllFileFilterUsed(true);
        fileChooser.setMultiSelectionEnabled(true);
        fileChooser.setCurrentDirectory(projectDirectory.toFile());
        fileChooser.addChoosableFileFilter(
                new FileNameExtensionFilter("Fichiers Skript (*.sk)", "sk")
        );
        fileChooser.addChoosableFileFilter(
                new FileNameExtensionFilter("Fichiers texte (*.txt)", "txt")
        );
    }

    private void configureTabs() {
        tabs.setTabLayoutPolicy(JTabbedPane.WRAP_TAB_LAYOUT);
        tabs.addChangeListener(event -> updateActiveState());
        tabs.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (!SwingUtilities.isMiddleMouseButton(event)) {
                    return;
                }
                int index = tabs.indexAtLocation(event.getX(), event.getY());
                if (index >= 0) {
                    closeTab((EditorTab) tabs.getComponentAt(index), true);
                }
            }
        });
    }

    private JMenuBar createMenuBar() {
        int shortcutKey = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenu fileMenu = new JMenu("Fichier");
        fileMenu.add(createMenuItem(
                "Nouveau",
                KeyStroke.getKeyStroke(KeyEvent.VK_N, shortcutKey),
                this::createUntitledTab
        ));
        fileMenu.add(createMenuItem(
                "Ouvrir…",
                KeyStroke.getKeyStroke(KeyEvent.VK_O, shortcutKey),
                this::openFiles
        ));
        fileMenu.addSeparator();
        fileMenu.add(createMenuItem(
                "Enregistrer",
                KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcutKey),
                this::saveActiveFile
        ));
        fileMenu.add(createMenuItem(
                "Enregistrer sous…",
                KeyStroke.getKeyStroke(
                        KeyEvent.VK_S,
                        shortcutKey | InputEvent.SHIFT_DOWN_MASK
                ),
                this::saveActiveFileAs
        ));
        fileMenu.addSeparator();
        fileMenu.add(createMenuItem(
                "Fermer l’onglet",
                KeyStroke.getKeyStroke(KeyEvent.VK_W, shortcutKey),
                this::closeActiveTab
        ));
        fileMenu.addSeparator();
        fileMenu.add(createMenuItem(
                "Fermer le projet",
                KeyStroke.getKeyStroke(
                        KeyEvent.VK_W,
                        shortcutKey | InputEvent.SHIFT_DOWN_MASK
                ),
                this::closeProject
        ));
        fileMenu.addSeparator();
        fileMenu.add(createMenuItem("Quitter", null, this::exitApplication));

        JMenu editMenu = new JMenu("Édition");
        editMenu.add(createMenuItem(
                "Annuler",
                KeyStroke.getKeyStroke(KeyEvent.VK_Z, shortcutKey),
                () -> activeTab().undo()
        ));
        editMenu.add(createMenuItem(
                "Rétablir",
                KeyStroke.getKeyStroke(
                        KeyEvent.VK_Z,
                        shortcutKey | InputEvent.SHIFT_DOWN_MASK
                ),
                () -> activeTab().redo()
        ));
        editMenu.addSeparator();
        editMenu.add(createMenuItem(
                "Couper",
                KeyStroke.getKeyStroke(KeyEvent.VK_X, shortcutKey),
                () -> activeTab().editor().cut()
        ));
        editMenu.add(createMenuItem(
                "Copier",
                KeyStroke.getKeyStroke(KeyEvent.VK_C, shortcutKey),
                () -> activeTab().editor().copy()
        ));
        editMenu.add(createMenuItem(
                "Coller",
                KeyStroke.getKeyStroke(KeyEvent.VK_V, shortcutKey),
                () -> activeTab().editor().paste()
        ));
        editMenu.addSeparator();
        editMenu.add(createMenuItem(
                "Tout sélectionner",
                KeyStroke.getKeyStroke(KeyEvent.VK_A, shortcutKey),
                () -> activeTab().editor().selectAll()
        ));

        JMenu viewMenu = new JMenu("Affichage");
        JMenu themeMenu = new JMenu("Thème");
        lightThemeItem = new JRadioButtonMenuItem("Clair");
        darkThemeItem = new JRadioButtonMenuItem("Sombre");
        ButtonGroup themeGroup = new ButtonGroup();
        themeGroup.add(lightThemeItem);
        themeGroup.add(darkThemeItem);
        lightThemeItem.addActionListener(event -> applyTheme(EditorTheme.LIGHT));
        darkThemeItem.addActionListener(event -> applyTheme(EditorTheme.DARK));
        themeMenu.add(lightThemeItem);
        themeMenu.add(darkThemeItem);

        viewMenu.add(themeMenu);
        viewMenu.addSeparator();
        viewMenu.add(createMenuItem(
                "Couleurs de la syntaxe…",
                null,
                this::openColorSettings
        ));

        JMenu projectMenu = new JMenu("Projet");
        projectMenu.add(createMenuItem(
                "Paramètres du projet…",
                KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, shortcutKey),
                this::openProjectSettings
        ));
        projectMenu.add(createMenuItem(
                "Actualiser l’index",
                null,
                this::projectStructureChanged
        ));

        JMenu buildMenu = new JMenu("Compilation");
        buildMenu.add(createMenuItem(
                "Compiler le projet",
                KeyStroke.getKeyStroke(KeyEvent.VK_B, shortcutKey),
                this::compileProject
        ));

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(fileMenu);
        menuBar.add(editMenu);
        menuBar.add(projectMenu);
        menuBar.add(buildMenu);
        menuBar.add(viewMenu);
        return menuBar;
    }

    private JMenuItem createMenuItem(String text, KeyStroke shortcut, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        if (shortcut != null) {
            item.setAccelerator(shortcut);
        }
        item.addActionListener(event -> action.run());
        return item;
    }

    private JPanel createStatusBar() {
        UiTheme ui = UiTheme.of(currentTheme);
        statusLabel.setFont(statusLabel.getFont().deriveFont(11f));
        statusLabel.setForeground(ui.mutedForeground());

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                ModernUi.topBorder(ui),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)
        ));
        bar.add(statusLabel, BorderLayout.WEST);
        return bar;
    }

    private void createUntitledTab() {
        EditorTab tab = createEditorTab();
        tab.loadUntitled();
        addTab(tab);
    }

    private void openInitialProjectFile() {
        Path mainScript = projectDirectory.resolve("main.sk");
        if (Files.isRegularFile(mainScript)) {
            openFile(mainScript);
            return;
        }

        try (Stream<Path> files = Files.walk(projectDirectory, 4)) {
            Path firstScript = files
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".sk"))
                    .sorted()
                    .findFirst()
                    .orElse(null);
            if (firstScript != null) {
                openFile(firstScript);
                return;
            }
        } catch (IOException exception) {
            showError("Impossible de parcourir le projet.", exception);
        }
        createUntitledTab();
    }

    private EditorTab createEditorTab() {
        return new EditorTab(
                highlighter,
                completionEngine,
                this::activePalette,
                this::editorStateChanged
        );
    }

    private void addTab(EditorTab tab) {
        tabs.addTab(tab.displayName(), tab);
        int index = tabs.indexOfComponent(tab);
        tabs.setTabComponentAt(index, createTabHeader(tab));
        tabs.setSelectedComponent(tab);
        installFileDrop(tab);
        tab.applyPalette(activePalette());
        tab.requestFocusInEditor();
        updateActiveState();
    }

    private void installFileDrop(EditorTab tab) {
        javax.swing.TransferHandler handler = new javax.swing.TransferHandler() {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean canImport(TransferSupport support) {
                return support.isDataFlavorSupported(
                        java.awt.datatransfer.DataFlavor.javaFileListFlavor
                );
            }

            @Override
            @SuppressWarnings("unchecked")
            public boolean importData(TransferSupport support) {
                if (!canImport(support)) {
                    return false;
                }
                try {
                    List<java.io.File> files = (List<java.io.File>) support
                            .getTransferable()
                            .getTransferData(
                                    java.awt.datatransfer.DataFlavor.javaFileListFlavor
                            );
                    List<Path> imported = projectExplorer.importExternalFiles(
                            files.stream().map(java.io.File::toPath).toList()
                    );
                    imported.stream()
                            .filter(Files::isRegularFile)
                            .forEach(MainFrame.this::openFile);
                    return true;
                } catch (Exception exception) {
                    JOptionPane.showMessageDialog(
                            MainFrame.this,
                            exception.getMessage(),
                            "Erreur d’import",
                            JOptionPane.ERROR_MESSAGE
                    );
                    return false;
                }
            }
        };
        tab.setTransferHandler(handler);
    }

    private JPanel createTabHeader(EditorTab tab) {
        JLabel label = new JLabel(tab.displayName());
        tabLabels.put(tab, label);

        JButton closeButton = new JButton("×");
        closeButton.putClientProperty("ui.plain", Boolean.TRUE);
        closeButton.setFont(closeButton.getFont().deriveFont(Font.PLAIN, 16f));
        closeButton.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 4));
        closeButton.setContentAreaFilled(false);
        closeButton.setBorderPainted(false);
        closeButton.setFocusPainted(false);
        closeButton.setFocusable(false);
        closeButton.setToolTipText("Fermer");
        closeButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeButton.addActionListener(event -> closeTab(tab, true));

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
        header.setOpaque(false);
        header.add(label);
        header.add(closeButton);
        java.awt.event.MouseAdapter middleClick = new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (SwingUtilities.isMiddleMouseButton(event)) {
                    closeTab(tab, true);
                }
            }
        };
        header.addMouseListener(middleClick);
        label.addMouseListener(middleClick);
        closeButton.addMouseListener(middleClick);
        return header;
    }

    private void openFiles() {
        if (fileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File[] selectedFiles = fileChooser.getSelectedFiles();
        if (selectedFiles.length == 0 && fileChooser.getSelectedFile() != null) {
            selectedFiles = new java.io.File[]{fileChooser.getSelectedFile()};
        }

        for (java.io.File selectedFile : selectedFiles) {
            openFile(selectedFile.toPath());
        }
    }

    private void openFile(Path file) {
        Path normalizedFile = file.toAbsolutePath().normalize();
        EditorTab existing = findTab(normalizedFile);
        if (existing != null) {
            tabs.setSelectedComponent(existing);
            existing.requestFocusInEditor();
            return;
        }

        try {
            EditorTab tab = createEditorTab();
            tab.load(
                    normalizedFile,
                    Files.readString(normalizedFile, StandardCharsets.UTF_8)
            );
            addTab(tab);
        } catch (IOException exception) {
            showError("Impossible d'ouvrir le fichier.", exception);
        }
    }

    private EditorTab findTab(Path file) {
        for (int index = 0; index < tabs.getTabCount(); index++) {
            EditorTab tab = (EditorTab) tabs.getComponentAt(index);
            if (file.equals(tab.file())) {
                return tab;
            }
        }
        return null;
    }

    private void saveActiveFile() {
        saveFile(activeTab());
    }

    private boolean saveFile(EditorTab tab) {
        if (tab.file() == null) {
            return saveFileAs(tab);
        }
        return writeFile(tab);
    }

    private void saveActiveFileAs() {
        saveFileAs(activeTab());
    }

    private boolean saveFileAs(EditorTab tab) {
        fileChooser.setMultiSelectionEnabled(false);
        int result = fileChooser.showSaveDialog(this);
        fileChooser.setMultiSelectionEnabled(true);
        if (result != JFileChooser.APPROVE_OPTION) {
            return false;
        }

        Path selectedFile = fileChooser.getSelectedFile().toPath();
        if (!selectedFile.getFileName().toString().contains(".")) {
            selectedFile = selectedFile.resolveSibling(selectedFile.getFileName() + ".sk");
        }
        selectedFile = selectedFile.toAbsolutePath().normalize();

        EditorTab existing = findTab(selectedFile);
        if (existing != null && existing != tab) {
            JOptionPane.showMessageDialog(
                    this,
                    "Ce fichier est déjà ouvert dans un autre onglet.",
                    "Fichier déjà ouvert",
                    JOptionPane.WARNING_MESSAGE
            );
            return false;
        }

        if (Files.exists(selectedFile) && !selectedFile.equals(tab.file())) {
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Ce fichier existe déjà. Voulez-vous le remplacer ?",
                    "Confirmer le remplacement",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (choice != JOptionPane.YES_OPTION) {
                return false;
            }
        }

        tab.setFile(selectedFile);
        return writeFile(tab);
    }

    private boolean writeFile(EditorTab tab) {
        try {
            Files.writeString(tab.file(), tab.text(), StandardCharsets.UTF_8);
            tab.markSaved();
            scheduleIndexRefresh();
            updateActiveState();
            return true;
        } catch (IOException exception) {
            showError("Impossible d'enregistrer le fichier.", exception);
            return false;
        }
    }

    private void closeActiveTab() {
        closeTab(activeTab(), true);
    }

    private boolean closeTab(EditorTab tab, boolean createReplacement) {
        if (!confirmClose(tab)) {
            return false;
        }

        tab.stopPendingWork();
        tabLabels.remove(tab);
        tabs.remove(tab);
        if (createReplacement && tabs.getTabCount() == 0) {
            createUntitledTab();
        }
        updateActiveState();
        return true;
    }

    private boolean confirmClose(EditorTab tab) {
        if (!tab.isModified()) {
            return true;
        }

        tabs.setSelectedComponent(tab);
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Le fichier « " + tab.displayName()
                        + " » a été modifié. Voulez-vous l'enregistrer ?",
                "Modifications non enregistrées",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (choice == JOptionPane.CANCEL_OPTION || choice == JOptionPane.CLOSED_OPTION) {
            return false;
        }
        return choice != JOptionPane.YES_OPTION || saveFile(tab);
    }

    void requestExit() {
        exitApplication();
    }

    void openPreferences() {
        openProjectSettings();
    }

    void showAboutDialog() {
        JOptionPane.showMessageDialog(
                this,
                """
                Skript IDE
                Éditeur de fichiers Skript

                Java 17 • Version 1.0.0
                """,
                "À propos de Skript IDE",
                JOptionPane.INFORMATION_MESSAGE,
                AppIcon.aboutIcon()
        );
    }

    private void exitApplication() {
        if (closeAllTabs()) {
            projectExplorer.dispose();
            dispose();
        }
    }

    private void closeProject() {
        if (closeAllTabs()) {
            projectExplorer.dispose();
            dispose();
            returnToWelcome.run();
        }
    }

    private boolean closeAllTabs() {
        while (tabs.getTabCount() > 0) {
            EditorTab tab = (EditorTab) tabs.getComponentAt(0);
            if (!closeTab(tab, false)) {
                return false;
            }
        }
        return true;
    }

    private void applyTheme(EditorTheme theme) {
        currentTheme = theme;
        preferences.saveTheme(theme);
        SyntaxPalette palette = activePalette();

        ThemeManager.apply(theme, palette, this);
        for (int index = 0; index < tabs.getTabCount(); index++) {
            ((EditorTab) tabs.getComponentAt(index)).applyPalette(palette);
        }
        lightThemeItem.setSelected(theme == EditorTheme.LIGHT);
        darkThemeItem.setSelected(theme == EditorTheme.DARK);
        repaint();
    }

    private void openColorSettings() {
        ColorSettingsDialog dialog = new ColorSettingsDialog(
                this,
                lightPalette,
                darkPalette,
                currentTheme,
                (newLightPalette, newDarkPalette) -> {
                    lightPalette = newLightPalette;
                    darkPalette = newDarkPalette;
                    preferences.savePalette(EditorTheme.LIGHT, lightPalette);
                    preferences.savePalette(EditorTheme.DARK, darkPalette);
                    applyTheme(currentTheme);
                }
        );
        ThemeManager.apply(currentTheme, activePalette(), dialog);
        dialog.setVisible(true);
    }

    private void openProjectSettings() {
        ProjectSettingsDialog dialog = new ProjectSettingsDialog(
                this,
                projectDirectory,
                settingsStore,
                addonService,
                settings -> {
                    projectSettings = settings;
                    loadAddonConfiguration();
                    scheduleIndexRefresh();
                    projectExplorer.refresh();
                }
        );
        ThemeManager.apply(currentTheme, activePalette(), dialog);
        dialog.setVisible(true);
    }

    private void loadAddonConfiguration() {
        List<AddonCatalog> catalogs = addonService.load(projectSettings);
        completionEngine.setAddons(catalogs);
        highlighter.setAddonSyntaxes(catalogs.stream()
                .filter(AddonCatalog::enabled)
                .flatMap(catalog -> catalog.syntaxes().stream())
                .toList());
        for (int index = 0; index < tabs.getTabCount(); index++) {
            ((EditorTab) tabs.getComponentAt(index)).highlight();
        }
    }

    private void compileProject() {
        for (int index = 0; index < tabs.getTabCount(); index++) {
            EditorTab tab = (EditorTab) tabs.getComponentAt(index);
            if (tab.isModified() && !saveFile(tab)) {
                return;
            }
        }
        CompileProfile profile = projectSettings.compileProfiles().stream()
                .filter(candidate -> candidate.name().equals(projectSettings.activeCompileProfile()))
                .findFirst()
                .orElseGet(CompileProfile::defaults);
        CompileResult result = compileService.compile(profile);
        compilationPanel.showResult(result, projectDirectory);
        projectExplorer.refresh();
    }

    private void editorStateChanged() {
        EditorTab active = activeTab();
        if (active != null) {
            projectIndex.updateDocument(active.file(), active.text());
        }
        updateActiveState();
        scheduleIndexRefresh();
    }

    private void projectStructureChanged() {
        projectExplorer.refresh();
        scheduleIndexRefresh();
    }

    private void projectPathMoved(Path source, Path destination) {
        Path normalizedSource = source.toAbsolutePath().normalize();
        Path normalizedDestination = destination.toAbsolutePath().normalize();
        for (int index = 0; index < tabs.getTabCount(); index++) {
            EditorTab tab = (EditorTab) tabs.getComponentAt(index);
            Path file = tab.file();
            if (file == null) {
                continue;
            }
            Path normalizedFile = file.toAbsolutePath().normalize();
            if (normalizedFile.equals(normalizedSource)
                    || normalizedFile.startsWith(normalizedSource)) {
                Path relative = normalizedSource.equals(normalizedFile)
                        ? Path.of("")
                        : normalizedSource.relativize(normalizedFile);
                tab.setFile(normalizedDestination.resolve(relative).normalize());
            }
        }
        updateActiveState();
    }

    private void projectPathDeleted(Path deletedPath) {
        Path normalizedDeleted = deletedPath.toAbsolutePath().normalize();
        List<EditorTab> affected = new java.util.ArrayList<>();
        for (int index = 0; index < tabs.getTabCount(); index++) {
            EditorTab tab = (EditorTab) tabs.getComponentAt(index);
            Path file = tab.file();
            if (file != null) {
                Path normalizedFile = file.toAbsolutePath().normalize();
                if (normalizedFile.equals(normalizedDeleted)
                        || normalizedFile.startsWith(normalizedDeleted)) {
                    affected.add(tab);
                }
            }
        }
        for (EditorTab tab : affected) {
            if (tab.isModified()) {
                tab.detachFromDeletedFile();
            } else {
                closeTab(tab, false);
            }
        }
        if (tabs.getTabCount() == 0) {
            createUntitledTab();
        }
    }

    private void scheduleIndexRefresh() {
        indexRefreshTimer.restart();
    }

    private void refreshProjectIndex() {
        Thread worker = new Thread(() -> {
            projectIndex.refresh();
            SwingUtilities.invokeLater(() -> statusLabel.setToolTipText(
                    projectIndex.symbols().size() + " symbole(s) indexé(s)"
            ));
        }, "skript-project-index");
        worker.setDaemon(true);
        worker.start();
    }

    private SyntaxPalette activePalette() {
        return currentTheme == EditorTheme.LIGHT ? lightPalette : darkPalette;
    }

    private EditorTab activeTab() {
        return (EditorTab) tabs.getSelectedComponent();
    }

    private void updateActiveState() {
        EditorTab active = activeTab();
        if (active == null) {
            setTitle(projectName() + " — " + APP_NAME);
            statusLabel.setText("");
            return;
        }

        for (int index = 0; index < tabs.getTabCount(); index++) {
            EditorTab tab = (EditorTab) tabs.getComponentAt(index);
            JLabel label = tabLabels.get(tab);
            if (label != null) {
                label.setText((tab.isModified() ? "● " : "") + tab.displayName());
            }
        }

        setTitle(
                (active.isModified() ? "* " : "")
                        + active.displayName() + " — "
                        + projectName() + " — " + APP_NAME
        );

        LineStatistics statistics = active.lineStatistics();
        statusLabel.setText(
                "Ln " + active.currentLine()
                        + ", Col " + active.currentColumn()
                        + "   •   Lignes " + statistics.totalLines()
                        + "   •   Code " + statistics.codeLines()
                        + (active.file() == null ? "" : "   •   " + active.file())
        );
    }

    private String projectName() {
        Path fileName = projectDirectory.getFileName();
        return fileName == null ? projectDirectory.toString() : fileName.toString();
    }

    private void showError(String message, IOException exception) {
        JOptionPane.showMessageDialog(
                this,
                message + System.lineSeparator() + exception.getMessage(),
                "Erreur",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
