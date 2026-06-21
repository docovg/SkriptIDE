package fr.abdelnaim.skriptide;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SimpleJson {

    private SimpleJson() {
    }

    public static Object parse(String json) {
        Parser parser = new Parser(json);
        Object value = parser.readValue();
        parser.skipWhitespace();
        if (!parser.isEnd()) {
            throw new IllegalArgumentException("Contenu JSON inattendu à la position " + parser.index);
        }
        return value;
    }

    public static String stringify(Object value) {
        StringBuilder builder = new StringBuilder();
        write(value, builder, 0);
        builder.append('\n');
        return builder.toString();
    }

    private static void write(Object value, StringBuilder builder, int indent) {
        if (value == null) {
            builder.append("null");
        } else if (value instanceof String text) {
            builder.append('"').append(escape(text)).append('"');
        } else if (value instanceof Number || value instanceof Boolean) {
            builder.append(value);
        } else if (value instanceof Map<?, ?> map) {
            builder.append("{\n");
            int index = 0;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                indent(builder, indent + 2);
                builder.append('"').append(escape(String.valueOf(entry.getKey()))).append("\": ");
                write(entry.getValue(), builder, indent + 2);
                if (++index < map.size()) {
                    builder.append(',');
                }
                builder.append('\n');
            }
            indent(builder, indent);
            builder.append('}');
        } else if (value instanceof List<?> list) {
            builder.append("[\n");
            for (int index = 0; index < list.size(); index++) {
                indent(builder, indent + 2);
                write(list.get(index), builder, indent + 2);
                if (index + 1 < list.size()) {
                    builder.append(',');
                }
                builder.append('\n');
            }
            indent(builder, indent);
            builder.append(']');
        } else {
            throw new IllegalArgumentException("Type JSON non pris en charge : " + value.getClass());
        }
    }

    private static void indent(StringBuilder builder, int count) {
        builder.append(" ".repeat(count));
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static final class Parser {

        private final String text;
        private int index;

        private Parser(String text) {
            this.text = text;
        }

        private Object readValue() {
            skipWhitespace();
            if (isEnd()) {
                throw error("Valeur JSON attendue");
            }
            return switch (text.charAt(index)) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't' -> readLiteral("true", Boolean.TRUE);
                case 'f' -> readLiteral("false", Boolean.FALSE);
                case 'n' -> readLiteral("null", null);
                default -> readNumber();
            };
        }

        private Map<String, Object> readObject() {
            expect('{');
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (consume('}')) {
                return map;
            }
            while (true) {
                skipWhitespace();
                String key = readString();
                skipWhitespace();
                expect(':');
                map.put(key, readValue());
                skipWhitespace();
                if (consume('}')) {
                    return map;
                }
                expect(',');
            }
        }

        private List<Object> readArray() {
            expect('[');
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (consume(']')) {
                return list;
            }
            while (true) {
                list.add(readValue());
                skipWhitespace();
                if (consume(']')) {
                    return list;
                }
                expect(',');
            }
        }

        private String readString() {
            expect('"');
            StringBuilder builder = new StringBuilder();
            while (!isEnd()) {
                char character = text.charAt(index++);
                if (character == '"') {
                    return builder.toString();
                }
                if (character != '\\') {
                    builder.append(character);
                    continue;
                }
                if (isEnd()) {
                    throw error("Échappement JSON incomplet");
                }
                char escaped = text.charAt(index++);
                switch (escaped) {
                    case '"', '\\', '/' -> builder.append(escaped);
                    case 'b' -> builder.append('\b');
                    case 'f' -> builder.append('\f');
                    case 'n' -> builder.append('\n');
                    case 'r' -> builder.append('\r');
                    case 't' -> builder.append('\t');
                    case 'u' -> builder.append(readUnicode());
                    default -> throw error("Échappement JSON invalide");
                }
            }
            throw error("Chaîne JSON non fermée");
        }

        private char readUnicode() {
            if (index + 4 > text.length()) {
                throw error("Unicode JSON incomplet");
            }
            try {
                char value = (char) Integer.parseInt(text.substring(index, index + 4), 16);
                index += 4;
                return value;
            } catch (NumberFormatException exception) {
                throw error("Unicode JSON invalide");
            }
        }

        private Object readNumber() {
            int start = index;
            if (text.charAt(index) == '-') {
                index++;
            }
            while (!isEnd() && Character.isDigit(text.charAt(index))) {
                index++;
            }
            if (!isEnd() && text.charAt(index) == '.') {
                index++;
                while (!isEnd() && Character.isDigit(text.charAt(index))) {
                    index++;
                }
            }
            if (start == index) {
                throw error("Nombre JSON attendu");
            }
            String number = text.substring(start, index);
            try {
                return number.contains(".") ? Double.parseDouble(number) : Long.parseLong(number);
            } catch (NumberFormatException exception) {
                throw error("Nombre JSON invalide");
            }
        }

        private Object readLiteral(String literal, Object value) {
            if (!text.startsWith(literal, index)) {
                throw error("Valeur JSON invalide");
            }
            index += literal.length();
            return value;
        }

        private void skipWhitespace() {
            while (!isEnd() && Character.isWhitespace(text.charAt(index))) {
                index++;
            }
        }

        private boolean consume(char character) {
            if (!isEnd() && text.charAt(index) == character) {
                index++;
                return true;
            }
            return false;
        }

        private void expect(char character) {
            if (!consume(character)) {
                throw error("'" + character + "' attendu");
            }
        }

        private boolean isEnd() {
            return index >= text.length();
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " à la position " + index);
        }
    }
}
