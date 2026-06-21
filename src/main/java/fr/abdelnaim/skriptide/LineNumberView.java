package fr.abdelnaim.skriptide;

import javax.swing.JComponent;
import javax.swing.JTextPane;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;

public final class LineNumberView extends JComponent
        implements DocumentListener, CaretListener {

    private static final long serialVersionUID = 1L;
    private static final int HORIZONTAL_PADDING = 9;

    private final JTextPane editor;
    private Color foreground = SyntaxPalette.color("#777777");
    private Color background = SyntaxPalette.color("#F0F0F0");
    private Color activeForeground = SyntaxPalette.color("#202124");
    private Color activeBackground = SyntaxPalette.color("#E2E2E2");
    private int lastDigits;

    public LineNumberView(JTextPane editor) {
        this.editor = editor;
        setOpaque(true);
        setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        editor.getDocument().addDocumentListener(this);
        editor.addCaretListener(this);
        updatePreferredWidth();
    }

    public void applyPalette(SyntaxPalette palette) {
        boolean dark = relativeLuminance(palette.background()) < 0.35;
        if (dark) {
            background = SyntaxPalette.color("#181818");
            foreground = SyntaxPalette.color("#858585");
            activeBackground = SyntaxPalette.color("#252525");
            activeForeground = SyntaxPalette.color("#E6E6E6");
        } else {
            background = SyntaxPalette.color("#F3F3F3");
            foreground = SyntaxPalette.color("#777777");
            activeBackground = SyntaxPalette.color("#E5E5E5");
            activeForeground = SyntaxPalette.color("#202124");
        }
        setBackground(background);
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        size.height = editor.getPreferredSize().height;
        return size;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        Graphics2D graphics2D = (Graphics2D) graphics.create();
        graphics2D.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON
        );
        graphics2D.setFont(getFont());

        FontMetrics metrics = graphics2D.getFontMetrics();
        Rectangle clip = graphics2D.getClipBounds();
        Element root = editor.getDocument().getDefaultRootElement();
        int activeLine = root.getElementIndex(editor.getCaretPosition());

        int startOffset = editor.viewToModel2D(
                new java.awt.Point(0, Math.max(0, clip.y))
        );
        int endOffset = editor.viewToModel2D(
                new java.awt.Point(0, clip.y + clip.height)
        );
        int startLine = Math.max(0, root.getElementIndex(startOffset));
        int endLine = Math.min(
                root.getElementCount() - 1,
                root.getElementIndex(Math.max(startOffset, endOffset))
        );

        for (int line = startLine; line <= endLine; line++) {
            paintLineNumber(graphics2D, metrics, root, line, line == activeLine);
        }
        graphics2D.dispose();
    }

    private void paintLineNumber(
            Graphics2D graphics,
            FontMetrics metrics,
            Element root,
            int line,
            boolean active
    ) {
        try {
            Rectangle2D lineBounds = editor.modelToView2D(
                    root.getElement(line).getStartOffset()
            );
            if (lineBounds == null) {
                return;
            }

            int y = (int) Math.round(lineBounds.getY());
            int height = Math.max(
                    metrics.getHeight(),
                    (int) Math.ceil(lineBounds.getHeight())
            );
            if (active) {
                graphics.setColor(activeBackground);
                graphics.fillRect(0, y, getWidth(), height);
            }

            String number = Integer.toString(line + 1);
            int x = getWidth() - HORIZONTAL_PADDING - metrics.stringWidth(number);
            int baseline = y + metrics.getAscent()
                    + Math.max(0, (height - metrics.getHeight()) / 2);

            graphics.setColor(active ? activeForeground : foreground);
            graphics.drawString(number, x, baseline);
        } catch (BadLocationException ignored) {
            // Le document a pu changer entre le calcul et le rendu.
        }
    }

    private void updatePreferredWidth() {
        int lineCount = editor.getDocument().getDefaultRootElement().getElementCount();
        int digits = Math.max(2, Integer.toString(lineCount).length());
        if (digits == lastDigits) {
            repaint();
            return;
        }

        lastDigits = digits;
        FontMetrics metrics = getFontMetrics(getFont());
        int width = HORIZONTAL_PADDING * 2 + metrics.charWidth('0') * digits;
        setPreferredSize(new Dimension(width, editor.getPreferredSize().height));
        revalidate();
        repaint();
    }

    @Override
    public void insertUpdate(DocumentEvent event) {
        updatePreferredWidth();
    }

    @Override
    public void removeUpdate(DocumentEvent event) {
        updatePreferredWidth();
    }

    @Override
    public void changedUpdate(DocumentEvent event) {
        repaint();
    }

    @Override
    public void caretUpdate(CaretEvent event) {
        repaint();
    }

    private double relativeLuminance(Color color) {
        return 0.2126 * channel(color.getRed())
                + 0.7152 * channel(color.getGreen())
                + 0.0722 * channel(color.getBlue());
    }

    private double channel(int value) {
        double normalized = value / 255.0;
        return normalized <= 0.04045
                ? normalized / 12.92
                : Math.pow((normalized + 0.055) / 1.055, 2.4);
    }
}
