package fr.abdelnaim.skriptide;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JMenuBar;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;
import javax.swing.JTabbedPane;
import javax.swing.JTree;
import javax.swing.UIManager;
import javax.swing.JViewport;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.TitledBorder;
import javax.swing.text.JTextComponent;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;

public final class ThemeManager {

    private ThemeManager() {
    }

    public static void apply(EditorTheme theme, SyntaxPalette palette, Component root) {
        UiTheme ui = UiTheme.of(theme);
        Color panel = ui.panel();
        Color fieldBackground = ui.field();
        Color foreground = ui.foreground();
        Color border = ui.border();
        // Les boutons natifs Aqua (boîtes de dialogue) gardent un fond clair
        // même en thème sombre : on impose un texte foncé pour rester lisible.
        Color buttonBackground = ui.isDark() ? UiTheme.color("#E8E8E8") : Color.WHITE;
        Color buttonForeground = UiTheme.color("#202124");
        Color disabledButtonForeground = ui.mutedForeground();
        Color accent = ui.accent();
        Color selection = ui.selection();

        UIManager.put("Panel.background", panel);
        UIManager.put("Label.foreground", foreground);
        UIManager.put("MenuBar.background", panel);
        UIManager.put("MenuBar.foreground", foreground);
        UIManager.put("Menu.background", panel);
        UIManager.put("Menu.foreground", foreground);
        UIManager.put("Menu.selectionBackground", accent);
        UIManager.put("Menu.selectionForeground", ui.accentForeground());
        UIManager.put("MenuItem.background", panel);
        UIManager.put("MenuItem.foreground", foreground);
        UIManager.put("MenuItem.selectionBackground", accent);
        UIManager.put("MenuItem.selectionForeground", ui.accentForeground());
        UIManager.put("PopupMenu.background", panel);
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(border));
        UIManager.put("Button.background", buttonBackground);
        UIManager.put("Button.foreground", buttonForeground);
        UIManager.put("Button.disabledText", disabledButtonForeground);
        UIManager.put("Button.select", selection);
        UIManager.put("ToggleButton.background", buttonBackground);
        UIManager.put("ToggleButton.foreground", buttonForeground);
        UIManager.put("ToggleButton.disabledText", disabledButtonForeground);
        UIManager.put("TabbedPane.background", panel);
        UIManager.put("TabbedPane.foreground", foreground);
        UIManager.put("TabbedPane.selected", panel);
        UIManager.put("TabbedPane.contentAreaColor", panel);
        UIManager.put("TabbedPane.darkShadow", border);
        UIManager.put("TabbedPane.light", border);
        UIManager.put("TabbedPane.highlight", border);
        UIManager.put("SplitPane.background", panel);
        UIManager.put("SplitPaneDivider.draggingColor", border);
        UIManager.put("SplitPane.dividerSize", 6);
        UIManager.put("ScrollPane.background", panel);
        UIManager.put("Viewport.background", palette.background());
        UIManager.put("ScrollBar.thumb", border);
        UIManager.put("ScrollBar.track", panel);
        UIManager.put("TextField.background", fieldBackground);
        UIManager.put("TextField.foreground", foreground);
        UIManager.put("TextField.caretForeground", foreground);
        UIManager.put("TextField.selectionBackground", selection);
        UIManager.put("TextArea.background", fieldBackground);
        UIManager.put("TextArea.foreground", foreground);
        UIManager.put("TextArea.selectionBackground", selection);
        UIManager.put("TextPane.background", palette.background());
        UIManager.put("TextPane.foreground", palette.color(SyntaxTokenType.NORMAL));
        UIManager.put("TextPane.caretForeground", palette.caret());
        UIManager.put("List.background", fieldBackground);
        UIManager.put("List.foreground", foreground);
        UIManager.put("List.selectionBackground", selection);
        UIManager.put("List.selectionForeground", foreground);
        UIManager.put("Tree.background", panel);
        UIManager.put("Tree.foreground", foreground);
        UIManager.put("Tree.selectionBackground", selection);
        UIManager.put("Tree.selectionForeground", foreground);
        UIManager.put("Tree.textBackground", panel);
        UIManager.put("Tree.textForeground", foreground);
        UIManager.put("Tree.selectionBorderColor", selection);
        UIManager.put("Tree.rowHeight", 24);
        UIManager.put("ComboBox.background", buttonBackground);
        UIManager.put("ComboBox.foreground", buttonForeground);
        UIManager.put("ComboBox.selectionBackground", accent);
        UIManager.put("ComboBox.selectionForeground", ui.accentForeground());
        UIManager.put("OptionPane.background", panel);
        UIManager.put("OptionPane.messageForeground", foreground);
        UIManager.put("FileChooser.background", panel);
        UIManager.put("Separator.foreground", border);
        UIManager.put("Separator.background", panel);
        UIManager.put("TitledBorder.titleColor", ui.mutedForeground());
        UIManager.put("TitledBorder.border", BorderFactory.createLineBorder(border));

        if (root != null) {
            SwingUtilities.updateComponentTreeUI(root);
            applyComponentColors(root, ui, palette);
        }
    }

    private static void applyComponentColors(Component component, UiTheme ui, SyntaxPalette palette) {
        Color panel = ui.panel();
        Color fieldBackground = ui.field();
        Color foreground = ui.foreground();
        Color borderColor = ui.border();

        if (component instanceof JPanel
                || component instanceof JMenuBar
                || component instanceof javax.swing.JToolBar) {
            component.setBackground(panel);
            component.setForeground(foreground);
            if ("compilationHeaderBar".equals(component.getName())) {
                ((JComponent) component).setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, borderColor),
                        BorderFactory.createEmptyBorder()));
            }
        } else if (component instanceof JTabbedPane tabbedPane) {
            tabbedPane.setOpaque(true);
            tabbedPane.setBackground(panel);
            tabbedPane.setForeground(foreground);
            tabbedPane.setUI(new ModernUi.FlatTabbedPaneUI(ui));
            tabbedPane.setBorder(BorderFactory.createEmptyBorder());
        } else if (component instanceof JSplitPane splitPane) {
            splitPane.setOpaque(true);
            splitPane.setBackground(panel);
            splitPane.setForeground(foreground);
            splitPane.setBorder(BorderFactory.createEmptyBorder());
            splitPane.setDividerSize(6);
        } else if (component instanceof JScrollPane scrollPane) {
            ModernUi.styleScrollPane(scrollPane, ui);
            JViewport viewport = scrollPane.getViewport();
            Component view = viewport.getView();
            Color viewportColor = view instanceof JTextComponent
                    ? view.getBackground()
                    : panel;
            viewport.setBackground(viewportColor);
        } else if (component instanceof JTree tree) {
            tree.setOpaque(true);
            tree.setBackground(panel);
            tree.setForeground(foreground);
            tree.setRowHeight(24);
        } else if (component instanceof JList<?> list) {
            list.setOpaque(true);
            list.setBackground(fieldBackground);
            list.setForeground(foreground);
            list.setSelectionBackground(ui.selection());
            list.setSelectionForeground(foreground);
        } else if (component instanceof JTextComponent textComponent) {
            if (!(textComponent instanceof javax.swing.JTextPane)) {
                textComponent.setBackground(fieldBackground);
                textComponent.setForeground(foreground);
                textComponent.setCaretColor(foreground);
            }
        }

        if (component instanceof JComponent swingComponent
                && !(component instanceof AbstractButton)) {
            swingComponent.setBorder(recolorBorder(
                    swingComponent.getBorder(), ui.mutedForeground(), borderColor));
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                applyComponentColors(child, ui, palette);
            }
        }
    }

    private static Border recolorBorder(Border border, Color titleColor, Color borderColor) {
        if (border instanceof TitledBorder titledBorder) {
            titledBorder.setTitleColor(titleColor);
            titledBorder.setBorder(BorderFactory.createLineBorder(borderColor));
            return titledBorder;
        }
        if (border instanceof CompoundBorder compoundBorder) {
            return new CompoundBorder(
                    recolorBorder(compoundBorder.getOutsideBorder(), titleColor, borderColor),
                    recolorBorder(compoundBorder.getInsideBorder(), titleColor, borderColor));
        }
        return border;
    }
}
