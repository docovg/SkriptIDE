package fr.abdelnaim.skriptide;

public final class GreetingServiceTest {

    private GreetingServiceTest() {
    }

    public static void main(String[] args) {
        run();
        System.out.println("Tous les tests sont passés.");
    }

    public static void run() {
        GreetingService service = new GreetingService();

        assertEquals("Bonjour, monde !", service.greet(null));
        assertEquals("Bonjour, monde !", service.greet("   "));
        assertEquals("Bonjour, Alice !", service.greet(" Alice "));
    }

    private static void assertEquals(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(
                    "Résultat attendu : \"" + expected + "\", résultat obtenu : \"" + actual + "\""
            );
        }
    }
}
