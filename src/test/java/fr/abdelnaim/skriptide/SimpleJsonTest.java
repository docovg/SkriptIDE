package fr.abdelnaim.skriptide;

import java.util.List;
import java.util.Map;

public final class SimpleJsonTest {

    private SimpleJsonTest() {
    }

    public static void run() {
        Map<String, Object> value = Map.of(
                "name", "SkBee",
                "enabled", true,
                "syntaxes", List.of(Map.of("kind", "effect", "pattern", "draw particle"))
        );
        Object parsed = SimpleJson.parse(SimpleJson.stringify(value));
        if (!(parsed instanceof Map<?, ?> map)
                || !map.get("name").equals("SkBee")
                || !map.get("enabled").equals(Boolean.TRUE)) {
            throw new AssertionError("Le round-trip JSON a échoué.");
        }
    }
}
