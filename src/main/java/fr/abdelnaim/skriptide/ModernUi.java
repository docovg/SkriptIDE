package fr.abdelnaim.skriptide;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Composants Swing restylés pour un rendu moderne et plat, sans dépendance
 * externe : onglets à indicateur d'accent, barres de défilement fines et
 * boutons aux coins arrondis.
 */
public final class ModernUi {

    private ModernUi() {
    }

    /** Onglets plats : pas de relief Metal, soulignement d'accent sur l'onglet actif. */
    public static final class FlatTabbedPaneUI extends BasicTabbedPaneUI {

        private final UiTheme theme;

        public FlatTabbedPaneUI(UiTheme theme) {
            this.theme = theme;
        }

        @Override
        protected Insets getContentBorderInsets(int tabPlacement) {
            return new Insets(1, 0, 0, 0);
        }

        @Override
        protected Insets getTabInsets(int tabPlacement, int tabIndex) {
            return new Insets(7, 14, 7, 10);
        }

        @Override
        protected int calculateTabHeight(int tabPlacement, int tabIndex, int fontHeight) {
            return fontHeight + 16;
        }

        @Override
        protected void paintTabBackground(
                Graphics g, int tabPlacement, int tabIndex,
                int x, int y, int w, int h, boolean isSelected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(isSelected ? theme.panel() : theme.panelAlt());
            g2.fillRect(x, y, w, h);
            if (isSelected) {
                g2.setColor(theme.accent());
                g2.fillRect(x, y + h - 2, w, 2);
            }
            g2.dispose();
        }

        @Override
        protected void paintTabBorder(
                Graphics g, int tabPlacement, int tabIndex,
                int x, int y, int w, int h, boolean isSelected) {
            g.setColor(theme.border());
            g.drawLine(x + w - 1, y + 4, x + w - 1, y + h - 5);
        }

        @Override
        protected void paintContentBorderTopEdge(
                Graphics g, int tabPlacement, int selectedIndex,
                int x, int y, int w, int h) {
            g.setColor(theme.border());
            g.drawLine(x, y, x + w, y);
        }

        @Override
        protected void paintContentBorderLeftEdge(Graphics g, int p, int s, int x, int y, int w, int h) {
        }

        @Override
        protected void paintContentBorderRightEdge(Graphics g, int p, int s, int x, int y, int w, int h) {
        }

        @Override
        protected void paintContentBorderBottomEdge(Graphics g, int p, int s, int x, int y, int w, int h) {
        }

        @Override
        protected void paintFocusIndicator(
                Graphics g, int tabPlacement, Rectangle[] rects,
                int tabIndex, Rectangle iconRect, Rectangle textRect, boolean isSelected) {
            // Pas de rectangle de focus en pointillés : plus discret.
        }
    }

    /** Barre de défilement fine, sans flèches, à curseur arrondi. */
    public static final class ThinScrollBarUI extends BasicScrollBarUI {

        private final UiTheme theme;

        public ThinScrollBarUI(UiTheme theme) {
            this.theme = theme;
        }

        @Override
        protected void configureScrollBarColors() {
            trackColor = theme.panel();
        }

        @Override
        protected javax.swing.JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected javax.swing.JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private javax.swing.JButton zeroButton() {
            javax.swing.JButton button = new javax.swing.JButton();
            Dimension zero = new Dimension(0, 0);
            button.setPreferredSize(zero);
            button.setMinimumSize(zero);
            button.setMaximumSize(zero);
            return button;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
            g.setColor(theme.panel());
            g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle bounds) {
            if (bounds.width <= 0 || bounds.height <= 0) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean active = isDragging || isThumbRollover();
            Color base = theme.isDark() ? UiTheme.color("#5A626E") : UiTheme.color("#B6BCC6");
            g2.setColor(active ? UiTheme.withAlpha(base, 230) : UiTheme.withAlpha(base, 160));
            int inset = 3;
            int arc = Math.min(bounds.width, bounds.height);
            g2.fillRoundRect(
                    bounds.x + inset, bounds.y + inset,
                    bounds.width - inset * 2, bounds.height - inset * 2,
                    arc, arc);
            g2.dispose();
        }
    }

    /** Applique l'apparence fine aux deux barres d'un JScrollPane. */
    public static void styleScrollPane(JScrollPane scrollPane, UiTheme theme) {
        scrollPane.setBorder(javax.swing.BorderFactory.createLineBorder(theme.border()));
        JScrollBar vertical = scrollPane.getVerticalScrollBar();
        JScrollBar horizontal = scrollPane.getHorizontalScrollBar();
        vertical.setUI(new ThinScrollBarUI(theme));
        horizontal.setUI(new ThinScrollBarUI(theme));
        vertical.setPreferredSize(new Dimension(11, 0));
        horizontal.setPreferredSize(new Dimension(0, 11));
        vertical.setOpaque(true);
        horizontal.setOpaque(true);
        vertical.setBackground(theme.panel());
        horizontal.setBackground(theme.panel());
        scrollPane.getViewport().setBackground(theme.field());
        scrollPane.setBackground(theme.panel());
    }

    /** Bouton plat à coins arrondis. {@code primary} pour l'accent coloré. */
    public static JButton button(String text, UiTheme theme, boolean primary) {
        RoundedButton button = new RoundedButton(theme, primary);
        button.setText(text);
        return button;
    }

    /** Repeint un bouton existant avec le style moderne. */
    public static void styleButton(AbstractButton button, UiTheme theme, boolean primary) {
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setForeground(primary ? theme.accentForeground() : theme.foreground());
        button.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 16, 7, 16));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    private static final class RoundedButton extends JButton {

        private static final long serialVersionUID = 1L;

        private final UiTheme theme;
        private final boolean primary;
        private boolean hover;

        RoundedButton(UiTheme theme, boolean primary) {
            this.theme = theme;
            this.primary = primary;
            styleButton(this, theme, primary);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color background;
            if (primary) {
                background = hover ? theme.accentHover() : theme.accent();
            } else {
                background = hover ? theme.buttonHover() : theme.buttonBackground();
            }
            if (!isEnabled()) {
                background = theme.buttonBackground();
            }
            g2.setColor(background);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            if (!primary) {
                g2.setColor(theme.border());
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public void updateUI() {
            super.updateUI();
            if (theme != null) {
                styleButton(this, theme, primary);
            }
        }
    }

    /** Petit séparateur 1px utilisable comme bordure de barre. */
    public static javax.swing.border.Border topBorder(UiTheme theme) {
        return javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, theme.border());
    }
}
