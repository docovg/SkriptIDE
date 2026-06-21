package fr.abdelnaim.skriptide;

import java.awt.Desktop;
import java.awt.EventQueue;
import java.awt.Frame;
import java.awt.Window;
import java.awt.desktop.QuitResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JOptionPane;

public final class ApplicationController {

    private final RecentProjectsStore recentProjectsStore = new RecentProjectsStore();
    private final ProjectService projectService = new ProjectService();

    private Window activeWindow;

    public void start() {
        configureDesktopHandlers();
        showWelcome();
        MacOsIntegration.localizeApplicationMenu();
    }

    public void showWelcome() {
        disposeActiveWindow();
        WelcomeFrame welcome = new WelcomeFrame(
                recentProjectsStore,
                projectService,
                this::openProject
        );
        activeWindow = welcome;
        welcome.setVisible(true);
        EventQueue.invokeLater(() -> {
            welcome.setState(Frame.NORMAL);
            welcome.toFront();
            welcome.requestFocus();
        });
    }

    public void openProject(Path projectDirectory) {
        Path normalizedProject = projectDirectory.toAbsolutePath().normalize();
        if (!Files.isDirectory(normalizedProject)) {
            JOptionPane.showMessageDialog(
                    activeWindow,
                    "Le dossier du projet n’existe pas ou n’est pas accessible.",
                    "Projet invalide",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        recentProjectsStore.add(normalizedProject);
        MainFrame frame = new MainFrame(normalizedProject, this::showWelcome);
        disposeActiveWindow();
        activeWindow = frame;
        frame.setVisible(true);
        frame.toFront();
        frame.requestFocus();
    }

    private void configureDesktopHandlers() {
        if (!Desktop.isDesktopSupported()) {
            return;
        }

        Desktop desktop = Desktop.getDesktop();
        if (desktop.isSupported(Desktop.Action.APP_ABOUT)) {
            desktop.setAboutHandler(event -> showAbout());
        }
        if (desktop.isSupported(Desktop.Action.APP_PREFERENCES)) {
            desktop.setPreferencesHandler(event -> openPreferences());
        }
        if (desktop.isSupported(Desktop.Action.APP_QUIT_HANDLER)) {
            desktop.setQuitHandler((event, response) -> requestQuit(response));
        }
    }

    private void showAbout() {
        if (activeWindow instanceof MainFrame frame) {
            frame.showAboutDialog();
        } else if (activeWindow instanceof WelcomeFrame frame) {
            frame.showAboutDialog();
        }
    }

    private void openPreferences() {
        if (activeWindow instanceof MainFrame frame) {
            frame.openPreferences();
        } else if (activeWindow instanceof WelcomeFrame frame) {
            frame.openPreferences();
        }
    }

    private void requestQuit(QuitResponse response) {
        response.cancelQuit();
        if (activeWindow instanceof MainFrame frame) {
            frame.requestExit();
        } else {
            disposeActiveWindow();
        }
    }

    private void disposeActiveWindow() {
        if (activeWindow != null) {
            activeWindow.dispose();
            activeWindow = null;
        }
    }
}
