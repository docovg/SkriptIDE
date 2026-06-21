package fr.abdelnaim.skriptide;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultEditorKit;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CompletionController {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{\\d+:([^}]*)}");

    private final JTextPane editor;
    private final CompletionEngine engine;
    private final JPopupMenu popup = new JPopupMenu();
    private final DefaultListModel<CompletionItem> model = new DefaultListModel<>();
    private final JList<CompletionItem> list = new JList<>(model);
    private final Timer timer;
    private final Action defaultUp;
    private final Action defaultDown;
    private final List<int[]> placeholders = new ArrayList<>();
    private boolean inserting;
    private int placeholderIndex;

    public CompletionController(JTextPane editor, CompletionEngine engine) {
        this.editor = editor;
        this.engine = engine;
        defaultUp = editor.getActionMap().get(DefaultEditorKit.upAction);
        defaultDown = editor.getActionMap().get(DefaultEditorKit.downAction);
        timer = new Timer(220, event -> show(false));
        timer.setRepeats(false);
        configurePopup();
        configureBindings();
        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                schedule();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                hide();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
            }
        });
    }

    private void configurePopup() {
        list.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new CompletionRenderer());
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(420, 220));
        popup.setBorder(javax.swing.BorderFactory.createLineBorder(
                SyntaxPalette.color("#00A7D0"), 2
        ));
        popup.add(scroll);
        list.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2) {
                    accept();
                }
            }
        });
    }

    private void configureBindings() {
        editor.getInputMap().put(
                KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, java.awt.event.InputEvent.CTRL_DOWN_MASK),
                "completion.force"
        );
        editor.getActionMap().put("completion.force", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                show(true);
            }
        });
        bind(KeyEvent.VK_DOWN, "completion.down", () -> move(1, defaultDown));
        bind(KeyEvent.VK_UP, "completion.up", () -> move(-1, defaultUp));
        bind(KeyEvent.VK_ESCAPE, "completion.hide", this::hide);
        bind(KeyEvent.VK_ENTER, "completion.accept", this::acceptOrNewLine);
        bind(KeyEvent.VK_TAB, "completion.tab", this::acceptOrNextPlaceholder);
    }

    private void bind(int key, String name, Runnable action) {
        editor.getInputMap().put(KeyStroke.getKeyStroke(key, 0), name);
        editor.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    private void schedule() {
        if (!inserting && currentPrefix().length() >= 2) {
            timer.restart();
        }
    }

    private void show(boolean forced) {
        List<CompletionItem> items = engine.complete(editor.getText(), editor.getCaretPosition());
        if (items.isEmpty() || (!forced && currentPrefix().length() < 2)) {
            hide();
            return;
        }
        model.clear();
        items.forEach(model::addElement);
        list.setSelectedIndex(0);
        try {
            java.awt.geom.Rectangle2D rectangle = editor.modelToView2D(editor.getCaretPosition());
            popup.show(editor, (int) rectangle.getX(), (int) (rectangle.getY() + rectangle.getHeight()));
            editor.requestFocusInWindow();
        } catch (BadLocationException ignored) {
            hide();
        }
    }

    private void move(int direction, Action fallback) {
        if (!popup.isVisible()) {
            if (fallback != null) {
                fallback.actionPerformed(new ActionEvent(editor, ActionEvent.ACTION_PERFORMED, ""));
            }
            return;
        }
        int next = Math.max(0, Math.min(model.size() - 1, list.getSelectedIndex() + direction));
        list.setSelectedIndex(next);
        list.ensureIndexIsVisible(next);
    }

    private void acceptOrNewLine() {
        if (popup.isVisible()) {
            accept();
        } else {
            editor.replaceSelection(System.lineSeparator());
        }
    }

    private void acceptOrNextPlaceholder() {
        if (popup.isVisible()) {
            accept();
        } else if (!selectNextPlaceholder()) {
            editor.replaceSelection("\t");
        }
    }

    private void accept() {
        CompletionItem item = list.getSelectedValue();
        if (item == null) {
            return;
        }
        hide();
        int caret = editor.getCaretPosition();
        int start = CompletionEngine.prefixStart(editor.getText(), caret);
        Snippet snippet = expand(item.insertText(), start);
        inserting = true;
        try {
            editor.getDocument().remove(start, caret - start);
            editor.getDocument().insertString(start, snippet.text(), null);
            placeholders.clear();
            placeholders.addAll(snippet.placeholders());
            placeholderIndex = 0;
            if (!selectNextPlaceholder()) {
                editor.setCaretPosition(start + snippet.text().length());
            }
        } catch (BadLocationException ignored) {
            // Le document a changé pendant la sélection.
        } finally {
            inserting = false;
        }
    }

    private Snippet expand(String text, int insertionStart) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder builder = new StringBuilder();
        List<int[]> ranges = new ArrayList<>();
        int cursor = 0;
        while (matcher.find()) {
            builder.append(text, cursor, matcher.start());
            int start = insertionStart + builder.length();
            builder.append(matcher.group(1));
            ranges.add(new int[]{start, insertionStart + builder.length()});
            cursor = matcher.end();
        }
        builder.append(text.substring(cursor));
        return new Snippet(builder.toString(), ranges);
    }

    private boolean selectNextPlaceholder() {
        if (placeholderIndex >= placeholders.size()) {
            placeholders.clear();
            return false;
        }
        int[] range = placeholders.get(placeholderIndex++);
        editor.select(range[0], range[1]);
        return true;
    }

    private String currentPrefix() {
        int caret = editor.getCaretPosition();
        int start = CompletionEngine.prefixStart(editor.getText(), caret);
        return editor.getText().substring(start, caret);
    }

    public void hide() {
        timer.stop();
        popup.setVisible(false);
    }

    private record Snippet(String text, List<int[]> placeholders) {
    }

    private static final class CompletionRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(
                JList<?> source,
                Object value,
                int index,
                boolean selected,
                boolean focused
        ) {
            super.getListCellRendererComponent(source, value, index, selected, focused);
            CompletionItem item = (CompletionItem) value;
            setText("<html><b>" + item.label() + "</b> <span style='color:#888888'>"
                    + item.kind() + " — " + item.origin() + "</span><br>"
                    + item.description() + "</html>");
            return this;
        }
    }
}
