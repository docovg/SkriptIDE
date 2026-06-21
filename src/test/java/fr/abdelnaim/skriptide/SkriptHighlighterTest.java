package fr.abdelnaim.skriptide;

import javax.swing.JTextPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.undo.UndoManager;
import java.util.List;

public final class SkriptHighlighterTest {

    private SkriptHighlighterTest() {
    }

    public static void run() {
        SkriptHighlighter highlighter = new SkriptHighlighter();
        String script = """
                # commentaire
                options:
                    prefix: "&6[Serveur]"
                command /bonjour <player>:
                    trigger:
                        set {_cible} to arg-player
                        set {visites::%uuid of player%} to 12
                        if {_cible} is online:
                            send "{@prefix} Bonjour %name of {_cible}% !" to player
                        else:
                            cancel event
                function saluer(cible: player) :: text:
                    return "Bonjour"
                """;

        List<SyntaxSpan> spans = highlighter.tokenize(script);
        assertType(script, spans, "# commentaire", SyntaxTokenType.COMMENT);
        assertType(script, spans, "options", SyntaxTokenType.SECTION);
        assertType(script, spans, "\"&6[Serveur]\"", SyntaxTokenType.STRING);
        assertType(script, spans, "&6", SyntaxTokenType.STRING_FORMAT);
        assertType(script, spans, "{_cible}", SyntaxTokenType.LOCAL_VARIABLE);
        assertType(script, spans, "{visites::%uuid of player%}", SyntaxTokenType.VARIABLE);
        assertType(script, spans, "%uuid of player%", SyntaxTokenType.INTERPOLATION);
        assertType(script, spans, "{@prefix}", SyntaxTokenType.OPTION);
        assertType(script, spans, "%name of {_cible}%", SyntaxTokenType.INTERPOLATION);
        assertType(script, spans, "12", SyntaxTokenType.NUMBER);
        assertType(script, spans, "if", SyntaxTokenType.SECTION);
        assertType(script, spans, "cancel", SyntaxTokenType.EFFECT);
        assertType(script, spans, "arg-player", SyntaxTokenType.VALUE);
        assertType(script, spans, "player", SyntaxTokenType.TYPE);
        assertType(script, spans, "saluer", SyntaxTokenType.FUNCTION);

        String hashInString = "send \"Ce # reste du texte\" # vrai commentaire";
        List<SyntaxSpan> hashSpans = highlighter.tokenize(hashInString);
        int firstHash = hashInString.indexOf('#');
        int secondHash = hashInString.lastIndexOf('#');
        assertEquals(SyntaxTokenType.STRING, typeAt(hashSpans, firstHash));
        assertEquals(SyntaxTokenType.COMMENT, typeAt(hashSpans, secondHash));

        verifyHighlightDoesNotChangeContentOrUndo(highlighter);
    }

    private static void verifyHighlightDoesNotChangeContentOrUndo(
            SkriptHighlighter highlighter
    ) {
        JTextPane editor = new JTextPane();
        UndoManager undoManager = new UndoManager();
        int[] contentEvents = {0};

        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                contentEvents[0]++;
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                contentEvents[0]++;
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
            }
        });
        editor.getDocument().addUndoableEditListener(event -> {
            if (event.getEdit() instanceof AbstractDocument.DefaultDocumentEvent edit
                    && edit.getType() == DocumentEvent.EventType.CHANGE) {
                return;
            }
            undoManager.addEdit(event.getEdit());
        });

        editor.setText("on join:\n    send \"Bonjour %player%\"");
        String before = editor.getText();
        int eventsBeforeHighlight = contentEvents[0];
        editor.setCaretPosition(5);

        highlighter.highlight(editor, SyntaxPalette.defaults(EditorTheme.DARK));

        assertEquals(before, editor.getText());
        assertEquals(5, editor.getCaretPosition());
        assertEquals(eventsBeforeHighlight, contentEvents[0]);
        undoManager.undo();
        assertEquals("", editor.getText());
    }

    private static void assertType(
            String text,
            List<SyntaxSpan> spans,
            String token,
            SyntaxTokenType expected
    ) {
        int start = text.indexOf(token);
        if (start < 0) {
            throw new AssertionError("Token de test absent : " + token);
        }

        for (int index = start; index < start + token.length(); index++) {
            SyntaxTokenType actual = typeAt(spans, index);
            if (actual == expected) {
                return;
            }
        }
        throw new AssertionError(
                "Type attendu pour \"" + token + "\" : " + expected
                        + ", type obtenu : " + typeAt(spans, start)
        );
    }

    private static SyntaxTokenType typeAt(List<SyntaxSpan> spans, int position) {
        for (SyntaxSpan span : spans) {
            if (position >= span.start() && position < span.start() + span.length()) {
                return span.type();
            }
        }
        throw new AssertionError("Aucun type à la position " + position);
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(
                    "Attendu : " + expected + ", obtenu : " + actual
            );
        }
    }
}
