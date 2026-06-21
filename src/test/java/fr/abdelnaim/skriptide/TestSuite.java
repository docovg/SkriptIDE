package fr.abdelnaim.skriptide;

public final class TestSuite {

    private TestSuite() {
    }

    public static void main(String[] args) {
        GreetingServiceTest.run();
        SkriptHighlighterTest.run();
        EditorPreferencesTest.run();
        ThemeManagerTest.run();
        LineStatisticsTest.run();
        ProjectServiceTest.run();
        RecentProjectsStoreTest.run();
        SimpleJsonTest.run();
        CompletionEngineTest.run();
        AddonCatalogServiceTest.run();
        CompileServiceTest.run();
        ProjectFileOperationsTest.run();
        ProjectExplorerPanelTest.run();

        System.out.println("Tous les tests sont passés.");
    }
}
