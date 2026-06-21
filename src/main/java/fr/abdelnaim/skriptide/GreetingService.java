package fr.abdelnaim.skriptide;

public final class GreetingService {

    public String greet(String name) {
        String normalizedName = name == null ? "" : name.trim();

        if (normalizedName.isEmpty()) {
            normalizedName = "monde";
        }

        return "Bonjour, " + normalizedName + " !";
    }
}

