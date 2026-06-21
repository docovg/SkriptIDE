package fr.abdelnaim.skriptide;

import java.nio.file.Path;

public final class MacOsIntegration {

    private MacOsIntegration() {
    }

    public static void localizeApplicationMenu() {
        if (!System.getProperty("os.name", "").toLowerCase().contains("mac")) {
            return;
        }

        try {
            System.load(nativeLibraryPath().toString());
            localizeApplicationMenuNative();
        } catch (LinkageError ignored) {
            // Le lancement Java standard reste utilisable sans la bibliothèque macOS.
        }
    }

    private static Path nativeLibraryPath() {
        Path javaHome = Path.of(System.getProperty("java.home"));
        Path appContents = javaHome.resolve("../../..").normalize();
        return appContents.resolve("app/libskriptide_macos.dylib");
    }

    private static native void localizeApplicationMenuNative();
}
