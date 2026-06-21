package fr.abdelnaim.skriptide;

import javax.swing.JTextPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SkriptHighlighter {

    private volatile List<SyntaxDefinition> addonSyntaxes = List.of();

    private static final Pattern SECTION_PATTERN = Pattern.compile(
            "(?im)^(\\s*)(command|function|on|options|variables|aliases|trigger"
                    + "|else\\s+if|if|else|loop|do\\s+while|while|every|at)"
                    + "\\b(?=[^\\n:]*:)"
    );
    private static final Pattern MEMBER_PATTERN = Pattern.compile(
            "(?im)^(\\s*)(permission|description|usage|aliases|executable by|cooldown"
                    + "|cooldown message|cooldown bypass|cooldown storage"
                    + "|permission message|no permission message)(?=\\s*:)"
    );
    private static final Pattern EFFECT_PATTERN = Pattern.compile(
            "(?im)^(\\s*)(cancel|stop|return|exit|delete|clear|set|add|remove|send"
                    + "|broadcast|give|teleport|wait|spawn|summon|play|kill)(?=\\s|$)"
    );
    private static final Pattern KEYWORD_PATTERN = Pattern.compile(
            "(?i)\\b(if|else|then|loop|while|and|or|not|is|isn't|contains|does"
                    + "|has|with|without|of|to|from|in|at|by|using|where)\\b"
    );
    private static final Pattern CONSTANT_PATTERN = Pattern.compile(
            "(?i)\\b(true|false|yes|no|on|off|none|null|now|player|event)\\b"
    );
    private static final Pattern NUMBER_PATTERN = Pattern.compile(
            "(?<![\\w.-])\\d+(?:\\.\\d+)?(?![\\w.-])"
    );
    private static final Pattern VALUE_PATTERN = Pattern.compile(
            "(?i)\\b(?:event|loop|arg)(?:-[a-z][\\w-]*)?(?:-\\d+)?\\b"
    );
    private static final Pattern TYPE_PATTERN = Pattern.compile(
            "(?i)\\b(player|players|text|string|number|integer|boolean|block|blocks"
                    + "|entity|entities|item|items|inventory|inventories|location"
                    + "|locations|vector|vectors|object|objects|offlineplayer"
                    + "|world|worlds|date|timespan|slot|slots)\\b"
    );
    private static final Pattern FUNCTION_PATTERN = Pattern.compile(
            "\\b[A-Za-z_][\\w-]*(?=\\s*\\()"
    );
    private static final Pattern STRING_FORMAT_PATTERN = Pattern.compile(
            "(?i)&[0-9a-fk-or]|<#[0-9a-f]{3,8}>"
                    + "|</?(?:bold|italic|underline|strikethrough|magic|reset"
                    + "|black|dark_(?:blue|green|aqua|red|purple|gray)"
                    + "|gray|gold|red|yellow|green|aqua|blue|light_purple|white)>"
    );

    public List<SyntaxSpan> tokenize(String text) {
        SyntaxTokenType[] types = new SyntaxTokenType[text.length()];
        Arrays.fill(types, SyntaxTokenType.NORMAL);

        scanStringsAndComments(text, types);
        scanInterpolations(text, types);
        scanVariables(text, types);
        applyPattern(text, types, STRING_FORMAT_PATTERN, SyntaxTokenType.STRING_FORMAT, true);
        applyPattern(text, types, SECTION_PATTERN, SyntaxTokenType.SECTION, 2);
        applyPattern(text, types, MEMBER_PATTERN, SyntaxTokenType.SECTION, 2);
        applyPattern(text, types, EFFECT_PATTERN, SyntaxTokenType.EFFECT, 2);
        applyPattern(text, types, FUNCTION_PATTERN, SyntaxTokenType.FUNCTION, false);
        applyPattern(text, types, VALUE_PATTERN, SyntaxTokenType.VALUE, false);
        applyPattern(text, types, TYPE_PATTERN, SyntaxTokenType.TYPE, false);
        applyPattern(text, types, CONSTANT_PATTERN, SyntaxTokenType.CONSTANT, false);
        applyPattern(text, types, NUMBER_PATTERN, SyntaxTokenType.NUMBER, false);
        applyPattern(text, types, KEYWORD_PATTERN, SyntaxTokenType.KEYWORD, false);
        applyAddonPatterns(text, types);

        return compact(types);
    }

    public void setAddonSyntaxes(List<SyntaxDefinition> syntaxes) {
        addonSyntaxes = List.copyOf(syntaxes);
    }

    public void highlight(JTextPane editor, SyntaxPalette palette) {
        StyledDocument document = editor.getStyledDocument();
        String text;
        try {
            text = document.getText(0, document.getLength());
        } catch (BadLocationException exception) {
            throw new IllegalStateException("Impossible de lire le document.", exception);
        }

        int caretPosition = editor.getCaretPosition();
        document.setCharacterAttributes(
                0,
                document.getLength(),
                attributesFor(SyntaxTokenType.NORMAL, palette),
                true
        );

        for (SyntaxSpan span : tokenize(text)) {
            if (span.type() != SyntaxTokenType.NORMAL) {
                document.setCharacterAttributes(
                        span.start(),
                        span.length(),
                        attributesFor(span.type(), palette),
                        true
                );
            }
        }

        editor.setCaretPosition(Math.min(caretPosition, document.getLength()));
    }

    private void scanStringsAndComments(String text, SyntaxTokenType[] types) {
        int index = 0;
        while (index < text.length()) {
            char character = text.charAt(index);

            if (character == '#') {
                int end = lineEnd(text, index);
                fill(types, index, end, SyntaxTokenType.COMMENT);
                index = end;
                continue;
            }

            if (character == '"') {
                int end = findStringEnd(text, index + 1);
                fill(types, index, end, SyntaxTokenType.STRING);
                index = end;
                continue;
            }

            index++;
        }
    }

    private void scanInterpolations(String text, SyntaxTokenType[] types) {
        int index = 0;
        while (index < text.length()) {
            if (text.charAt(index) != '%' || types[index] == SyntaxTokenType.COMMENT) {
                index++;
                continue;
            }

            int end = text.indexOf('%', index + 1);
            if (end < 0 || containsLineBreak(text, index, end)) {
                index++;
                continue;
            }

            fillUnlessComment(types, index, end + 1, SyntaxTokenType.INTERPOLATION);
            index = end + 1;
        }
    }

    private void scanVariables(String text, SyntaxTokenType[] types) {
        int index = 0;
        while (index < text.length()) {
            boolean optionInString = text.charAt(index) == '{'
                    && index + 1 < text.length()
                    && text.charAt(index + 1) == '@'
                    && types[index] == SyntaxTokenType.STRING;
            if (text.charAt(index) != '{'
                    || types[index] == SyntaxTokenType.COMMENT
                    || (types[index] == SyntaxTokenType.STRING && !optionInString)) {
                index++;
                continue;
            }

            int end = text.indexOf('}', index + 1);
            if (end < 0 || containsLineBreak(text, index, end)) {
                index++;
                continue;
            }

            SyntaxTokenType type = SyntaxTokenType.VARIABLE;
            if (index + 1 < end && text.charAt(index + 1) == '_') {
                type = SyntaxTokenType.LOCAL_VARIABLE;
            } else if (index + 1 < end && text.charAt(index + 1) == '@') {
                type = SyntaxTokenType.OPTION;
            }
            boolean nestedInInterpolation =
                    types[index] == SyntaxTokenType.INTERPOLATION;
            fillVariable(
                    types,
                    index,
                    end + 1,
                    type,
                    nestedInInterpolation
            );
            index = end + 1;
        }
    }

    private int findStringEnd(String text, int start) {
        int index = start;
        while (index < text.length()) {
            char character = text.charAt(index);
            if (character == '\\' && index + 1 < text.length()) {
                index += 2;
                continue;
            }
            if (character == '"') {
                if (index + 1 < text.length() && text.charAt(index + 1) == '"') {
                    index += 2;
                    continue;
                }
                return index + 1;
            }
            if (character == '\n') {
                return index;
            }
            index++;
        }
        return text.length();
    }

    private int lineEnd(String text, int start) {
        int end = text.indexOf('\n', start);
        return end < 0 ? text.length() : end;
    }

    private boolean containsLineBreak(String text, int start, int end) {
        for (int index = start; index < end; index++) {
            if (text.charAt(index) == '\n') {
                return true;
            }
        }
        return false;
    }

    private void applyPattern(
            String text,
            SyntaxTokenType[] types,
            Pattern pattern,
            SyntaxTokenType type,
            boolean insideString
    ) {
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            if (rangeCanBeStyled(types, matcher.start(), matcher.end(), insideString)) {
                fill(types, matcher.start(), matcher.end(), type);
            }
        }
    }

    private void applyAddonPatterns(String text, SyntaxTokenType[] types) {
        for (SyntaxDefinition syntax : addonSyntaxes) {
            String literal = syntax.pattern()
                    .replaceAll("%[^%]+%", " ")
                    .replaceAll("\\[[^]]+]", " ")
                    .replaceAll("[<>(){}]", " ")
                    .trim()
                    .split("\\s+")[0];
            if (literal.isBlank()) {
                continue;
            }
            Pattern pattern = Pattern.compile(
                    "(?i)\\b" + Pattern.quote(literal) + "\\b"
            );
            applyPattern(
                    text,
                    types,
                    pattern,
                    addonTokenType(syntax.kind()),
                    false
            );
        }
    }

    private SyntaxTokenType addonTokenType(String kind) {
        return switch (kind) {
            case "event", "section" -> SyntaxTokenType.SECTION;
            case "effect", "condition" -> SyntaxTokenType.EFFECT;
            case "type" -> SyntaxTokenType.TYPE;
            default -> SyntaxTokenType.FUNCTION;
        };
    }

    private void applyPattern(
            String text,
            SyntaxTokenType[] types,
            Pattern pattern,
            SyntaxTokenType type,
            int group
    ) {
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            int start = matcher.start(group);
            int end = matcher.end(group);
            if (rangeCanBeStyled(types, start, end, false)) {
                fill(types, start, end, type);
            }
        }
    }

    private boolean rangeCanBeStyled(
            SyntaxTokenType[] types,
            int start,
            int end,
            boolean insideString
    ) {
        SyntaxTokenType expected = insideString
                ? SyntaxTokenType.STRING
                : SyntaxTokenType.NORMAL;
        for (int index = start; index < end; index++) {
            if (types[index] != expected) {
                return false;
            }
        }
        return start < end;
    }

    private void fill(
            SyntaxTokenType[] types,
            int start,
            int end,
            SyntaxTokenType type
    ) {
        Arrays.fill(types, start, end, type);
    }

    private void fillUnlessComment(
            SyntaxTokenType[] types,
            int start,
            int end,
            SyntaxTokenType type
    ) {
        for (int index = start; index < end; index++) {
            if (types[index] != SyntaxTokenType.COMMENT) {
                types[index] = type;
            }
        }
    }

    private void fillVariable(
            SyntaxTokenType[] types,
            int start,
            int end,
            SyntaxTokenType type,
            boolean nestedInInterpolation
    ) {
        for (int index = start; index < end; index++) {
            if (types[index] == SyntaxTokenType.COMMENT) {
                continue;
            }
            if (!nestedInInterpolation
                    && types[index] == SyntaxTokenType.INTERPOLATION) {
                continue;
            }
            types[index] = type;
        }
    }

    private List<SyntaxSpan> compact(SyntaxTokenType[] types) {
        List<SyntaxSpan> spans = new ArrayList<>();
        if (types.length == 0) {
            return spans;
        }

        int start = 0;
        SyntaxTokenType current = types[0];
        for (int index = 1; index <= types.length; index++) {
            if (index == types.length || types[index] != current) {
                spans.add(new SyntaxSpan(start, index - start, current));
                if (index < types.length) {
                    start = index;
                    current = types[index];
                }
            }
        }
        return spans;
    }

    private SimpleAttributeSet attributesFor(
            SyntaxTokenType type,
            SyntaxPalette palette
    ) {
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setForeground(attributes, palette.color(type));
        StyleConstants.setBold(
                attributes,
                type == SyntaxTokenType.SECTION
                        || type == SyntaxTokenType.KEYWORD
                        || type == SyntaxTokenType.EFFECT
        );
        StyleConstants.setItalic(attributes, type == SyntaxTokenType.COMMENT);
        return attributes;
    }
}
