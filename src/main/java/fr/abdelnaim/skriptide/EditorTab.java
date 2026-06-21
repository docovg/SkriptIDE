package fr.abdelnaim.skriptide;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.Timer;
import javax.swing.event.CaretEvent;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.UndoManager;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Insets;
import java.nio.file.Path;
import java.util.function.Supplier;

public final class EditorTab extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int HIGHLIGHT_DELAY_MS = 180;
    private static final int EDITOR_TOP_GAP = 8;

    private final JTextPane editor = new JTextPane();
    private final JScrollPane scrollPane = new JScrollPane(editor);
    private final LineNumberView lineNumbers = new LineNumberView(editor);
    private final UndoManager undoManager = new UndoManager();
    private final SkriptHighlighter highlighter;
    private final Supplier<SyntaxPalette> paletteSupplier;
    private final Runnable stateChanged;
    private final Timer highlightTimer;
    private final CompletionController completionController;

    private Path file;
    private boolean modified;
    private boolean updatingDocument;

    public EditorTab(
            SkriptHighlighter highlighter,
            CompletionEngine completionEngine,
            Supplier<SyntaxPalette> paletteSupplier,
            Runnable stateChanged
    ) {
        this.highlighter = highlighter;
        this.paletteSupplier = paletteSupplier;
        this.stateChanged = stateChanged;
        this.highlightTimer = new Timer(
                HIGHLIGHT_DELAY_MS,
                event -> highlight()
        );
        highlightTimer.setRepeats(false);

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(EDITOR_TOP_GAP, 4, 4, 4));
        configureEditor();
        completionController = new CompletionController(editor, completionEngine);
        scrollPane.setRowHeaderView(lineNumbers);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void configureEditor() {
        editor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
        editor.setMargin(new Insets(12, 14, 12, 14));
        editor.setBorder(BorderFactory.createEmptyBorder());

        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                contentChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                contentChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                // Une recoloration ne modifie pas le fichier.
            }
        });
        editor.getDocument().addUndoableEditListener(event -> {
            if (event.getEdit() instanceof AbstractDocument.DefaultDocumentEvent edit
                    && edit.getType() == DocumentEvent.EventType.CHANGE) {
                return;
            }
            undoManager.addEdit(event.getEdit());
        });
        editor.addCaretListener(this::caretChanged);
    }

    public void load(Path file, String text) {
        this.file = file;
        setText(text);
        modified = false;
        undoManager.discardAllEdits();
        editor.setCaretPosition(0);
        stateChanged.run();
    }

    public void loadUntitled() {
        this.file = null;
        setText("");
        modified = false;
        undoManager.discardAllEdits();
        stateChanged.run();
    }

    private void setText(String text) {
        highlightTimer.stop();
        updatingDocument = true;
        editor.setText(text);
        updatingDocument = false;
        highlight();
    }

    private void contentChanged() {
        if (updatingDocument) {
            return;
        }
        modified = true;
        highlightTimer.restart();
        stateChanged.run();
    }

    private void caretChanged(CaretEvent event) {
        stateChanged.run();
    }

    public void highlight() {
        highlighter.highlight(editor, paletteSupplier.get());
    }

    public void applyPalette(SyntaxPalette palette) {
        editor.setBackground(palette.background());
        editor.setForeground(palette.color(SyntaxTokenType.NORMAL));
        editor.setSelectionColor(palette.selection());
        editor.setSelectedTextColor(palette.color(SyntaxTokenType.NORMAL));
        editor.setCaretColor(palette.caret());
        scrollPane.getViewport().setBackground(palette.background());
        lineNumbers.applyPalette(palette);
        highlight();
    }

    public void undo() {
        try {
            if (undoManager.canUndo()) {
                undoManager.undo();
            }
        } catch (CannotUndoException ignored) {
            java.awt.Toolkit.getDefaultToolkit().beep();
        }
    }

    public void redo() {
        try {
            if (undoManager.canRedo()) {
                undoManager.redo();
            }
        } catch (CannotRedoException ignored) {
            java.awt.Toolkit.getDefaultToolkit().beep();
        }
    }

    public int currentLine() {
        Element root = editor.getDocument().getDefaultRootElement();
        return root.getElementIndex(editor.getCaretPosition()) + 1;
    }

    public int currentColumn() {
        Element root = editor.getDocument().getDefaultRootElement();
        int lineIndex = root.getElementIndex(editor.getCaretPosition());
        return editor.getCaretPosition() - root.getElement(lineIndex).getStartOffset() + 1;
    }

    public LineStatistics lineStatistics() {
        return LineStatistics.from(editor.getText());
    }

    public String displayName() {
        return file == null ? "Sans titre" : file.getFileName().toString();
    }

    public String text() {
        return editor.getText();
    }

    public JTextPane editor() {
        return editor;
    }

    public Path file() {
        return file;
    }

    public void setFile(Path file) {
        this.file = file;
        stateChanged.run();
    }

    public void detachFromDeletedFile() {
        file = null;
        modified = true;
        stateChanged.run();
    }

    public boolean isModified() {
        return modified;
    }

    public void markSaved() {
        modified = false;
        stateChanged.run();
    }

    public void requestFocusInEditor() {
        editor.requestFocusInWindow();
    }

    public void stopPendingWork() {
        highlightTimer.stop();
        completionController.hide();
    }
}
