package fr.abdelnaim.skriptide;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;

public final class ProjectExplorerPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Path projectDirectory;
    private final Consumer<Path> openFile;
    private final Runnable projectChanged;
    private final BiConsumer<Path, Path> pathMoved;
    private final Consumer<Path> pathDeleted;
    private final ProjectFileOperations operations;
    private final JTree tree = new JTree();
    private final javax.swing.Timer watchDebounce;

    private Path clipboardPath;
    private boolean clipboardCut;
    private WatchService watchService;
    private final Map<WatchKey, Path> watchedDirectories = new HashMap<>();
    private Thread watchThread;

    public ProjectExplorerPanel(
            Path projectDirectory,
            Consumer<Path> openFile,
            Runnable projectChanged,
            BiConsumer<Path, Path> pathMoved,
            Consumer<Path> pathDeleted
    ) {
        this.projectDirectory = projectDirectory.toAbsolutePath().normalize();
        this.openFile = openFile;
        this.projectChanged = projectChanged;
        this.pathMoved = pathMoved;
        this.pathDeleted = pathDeleted;
        operations = new ProjectFileOperations(this.projectDirectory);

        watchDebounce = new javax.swing.Timer(250, event -> refresh());
        watchDebounce.setRepeats(false);

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        add(createHeader(), BorderLayout.NORTH);
        configureTree();
        add(new JScrollPane(tree), BorderLayout.CENTER);
        refresh();
        startWatching();
    }

    /**
     * Surveille l'arborescence du projet (création, suppression, renommage de
     * fichiers et dossiers) afin d'actualiser l'explorateur automatiquement,
     * comme le fait VS Code, sans intervention manuelle.
     */
    private void startWatching() {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            return;
        }
        try {
            watchService = projectDirectory.getFileSystem().newWatchService();
        } catch (IOException exception) {
            watchService = null;
            return;
        }
        registerRecursively(projectDirectory);

        watchThread = new Thread(this::watchLoop, "skript-explorer-watch");
        watchThread.setDaemon(true);
        watchThread.start();
    }

    private void registerRecursively(Path root) {
        if (watchService == null || !Files.isDirectory(root)) {
            return;
        }
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                    if (directory.getFileName() != null
                            && directory.getFileName().toString().equals(".skriptide")) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    try {
                        WatchKey key = directory.register(
                                watchService,
                                StandardWatchEventKinds.ENTRY_CREATE,
                                StandardWatchEventKinds.ENTRY_DELETE,
                                StandardWatchEventKinds.ENTRY_MODIFY);
                        watchedDirectories.put(key, directory);
                    } catch (IOException ignored) {
                        // Dossier inaccessible : on continue la surveillance des autres.
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ignored) {
            // Surveillance partielle acceptable.
        }
    }

    private void watchLoop() {
        WatchService service = watchService;
        while (service != null) {
            WatchKey key;
            try {
                key = service.take();
            } catch (ClosedWatchServiceException | InterruptedException exception) {
                return;
            }
            Path directory = watchedDirectories.get(key);
            boolean newDirectory = false;
            for (var event : key.pollEvents()) {
                if (event.kind() == StandardWatchEventKinds.OVERFLOW || directory == null) {
                    continue;
                }
                @SuppressWarnings("unchecked")
                Path name = ((java.nio.file.WatchEvent<Path>) event).context();
                Path child = directory.resolve(name);
                if (event.kind() == StandardWatchEventKinds.ENTRY_CREATE
                        && Files.isDirectory(child)) {
                    registerRecursively(child);
                    newDirectory = true;
                }
            }
            boolean valid = key.reset();
            if (!valid) {
                watchedDirectories.remove(key);
            }
            // Débounce sur l'EDT : plusieurs événements rapprochés ne déclenchent
            // qu'un seul rafraîchissement.
            SwingUtilities.invokeLater(watchDebounce::restart);
            if (newDirectory) {
                SwingUtilities.invokeLater(watchDebounce::restart);
            }
        }
    }

    /** Arrête proprement la surveillance lorsque le projet est fermé. */
    public void dispose() {
        watchDebounce.stop();
        WatchService service = watchService;
        watchService = null;
        if (service != null) {
            try {
                service.close();
            } catch (IOException ignored) {
                // Rien à faire de plus.
            }
        }
        if (watchThread != null) {
            watchThread.interrupt();
        }
    }

    private JPanel createHeader() {
        JLabel title = new JLabel(projectDirectory.getFileName().toString().toUpperCase());
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 11f));
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(2, 4, 8, 2));
        header.add(title, BorderLayout.WEST);
        return header;
    }

    private void configureTree() {
        tree.setRootVisible(true);
        tree.setShowsRootHandles(true);
        tree.setCellRenderer(new FileTreeRenderer());
        if (!java.awt.GraphicsEnvironment.isHeadless()) {
            tree.setDragEnabled(true);
        }
        tree.setDropMode(javax.swing.DropMode.ON_OR_INSERT);
        tree.setTransferHandler(new FileTransferHandler());
        installKeyboardActions();

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                selectAt(event);
                showPopupIfNeeded(event);
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                showPopupIfNeeded(event);
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                if (!SwingUtilities.isLeftMouseButton(event)
                        || event.getClickCount() != 1) {
                    return;
                }
                Path selected = selectedPath();
                if (selected != null && Files.isRegularFile(selected)) {
                    openFile.accept(selected);
                }
            }
        };
        tree.addMouseListener(mouse);
    }

    private void installKeyboardActions() {
        int shortcut = java.awt.GraphicsEnvironment.isHeadless()
                ? InputEvent.CTRL_DOWN_MASK
                : Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_C, shortcut), "copy", this::copySelected);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_X, shortcut), "cut", this::cutSelected);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_V, shortcut), "paste", this::paste);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_D, shortcut), "duplicate", this::duplicateSelected);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "rename", this::renameSelected);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "delete", this::deleteSelected);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, shortcut), "deleteMac", this::deleteSelected);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "open", this::openSelected);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_R, shortcut), "refresh", this::refresh);
    }

    private void bind(KeyStroke key, String name, Runnable action) {
        tree.getInputMap().put(key, name);
        tree.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    public void refresh() {
        List<Path> expanded = expandedPaths();
        Path selected = selectedPath();
        DefaultMutableTreeNode root = buildNode(projectDirectory);
        tree.setModel(new DefaultTreeModel(root));
        tree.expandRow(0);
        restoreExpanded(expanded);
        selectPath(selected);
    }

    private DefaultMutableTreeNode buildNode(Path path) {
        DefaultMutableTreeNode node = new DefaultMutableTreeNode(path);
        if (!Files.isDirectory(path)) {
            return node;
        }
        try (Stream<Path> children = Files.list(path)) {
            children.filter(child -> !child.getFileName().toString().equals(".skriptide"))
                    .sorted(Comparator
                            .comparing((Path child) -> !Files.isDirectory(child))
                            .thenComparing(child -> child.getFileName().toString().toLowerCase()))
                    .map(this::buildNode)
                    .forEach(node::add);
        } catch (IOException ignored) {
            // Les autres branches restent accessibles.
        }
        return node;
    }

    private JPopupMenu createPopup() {
        JPopupMenu menu = new JPopupMenu();
        Path selected = selectedPath();
        boolean mutable = selected != null && !selected.equals(projectDirectory);

        menu.add(item("Ouvrir", this::openSelected, selected != null && Files.isRegularFile(selected)));
        menu.addSeparator();
        menu.add(item("Nouveau fichier Skript", this::createSkriptFile, true));
        menu.add(item("Nouveau fichier…", this::createGenericFile, true));
        menu.add(item("Nouveau dossier", this::createDirectory, true));
        menu.add(item("Importer des fichiers…", this::importFiles, true));
        menu.addSeparator();
        menu.add(item("Couper", this::cutSelected, mutable));
        menu.add(item("Copier", this::copySelected, mutable));
        menu.add(item("Coller", this::paste, clipboardPath != null));
        menu.add(item("Dupliquer", this::duplicateSelected, mutable));
        menu.addSeparator();
        menu.add(item("Renommer", this::renameSelected, mutable));
        menu.add(item("Supprimer", this::deleteSelected, mutable));
        menu.addSeparator();
        menu.add(item("Copier le chemin absolu", this::copyAbsolutePath, selected != null));
        menu.add(item("Copier le chemin relatif", this::copyRelativePath, selected != null));
        menu.add(item("Actualiser", this::refresh, true));
        menu.add(item("Afficher dans Finder", this::revealSelected, selected != null));
        return menu;
    }

    private JMenuItem item(String label, Runnable action, boolean enabled) {
        JMenuItem item = new JMenuItem(label);
        item.setEnabled(enabled);
        item.addActionListener(event -> action.run());
        return item;
    }

    private void createSkriptFile() {
        createFile(true);
    }

    private void createGenericFile() {
        createFile(false);
    }

    private void createFile(boolean skript) {
        String name = JOptionPane.showInputDialog(
                this,
                "Nom du fichier :",
                "Nouveau fichier",
                JOptionPane.PLAIN_MESSAGE
        );
        if (name == null || name.isBlank()) {
            return;
        }
        if (skript && !name.endsWith(".sk")) {
            name += ".sk";
        }
        try {
            Path file = operations.createFile(selectedDirectory(), name);
            afterMutation();
            openFile.accept(file);
        } catch (IOException | IllegalArgumentException exception) {
            showError(exception);
        }
    }

    private void createDirectory() {
        String name = JOptionPane.showInputDialog(
                this,
                "Nom du dossier :",
                "Nouveau dossier",
                JOptionPane.PLAIN_MESSAGE
        );
        if (name == null || name.isBlank()) {
            return;
        }
        try {
            operations.createDirectory(selectedDirectory(), name);
            afterMutation();
        } catch (IOException | IllegalArgumentException exception) {
            showError(exception);
        }
    }

    private void importFiles() {
        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        importPaths(
                java.util.Arrays.stream(chooser.getSelectedFiles())
                        .map(File::toPath)
                        .toList(),
                selectedDirectory(),
                false
        );
    }

    public List<Path> importExternalFiles(List<Path> sources) {
        return importPaths(sources, projectDirectory, false);
    }

    private void openSelected() {
        Path selected = selectedPath();
        if (selected != null && Files.isRegularFile(selected)) {
            openFile.accept(selected);
        }
    }

    private void cutSelected() {
        Path selected = selectedPath();
        if (selected != null && !selected.equals(projectDirectory)) {
            clipboardPath = selected;
            clipboardCut = true;
        }
    }

    private void copySelected() {
        Path selected = selectedPath();
        if (selected != null && !selected.equals(projectDirectory)) {
            clipboardPath = selected;
            clipboardCut = false;
        }
    }

    private void paste() {
        if (clipboardPath == null || !Files.exists(clipboardPath)) {
            clipboardPath = null;
            return;
        }
        Path source = clipboardPath;
        Path destination = selectedDirectory();
        try {
            Path result;
            if (clipboardCut && operations.isInsideProject(source)) {
                result = moveWithConflict(source, destination);
                pathMoved.accept(source, result);
                clipboardPath = null;
            } else {
                result = copyWithConflict(source, destination);
            }
            afterMutation();
            selectPath(result);
        } catch (IOException | IllegalArgumentException exception) {
            showError(exception);
        }
    }

    private void duplicateSelected() {
        Path selected = selectedPath();
        if (selected == null || selected.equals(projectDirectory)) {
            return;
        }
        try {
            Path duplicate = operations.duplicate(selected);
            afterMutation();
            selectPath(duplicate);
        } catch (IOException | IllegalArgumentException exception) {
            showError(exception);
        }
    }

    private void renameSelected() {
        Path selected = selectedPath();
        if (selected == null || selected.equals(projectDirectory)) {
            return;
        }
        String name = JOptionPane.showInputDialog(
                this,
                "Nouveau nom :",
                selected.getFileName().toString()
        );
        if (name == null || name.isBlank()) {
            return;
        }
        try {
            Path renamed = operations.rename(selected, name);
            pathMoved.accept(selected, renamed);
            afterMutation();
            selectPath(renamed);
        } catch (IOException | IllegalArgumentException exception) {
            showError(exception);
        }
    }

    private void deleteSelected() {
        Path selected = selectedPath();
        if (selected == null || selected.equals(projectDirectory)) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Supprimer définitivement « " + selected.getFileName() + " » ?",
                "Confirmer la suppression",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            pathDeleted.accept(selected);
            operations.delete(selected);
            afterMutation();
        } catch (IOException | IllegalArgumentException exception) {
            showError(exception);
        }
    }

    private void copyAbsolutePath() {
        copyText(selectedPath() == null ? "" : selectedPath().toString());
    }

    private void copyRelativePath() {
        Path selected = selectedPath();
        if (selected != null) {
            copyText(projectDirectory.relativize(selected).toString());
        }
    }

    private void copyText(String text) {
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(text), null);
    }

    private void revealSelected() {
        Path selected = selectedPath();
        if (selected == null || !Desktop.isDesktopSupported()) {
            return;
        }
        try {
            Desktop.getDesktop().open(
                    Files.isDirectory(selected)
                            ? selected.toFile()
                            : selected.getParent().toFile()
            );
        } catch (IOException exception) {
            showError(exception);
        }
    }

    private List<Path> importPaths(List<Path> sources, Path destination, boolean move) {
        java.util.ArrayList<Path> imported = new java.util.ArrayList<>();
        for (Path source : sources) {
            try {
                Path result;
                if (move && operations.isInsideProject(source)) {
                    result = moveWithConflict(source, destination);
                    pathMoved.accept(source, result);
                } else {
                    result = copyWithConflict(source, destination);
                }
                imported.add(result);
            } catch (IOException | IllegalArgumentException exception) {
                showError(exception);
            }
        }
        afterMutation();
        if (!imported.isEmpty()) {
            selectPath(imported.get(imported.size() - 1));
        }
        return List.copyOf(imported);
    }

    private Path copyWithConflict(Path source, Path destination) throws IOException {
        try {
            return operations.copyInto(source, destination, false);
        } catch (FileAlreadyExistsException exception) {
            if (!confirmReplace(source.getFileName().toString())) {
                throw new IOException("Import annulé.");
            }
            return operations.copyInto(source, destination, true);
        }
    }

    private Path moveWithConflict(Path source, Path destination) throws IOException {
        Path target = destination.resolve(source.getFileName()).normalize();
        if (Files.exists(target) && !target.equals(source)) {
            if (!confirmReplace(source.getFileName().toString())) {
                throw new IOException("Déplacement annulé.");
            }
            operations.delete(target);
        }
        return operations.moveInto(source, destination);
    }

    private boolean confirmReplace(String name) {
        return JOptionPane.showConfirmDialog(
                this,
                "« " + name + " » existe déjà. Le remplacer ?",
                "Conflit de fichiers",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        ) == JOptionPane.YES_OPTION;
    }

    private Path selectedDirectory() {
        Path selected = selectedPath();
        if (selected == null) {
            return projectDirectory;
        }
        return Files.isDirectory(selected) ? selected : selected.getParent();
    }

    private Path selectedPath() {
        TreePath selection = tree.getSelectionPath();
        if (selection == null) {
            return null;
        }
        return pathOf(selection);
    }

    private Path pathOf(TreePath treePath) {
        if (treePath == null) {
            return null;
        }
        DefaultMutableTreeNode node =
                (DefaultMutableTreeNode) treePath.getLastPathComponent();
        Object value = node.getUserObject();
        return value instanceof Path path ? path : null;
    }

    private void selectAt(MouseEvent event) {
        TreePath path = tree.getPathForLocation(event.getX(), event.getY());
        if (path != null) {
            tree.setSelectionPath(path);
        }
    }

    private void showPopupIfNeeded(MouseEvent event) {
        if (event.isPopupTrigger()) {
            createPopup().show(tree, event.getX(), event.getY());
        }
    }

    private void afterMutation() {
        refresh();
        projectChanged.run();
    }

    private List<Path> expandedPaths() {
        java.util.ArrayList<Path> paths = new java.util.ArrayList<>();
        for (int row = 0; row < tree.getRowCount(); row++) {
            if (tree.isExpanded(row)) {
                Path path = pathOf(tree.getPathForRow(row));
                if (path != null) {
                    paths.add(path);
                }
            }
        }
        return paths;
    }

    private void restoreExpanded(List<Path> paths) {
        for (Path path : paths) {
            TreePath treePath = findTreePath(path);
            if (treePath != null) {
                tree.expandPath(treePath);
            }
        }
    }

    private void selectPath(Path path) {
        if (path == null) {
            return;
        }
        TreePath treePath = findTreePath(path.toAbsolutePath().normalize());
        if (treePath != null) {
            tree.setSelectionPath(treePath);
            tree.scrollPathToVisible(treePath);
        }
    }

    private TreePath findTreePath(Path target) {
        Object root = tree.getModel().getRoot();
        return findTreePath(new TreePath(root), target);
    }

    private TreePath findTreePath(TreePath current, Path target) {
        Path currentPath = pathOf(current);
        if (currentPath != null && currentPath.equals(target)) {
            return current;
        }
        DefaultMutableTreeNode node =
                (DefaultMutableTreeNode) current.getLastPathComponent();
        for (int index = 0; index < node.getChildCount(); index++) {
            TreePath found = findTreePath(
                    current.pathByAddingChild(node.getChildAt(index)),
                    target
            );
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private void showError(Exception exception) {
        JOptionPane.showMessageDialog(
                this,
                exception.getMessage(),
                "Erreur",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private final class FileTransferHandler extends TransferHandler {

        private static final long serialVersionUID = 1L;

        @Override
        protected Transferable createTransferable(javax.swing.JComponent component) {
            Path selected = selectedPath();
            if (selected == null || selected.equals(projectDirectory)) {
                return null;
            }
            return new FileListTransferable(List.of(selected.toFile()));
        }

        @Override
        public int getSourceActions(javax.swing.JComponent component) {
            return COPY_OR_MOVE;
        }

        @Override
        public boolean canImport(TransferSupport support) {
            return support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean importData(TransferSupport support) {
            if (!canImport(support)) {
                return false;
            }
            try {
                List<File> files = (List<File>) support.getTransferable()
                        .getTransferData(DataFlavor.javaFileListFlavor);
                Path destination = dropDirectory(support);
                boolean move = support.getDropAction() == MOVE;
                importPaths(files.stream().map(File::toPath).toList(), destination, move);
                return true;
            } catch (Exception exception) {
                showError(exception);
                return false;
            }
        }

        private Path dropDirectory(TransferSupport support) {
            if (support.getDropLocation() instanceof JTree.DropLocation location
                    && location.getPath() != null) {
                Path target = pathOf(location.getPath());
                return Files.isDirectory(target) ? target : target.getParent();
            }
            return selectedDirectory();
        }
    }

    private record FileListTransferable(List<File> files) implements Transferable {

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{DataFlavor.javaFileListFlavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return DataFlavor.javaFileListFlavor.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) {
            if (!isDataFlavorSupported(flavor)) {
                throw new IllegalArgumentException("Format non pris en charge.");
            }
            return files;
        }
    }

    private final class FileTreeRenderer extends DefaultTreeCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component getTreeCellRendererComponent(
                JTree source,
                Object value,
                boolean selected,
                boolean expanded,
                boolean leaf,
                int row,
                boolean focused
        ) {
            super.getTreeCellRendererComponent(
                    source,
                    value,
                    selected,
                    expanded,
                    leaf,
                    row,
                    focused
            );
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) value;
            Object userObject = node.getUserObject();
            if (!(userObject instanceof Path path)) {
                setText(String.valueOf(userObject));
                return this;
            }
            setText(path.equals(projectDirectory)
                    ? projectDirectory.getFileName().toString()
                    : path.getFileName().toString());
            return this;
        }
    }
}
