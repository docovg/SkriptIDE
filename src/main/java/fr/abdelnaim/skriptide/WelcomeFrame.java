package fr.abdelnaim.skriptide;

import javax.swing.BorderFactory;
import javax.swing.AbstractAction;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;

public final class WelcomeFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final DefaultListModel<RecentProject> recentModel = new DefaultListModel<>();
    private final JList<RecentProject> recentList = new JList<>(recentModel);
    private final RecentProjectsStore recentProjectsStore;
    private final ProjectService projectService;
    private final Consumer<Path> openProject;
    private final EditorTheme theme;
    private SyntaxPalette lightPalette;
    private SyntaxPalette darkPalette;
    private SyntaxPalette palette;

    public WelcomeFrame(
            RecentProjectsStore recentProjectsStore,
            ProjectService projectService,
            Consumer<Path> openProject
    ) {
        super("Bienvenue dans Skript IDE");
        this.recentProjectsStore = recentProjectsStore;
        this.projectService = projectService;
        this.openProject = openProject;

        EditorPreferences preferences = new EditorPreferences();
        theme = preferences.loadTheme();
        lightPalette = preferences.loadPalette(EditorTheme.LIGHT);
        darkPalette = preferences.loadPalette(EditorTheme.DARK);
        palette = theme == EditorTheme.LIGHT ? lightPalette : darkPalette;

        configureWindow();
        setContentPane(createContent());
        configureRecentList();
        reloadProjects();
        ThemeManager.apply(theme, palette, this);
        applyCustomColors();
    }

    private void configureWindow() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(760, 500));
        setSize(900, 590);
        setLocationRelativeTo(null);
        setIconImages(AppIcon.windowIcons());
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(28, 30, 28, 30));
        root.add(createBrandPanel(), BorderLayout.WEST);
        root.add(createRecentPanel(), BorderLayout.CENTER);
        return root;
    }

    private JPanel createBrandPanel() {
        JLabel logo = new JLabel(AppIcon.welcomeIcon());
        logo.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel title = new JLabel("Skript IDE", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 30f));

        JLabel subtitle = new JLabel(
                "<html><div style='text-align:center'>Créez et gérez vos projets Skript</div></html>",
                SwingConstants.CENTER
        );
        subtitle.setForeground(UiTheme.of(theme).mutedForeground());

        UiTheme ui = UiTheme.of(theme);
        JButton newProjectButton = ModernUi.button("Nouveau projet", ui, true);
        newProjectButton.addActionListener(event -> createProject());

        JButton openProjectButton = ModernUi.button("Ouvrir un projet", ui, false);
        openProjectButton.addActionListener(event -> chooseProject());

        JPanel actions = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        constraints.insets = new Insets(5, 0, 5, 0);
        actions.add(newProjectButton, constraints);
        constraints.gridy = 1;
        actions.add(openProjectButton, constraints);

        JPanel brand = new JPanel(new GridBagLayout());
        brand.setPreferredSize(new Dimension(290, 0));
        brand.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 28));
        GridBagConstraints item = new GridBagConstraints();
        item.gridx = 0;
        item.weightx = 1;
        item.fill = GridBagConstraints.HORIZONTAL;
        item.insets = new Insets(5, 0, 5, 0);
        brand.add(logo, item);
        item.gridy = 1;
        brand.add(title, item);
        item.gridy = 2;
        brand.add(subtitle, item);
        item.gridy = 3;
        item.insets = new Insets(28, 20, 0, 20);
        brand.add(actions, item);
        return brand;
    }

    private JPanel createRecentPanel() {
        JLabel heading = new JLabel("Projets récents");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 20f));

        UiTheme ui = UiTheme.of(theme);
        JButton removeButton = ModernUi.button("Retirer de la liste", ui, false);
        removeButton.addActionListener(event -> removeSelectedProject());
        JButton openButton = ModernUi.button("Ouvrir", ui, true);
        openButton.addActionListener(event -> openSelectedProject());

        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        headerActions.add(openButton);
        headerActions.add(removeButton);

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        header.add(heading, BorderLayout.WEST);
        header.add(headerActions, BorderLayout.EAST);

        JScrollPane scrollPane = new JScrollPane(recentList);
        ModernUi.styleScrollPane(scrollPane, ui);

        JLabel hint = new JLabel("Double-cliquez sur un projet pour l’ouvrir.");
        hint.setForeground(ui.mutedForeground());
        hint.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, ui.border()),
                BorderFactory.createEmptyBorder(8, 30, 8, 0)
        ));
        panel.add(header, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(hint, BorderLayout.SOUTH);
        return panel;
    }

    private void configureRecentList() {
        recentList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        recentList.setFixedCellHeight(66);
        recentList.setCellRenderer(new RecentProjectRenderer());
        recentList.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        recentList.getInputMap().put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
                "openRecentProject"
        );
        recentList.getActionMap().put("openRecentProject", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                openSelectedProject();
            }
        });
        recentList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2) {
                    openSelectedProject();
                }
            }
        });
        recentList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                if (event.getKeyCode() == KeyEvent.VK_DELETE
                        || event.getKeyCode() == KeyEvent.VK_BACK_SPACE) {
                    removeSelectedProject();
                }
            }
        });
    }

    private void reloadProjects() {
        recentModel.clear();
        for (RecentProject project : recentProjectsStore.load()) {
            recentModel.addElement(project);
        }
        if (!recentModel.isEmpty()) {
            recentList.setSelectedIndex(0);
        }
    }

    private void createProject() {
        JFileChooser chooser = directoryChooser("Choisir l’emplacement du projet");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        String projectName = JOptionPane.showInputDialog(
                this,
                "Nom du projet :",
                "Nouveau projet Skript",
                JOptionPane.PLAIN_MESSAGE
        );
        if (projectName == null) {
            return;
        }

        try {
            Path project = projectService.create(
                    chooser.getSelectedFile().toPath(),
                    projectName
            );
            launchProject(project);
        } catch (IllegalArgumentException | IOException exception) {
            showError("Impossible de créer le projet.", exception);
        }
    }

    private void chooseProject() {
        JFileChooser chooser = directoryChooser("Ouvrir un projet Skript");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            launchProject(chooser.getSelectedFile().toPath());
        }
    }

    private JFileChooser directoryChooser(String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false);
        return chooser;
    }

    private void openSelectedProject() {
        RecentProject project = recentList.getSelectedValue();
        if (project != null) {
            launchProject(project.path());
        }
    }

    private void launchProject(Path project) {
        openProject.accept(project.toAbsolutePath().normalize());
    }

    private void removeSelectedProject() {
        RecentProject project = recentList.getSelectedValue();
        if (project == null) {
            return;
        }
        recentProjectsStore.remove(project.path());
        reloadProjects();
    }

    private void applyCustomColors() {
        recentList.setBackground(palette.background());
        recentList.setForeground(palette.color(SyntaxTokenType.NORMAL));
        recentList.setSelectionBackground(palette.selection());
        recentList.setSelectionForeground(palette.color(SyntaxTokenType.NORMAL));
    }

    void openPreferences() {
        ColorSettingsDialog dialog = new ColorSettingsDialog(
                this,
                lightPalette,
                darkPalette,
                theme,
                (newLightPalette, newDarkPalette) -> {
                    lightPalette = newLightPalette;
                    darkPalette = newDarkPalette;
                    EditorPreferences preferences = new EditorPreferences();
                    preferences.savePalette(EditorTheme.LIGHT, lightPalette);
                    preferences.savePalette(EditorTheme.DARK, darkPalette);
                    palette = theme == EditorTheme.LIGHT ? lightPalette : darkPalette;
                    ThemeManager.apply(theme, palette, this);
                    applyCustomColors();
                }
        );
        ThemeManager.apply(theme, palette, dialog);
        dialog.setVisible(true);
    }

    void showAboutDialog() {
        JOptionPane.showMessageDialog(
                this,
                """
                Skript IDE
                Environnement de développement pour Skript

                Java 17 • Version 1.0.0
                """,
                "À propos de Skript IDE",
                JOptionPane.INFORMATION_MESSAGE,
                AppIcon.aboutIcon()
        );
    }

    private void showError(String message, Exception exception) {
        JOptionPane.showMessageDialog(
                this,
                message + System.lineSeparator() + exception.getMessage(),
                "Erreur",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private final class RecentProjectRenderer extends DefaultListCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(
                JList<?> list,
                Object value,
                int index,
                boolean selected,
                boolean focused
        ) {
            JLabel label = (JLabel) super.getListCellRendererComponent(
                    list,
                    value,
                    index,
                    selected,
                    focused
            );
            RecentProject project = (RecentProject) value;
            label.setText(
                    "<html><b>" + escape(project.name()) + "</b><br>"
                            + "<span style='font-size:10px'>"
                            + escape(project.path().toString())
                            + "</span></html>"
            );
            label.setIcon(new javax.swing.ImageIcon(
                    AppIcon.windowIcons().get(1)
            ));
            label.setIconTextGap(12);
            label.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
            return label;
        }

        private String escape(String value) {
            return value.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;");
        }
    }
}
