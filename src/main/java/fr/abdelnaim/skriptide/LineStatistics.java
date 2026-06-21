package fr.abdelnaim.skriptide;

public record LineStatistics(int totalLines, int codeLines) {

    public static LineStatistics from(String text) {
        if (text.isEmpty()) {
            return new LineStatistics(1, 0);
        }

        String[] lines = text.split("\\R", -1);
        int codeLines = 0;
        for (String line : lines) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                codeLines++;
            }
        }
        return new LineStatistics(lines.length, codeLines);
    }
}
