package fr.abdelnaim.skriptide;

import javax.swing.SwingUtilities;

public final class Main {

    private static ApplicationController applicationController;

    private Main() {
    }

    public static void main(String[] args) {
        configureMacOs();

        SwingUtilities.invokeLater(() -> {
            applicationController = new ApplicationController();
            applicationController.start();
        });
    }

    private static void configureMacOs() {
        if (!System.getProperty("os.name", "").toLowerCase().contains("mac")) {
            return;
        }

        System.setProperty("apple.laf.useScreenMenuBar", "true");
        System.setProperty("apple.awt.application.name", "Skript IDE");
        System.setProperty("apple.awt.application.appearance", "system");
    }
}
