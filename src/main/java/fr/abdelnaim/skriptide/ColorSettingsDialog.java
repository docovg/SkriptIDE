package fr.abdelnaim.skriptide;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ColorSettingsDialog extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final String PREVIEW_TEXT = """
            # Exemple Skript
            options:
                prefix: &6[Serveur]

            command /bonjour <player>:
                trigger:
                    set {_cible} to arg-player
                    if {_cible} is online:
                        send "{@prefix} Bonjour %name of {_cible}% !" to player
                    else:
                        cancel event
            """;

    private final SkriptHighlighter highlighter = new SkriptHighlighter();
    private final EnumMap<EditorTheme, SyntaxPalette> palettes =
            new EnumMap<>(EditorTheme.class);
    private final EnumMap<EditorTheme, JPanel> themePanels =
            new EnumMap<>(EditorTheme.class);
    private final JTabbedPane tabs = new JTabbedPane();
    private final BiConsumer<SyntaxPalette, SyntaxPalette> onApply;

    public ColorSettingsDialog(
            JFrame owner,
            SyntaxPalette lightPalette,
            SyntaxPalette darkPalette,
            EditorTheme activeTheme,
            BiConsumer<SyntaxPalette, SyntaxPalette> onApply
    ) {
        super(owner, "Couleurs de la syntaxe", true);
        this.onApply = onApply;
        palettes.put(EditorTheme.LIGHT, lightPalette.copy());
        palettes.put(EditorTheme.DARK, darkPalette.copy());

        setLayout(new BorderLayout(10, 10));
        setMinimumSize(new Dimension(720, 680));
        setSize(760, 720);
        setLocationRelativeTo(owner);

        rebuildThemeTab(EditorTheme.LIGHT);
        rebuildThemeTab(EditorTheme.DARK);
        tabs.setSelectedIndex(activeTheme == EditorTheme.LIGHT ? 0 : 1);

        add(tabs, BorderLayout.CENTER);
        add(createActions(), BorderLayout.SOUTH);
    }

    private void rebuildThemeTab(EditorTheme theme) {
        JPanel panel = createThemePanel(theme);
        JPanel previous = themePanels.put(theme, panel);
        int index = theme == EditorTheme.LIGHT ? 0 : 1;

        if (previous == null) {
            tabs.insertTab(theme.displayName(), null, panel, null, index);
        } else {
            tabs.setComponentAt(index, panel);
        }
    }

    private JPanel createThemePanel(EditorTheme theme) {
        SyntaxPalette palette = palettes.get(theme);
        JPanel colorsPanel = new JPanel(new GridBagLayout());
        colorsPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        int row = 0;
        for (SyntaxTokenType type : SyntaxTokenType.values()) {
            addColorRow(
                    colorsPanel,
                    row++,
                    type.displayName(),
                    () -> palette.color(type),
                    color -> palette.setColor(type, color),
                    theme
            );
        }
        addColorRow(
                colorsPanel,
                row++,
                "Fond de l'éditeur",
                palette::background,
                palette::setBackground,
                theme
        );
        addColorRow(
                colorsPanel,
                row++,
                "Sélection",
                palette::selection,
                palette::setSelection,
                theme
        );
        addColorRow(
                colorsPanel,
                row,
                "Curseur",
                palette::caret,
                palette::setCaret,
                theme
        );

        JTextPane preview = createPreview(theme);
        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.add(new JScrollPane(colorsPanel), BorderLayout.CENTER);

        JPanel previewPanel = new JPanel(new BorderLayout());
        previewPanel.setBorder(BorderFactory.createTitledBorder("Aperçu"));
        previewPanel.add(new JScrollPane(preview), BorderLayout.CENTER);
        previewPanel.setPreferredSize(new Dimension(680, 190));
        content.add(previewPanel, BorderLayout.SOUTH);
        return content;
    }

    private void addColorRow(
            JPanel panel,
            int row,
            String label,
            Supplier<Color> getter,
            Consumer<Color> setter,
            EditorTheme theme
    ) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.weightx = 1;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(3, 4, 3, 10);
        panel.add(new JLabel(label), labelConstraints);

        JButton colorButton = new JButton(toHex(getter.get()));
        colorButton.setPreferredSize(new Dimension(110, 28));
        paintColorButton(colorButton, getter.get());
        colorButton.addActionListener(event -> {
            Color selected = JColorChooser.showDialog(
                    this,
                    "Choisir : " + label,
                    getter.get()
            );
            if (selected != null) {
                setter.accept(selected);
                rebuildThemeTab(theme);
            }
        });

        GridBagConstraints buttonConstraints = new GridBagConstraints();
        buttonConstraints.gridx = 1;
        buttonConstraints.gridy = row;
        buttonConstraints.anchor = GridBagConstraints.EAST;
        buttonConstraints.insets = new Insets(3, 4, 3, 4);
        panel.add(colorButton, buttonConstraints);
    }

    private JTextPane createPreview(EditorTheme theme) {
        SyntaxPalette palette = palettes.get(theme);
        JTextPane preview = new JTextPane();
        preview.setEditable(false);
        preview.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        preview.setText(PREVIEW_TEXT);
        preview.setBackground(palette.background());
        preview.setForeground(palette.color(SyntaxTokenType.NORMAL));
        preview.setSelectionColor(palette.selection());
        preview.setCaretColor(palette.caret());
        highlighter.highlight(preview, palette);
        return preview;
    }

    private JPanel createActions() {
        JButton resetButton = new JButton("Réinitialiser");
        resetButton.addActionListener(event -> {
            EditorTheme theme = selectedTheme();
            palettes.put(theme, SyntaxPalette.defaults(theme));
            rebuildThemeTab(theme);
        });

        JButton cancelButton = new JButton("Annuler");
        cancelButton.addActionListener(event -> dispose());

        JButton applyButton = new JButton("Appliquer");
        applyButton.addActionListener(event -> {
            onApply.accept(
                    palettes.get(EditorTheme.LIGHT).copy(),
                    palettes.get(EditorTheme.DARK).copy()
            );
            dispose();
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        actions.add(resetButton);
        actions.add(cancelButton);
        actions.add(applyButton);
        return actions;
    }

    private EditorTheme selectedTheme() {
        return tabs.getSelectedIndex() == 0 ? EditorTheme.LIGHT : EditorTheme.DARK;
    }

    private void paintColorButton(JButton button, Color color) {
        button.setBackground(color);
        button.setForeground(contrastColor(color));
        button.setOpaque(true);
    }

    private Color contrastColor(Color color) {
        double luminance = 0.2126 * color.getRed()
                + 0.7152 * color.getGreen()
                + 0.0722 * color.getBlue();
        return luminance < 140 ? Color.WHITE : Color.BLACK;
    }

    private String toHex(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }
}
