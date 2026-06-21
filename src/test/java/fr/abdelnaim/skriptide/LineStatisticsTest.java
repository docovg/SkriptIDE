package fr.abdelnaim.skriptide;

public final class LineStatisticsTest {

    private LineStatisticsTest() {
    }

    public static void run() {
        assertStatistics("", 1, 0);
        assertStatistics("on join:", 1, 1);
        assertStatistics("# commentaire\n\n    \non join:\n    send \"Bonjour\"", 5, 2);
        assertStatistics("on join:\n    send \"# pas un commentaire\"\n", 3, 2);
        assertStatistics("## documentation\n# commentaire", 2, 0);
    }

    private static void assertStatistics(
            String text,
            int expectedTotal,
            int expectedCode
    ) {
        LineStatistics statistics = LineStatistics.from(text);
        if (statistics.totalLines() != expectedTotal
                || statistics.codeLines() != expectedCode) {
            throw new AssertionError(
                    "Statistiques attendues : total=" + expectedTotal
                            + ", code=" + expectedCode
                            + " ; obtenues : " + statistics
            );
        }
    }
}
