package fr.abdelnaim.skriptide;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class ProjectSettingsDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final Path projectDirectory;
    private final ProjectSettingsStore settingsStore;
    private final AddonCatalogService addonService;
    private final Consumer<ProjectSettings> onApply;
    private final DefaultListModel<AddonCatalog> addonModel = new DefaultListModel<>();
    private final JList<AddonCatalog> addonList = new JList<>(addonModel);
    private final DefaultListModel<CompileProfile> profileModel = new DefaultListModel<>();
    private final JList<CompileProfile> profileList = new JList<>(profileModel);
    private final JComboBox<CompileMethod> method = new JComboBox<>(CompileMethod.values());
    private final JTextField outputDirectory = new JTextField();
    private final JTextField outputFile = new JTextField();
    private final DefaultListModel<String> includedModel = new DefaultListModel<>();
    private final DefaultListModel<String> excludedModel = new DefaultListModel<>();
    private final DefaultListModel<String> orderModel = new DefaultListModel<>();
    private final Set<String> enabledAddons = new LinkedHashSet<>();

    private ProjectSettings settings;
    private boolean updatingProfile;

    public ProjectSettingsDialog(
            JFrame owner,
            Path projectDirectory,
            ProjectSettingsStore settingsStore,
            AddonCatalogService addonService,
            Consumer<ProjectSettings> onApply
    ) {
        super(owner, "Paramètres de " + projectDirectory.getFileName(), true);
        this.projectDirectory = projectDirectory;
        this.settingsStore = settingsStore;
        this.addonService = addonService;
        this.onApply = onApply;
        settings = settingsStore.load();
        enabledAddons.addAll(settings.enabledAddons());

        setLayout(new BorderLayout());
        setMinimumSize(new Dimension(850, 620));
        setSize(980, 700);
        setLocationRelativeTo(owner);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Général", createGeneralTab());
        tabs.addTab("Addons", createAddonsTab());
        tabs.addTab("Compile Options", createCompileTab());
        add(tabs, BorderLayout.CENTER);
        add(createActions(), BorderLayout.SOUTH);

        reloadAddons();
        loadProfiles();
    }

    private JPanel createGeneralTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(12, 12, 6, 12);
        panel.add(new JLabel("Dossier du projet"), constraints);
        constraints.gridy = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        JTextField path = new JTextField(projectDirectory.toString());
        path.setEditable(false);
        panel.add(path, constraints);
        constraints.gridy = 2;
        constraints.weighty = 1;
        panel.add(new JPanel(), constraints);
        return panel;
    }

    private JPanel createAddonsTab() {
        addonList.setCellRenderer(new AddonRenderer());
        addonList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        addonList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2) {
                    toggleSelectedAddon();
                }
            }
        });

        JButton importButton = new JButton("Importer JSON…");
        importButton.addActionListener(event -> importAddon());
        JButton toggleButton = new JButton("Activer / Désactiver");
        toggleButton.addActionListener(event -> toggleSelectedAddon());
        JButton deleteButton = new JButton("Supprimer");
        deleteButton.addActionListener(event -> deleteAddon());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(importButton);
        buttons.add(toggleButton);
        buttons.add(deleteButton);

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(new JScrollPane(addonList), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createCompileTab() {
        profileList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        profileList.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean selected,
                    boolean focused
            ) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                setText(((CompileProfile) value).name());
                return this;
            }
        });
        profileList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                loadSelectedProfile();
            }
        });

        JButton newProfile = new JButton("Nouveau");
        newProfile.addActionListener(event -> newProfile());
        JButton deleteProfile = new JButton("Supprimer");
        deleteProfile.addActionListener(event -> deleteProfile());
        JPanel profileButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        profileButtons.add(newProfile);
        profileButtons.add(deleteProfile);

        JPanel left = new JPanel(new BorderLayout());
        left.setPreferredSize(new Dimension(210, 0));
        left.add(new JScrollPane(profileList), BorderLayout.CENTER);
        left.add(profileButtons, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        addField(form, 0, "Méthode", method);
        addField(form, 1, "Dossier de sortie", outputDirectory);
        addField(form, 2, "Fichier concaténé", outputFile);
        addListField(form, 3, "Fichiers inclus", includedModel);
        addListField(form, 4, "Fichiers exclus", excludedModel);
        addOrderField(form, 5);

        method.addActionListener(event -> saveFieldsToModel());
        outputDirectory.getDocument().addDocumentListener(new ChangeListener(this::saveFieldsToModel));
        outputFile.getDocument().addDocumentListener(new ChangeListener(this::saveFieldsToModel));

        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(left, BorderLayout.WEST);
        panel.add(new JScrollPane(form), BorderLayout.CENTER);
        return panel;
    }

    private void addField(JPanel panel, int row, String label, Component component) {
        GridBagConstraints constraints = base(row);
        panel.add(new JLabel(label), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        panel.add(component, constraints);
    }

    private void addListField(
            JPanel panel,
            int row,
            String label,
            DefaultListModel<String> model
    ) {
        JList<String> list = new JList<>(model);
        list.setVisibleRowCount(3);
        JButton add = new JButton("+");
        add.addActionListener(event -> chooseFiles(model));
        JButton remove = new JButton("−");
        remove.addActionListener(event -> {
            for (String value : list.getSelectedValuesList()) {
                model.removeElement(value);
            }
            saveFieldsToModel();
        });
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
        controls.add(add);
        controls.add(remove);
        JPanel container = new JPanel(new BorderLayout());
        container.add(new JScrollPane(list), BorderLayout.CENTER);
        container.add(controls, BorderLayout.SOUTH);
        addField(panel, row, label, container);
    }

    private void addOrderField(JPanel panel, int row) {
        JList<String> list = new JList<>(orderModel);
        list.setVisibleRowCount(5);
        JButton up = new JButton("↑");
        up.addActionListener(event -> moveOrder(list.getSelectedIndex(), -1));
        JButton down = new JButton("↓");
        down.addActionListener(event -> moveOrder(list.getSelectedIndex(), 1));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
        controls.add(up);
        controls.add(down);
        JPanel container = new JPanel(new BorderLayout());
        container.add(new JScrollPane(list), BorderLayout.CENTER);
        container.add(controls, BorderLayout.SOUTH);
        addField(panel, row, "Ordre CONCATENATE", container);
    }

    private GridBagConstraints base(int row) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.insets = new Insets(7, 7, 7, 12);
        return constraints;
    }

    private JPanel createActions() {
        JButton cancel = new JButton("Annuler");
        cancel.addActionListener(event -> dispose());
        JButton apply = new JButton("Appliquer");
        apply.addActionListener(event -> applySettings(false));
        JButton ok = new JButton("OK");
        ok.addActionListener(event -> applySettings(true));
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panel.add(apply);
        panel.add(cancel);
        panel.add(ok);
        return panel;
    }

    private void reloadAddons() {
        addonModel.clear();
        ProjectSettings temporary = new ProjectSettings(
                List.copyOf(enabledAddons),
                settings.compileProfiles(),
                settings.activeCompileProfile()
        );
        addonService.load(temporary).forEach(addonModel::addElement);
    }

    private void importAddon() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Catalogue JSON", "json"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            AddonCatalog catalog = addonService.importCatalog(chooser.getSelectedFile().toPath());
            enabledAddons.add(catalog.name());
            reloadAddons();
        } catch (IOException | IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    private void toggleSelectedAddon() {
        AddonCatalog catalog = addonList.getSelectedValue();
        if (catalog == null) {
            return;
        }
        if (!enabledAddons.remove(catalog.name())) {
            enabledAddons.add(catalog.name());
        }
        reloadAddons();
    }

    private void deleteAddon() {
        AddonCatalog catalog = addonList.getSelectedValue();
        if (catalog == null) {
            return;
        }
        try {
            addonService.delete(catalog);
            enabledAddons.remove(catalog.name());
            reloadAddons();
        } catch (IOException exception) {
            showError(exception.getMessage());
        }
    }

    private void loadProfiles() {
        settings.compileProfiles().forEach(profileModel::addElement);
        if (!profileModel.isEmpty()) {
            int selected = 0;
            for (int index = 0; index < profileModel.size(); index++) {
                if (profileModel.get(index).name().equals(settings.activeCompileProfile())) {
                    selected = index;
                    break;
                }
            }
            profileList.setSelectedIndex(selected);
        }
    }

    private void loadSelectedProfile() {
        CompileProfile profile = profileList.getSelectedValue();
        if (profile == null) {
            return;
        }
        updatingProfile = true;
        method.setSelectedItem(profile.method());
        outputDirectory.setText(profile.outputDirectory());
        outputFile.setText(profile.outputFile());
        fill(includedModel, profile.includedFiles());
        fill(excludedModel, profile.excludedFiles());
        fill(orderModel, profile.fileOrder());
        updatingProfile = false;
    }

    private void saveFieldsToModel() {
        if (updatingProfile) {
            return;
        }
        int index = profileList.getSelectedIndex();
        if (index < 0) {
            return;
        }
        CompileProfile old = profileModel.get(index);
        CompileProfile updated = new CompileProfile(
                old.name(),
                (CompileMethod) method.getSelectedItem(),
                outputDirectory.getText().trim(),
                outputFile.getText().trim(),
                elements(includedModel),
                elements(excludedModel),
                elements(orderModel)
        );
        profileModel.set(index, updated);
        profileList.setSelectedIndex(index);
    }

    private void newProfile() {
        String name = JOptionPane.showInputDialog(this, "Nom du profil :", "Nouveau profil", JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.isBlank()) {
            return;
        }
        CompileProfile profile = new CompileProfile(
                name.trim(),
                CompileMethod.CONCATENATE,
                "build",
                "compiled.sk",
                List.of(),
                List.of(),
                allProjectScripts()
        );
        profileModel.addElement(profile);
        profileList.setSelectedIndex(profileModel.size() - 1);
    }

    private void deleteProfile() {
        int index = profileList.getSelectedIndex();
        if (index < 0 || profileModel.size() == 1) {
            return;
        }
        profileModel.remove(index);
        profileList.setSelectedIndex(Math.min(index, profileModel.size() - 1));
    }

    private void chooseFiles(DefaultListModel<String> target) {
        JFileChooser chooser = new JFileChooser(projectDirectory.toFile());
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Fichiers Skript", "sk"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        for (java.io.File file : chooser.getSelectedFiles()) {
            Path path = file.toPath().toAbsolutePath().normalize();
            if (path.startsWith(projectDirectory)) {
                String relative = projectDirectory.relativize(path).toString().replace('\\', '/');
                if (!target.contains(relative)) {
                    target.addElement(relative);
                }
                if (!orderModel.contains(relative)) {
                    orderModel.addElement(relative);
                }
            }
        }
        saveFieldsToModel();
    }

    private void moveOrder(int index, int delta) {
        int destination = index + delta;
        if (index < 0 || destination < 0 || destination >= orderModel.size()) {
            return;
        }
        String value = orderModel.remove(index);
        orderModel.add(destination, value);
        saveFieldsToModel();
    }

    private List<String> allProjectScripts() {
        try (var paths = java.nio.file.Files.walk(projectDirectory)) {
            return paths.filter(java.nio.file.Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".sk"))
                    .filter(path -> !path.startsWith(projectDirectory.resolve(".skriptide")))
                    .map(projectDirectory::relativize)
                    .map(Path::toString)
                    .map(path -> path.replace('\\', '/'))
                    .sorted()
                    .toList();
        } catch (IOException exception) {
            return List.of();
        }
    }

    private void applySettings(boolean close) {
        saveFieldsToModel();
        List<CompileProfile> profiles = new ArrayList<>();
        for (int index = 0; index < profileModel.size(); index++) {
            profiles.add(profileModel.get(index));
        }
        String active = profileList.getSelectedValue() == null
                ? profiles.get(0).name()
                : profileList.getSelectedValue().name();
        settings = new ProjectSettings(List.copyOf(enabledAddons), profiles, active);
        try {
            settingsStore.save(settings);
            onApply.accept(settings);
            if (close) {
                dispose();
            }
        } catch (IOException exception) {
            showError(exception.getMessage());
        }
    }

    private void fill(DefaultListModel<String> model, List<String> values) {
        model.clear();
        values.forEach(model::addElement);
    }

    private List<String> elements(DefaultListModel<String> model) {
        List<String> values = new ArrayList<>();
        for (int index = 0; index < model.size(); index++) {
            values.add(model.get(index));
        }
        return values;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    private final class AddonRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(
                JList<?> list,
                Object value,
                int index,
                boolean selected,
                boolean focused
        ) {
            super.getListCellRendererComponent(list, value, index, selected, focused);
            AddonCatalog addon = (AddonCatalog) value;
            setText((enabledAddons.contains(addon.name()) ? "☑ " : "☐ ")
                    + addon.name() + " " + addon.version()
                    + " — " + addon.syntaxes().size() + " syntaxes");
            return this;
        }
    }

    private static final class ChangeListener implements javax.swing.event.DocumentListener {
        private final Runnable action;

        private ChangeListener(Runnable action) {
            this.action = action;
        }

        @Override
        public void insertUpdate(javax.swing.event.DocumentEvent event) {
            action.run();
        }

        @Override
        public void removeUpdate(javax.swing.event.DocumentEvent event) {
            action.run();
        }

        @Override
        public void changedUpdate(javax.swing.event.DocumentEvent event) {
            action.run();
        }
    }
}
