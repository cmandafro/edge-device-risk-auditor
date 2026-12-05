package dev.chernet.edra;

import dev.chernet.edra.presentation.EdraApp;
import javafx.application.Application;

/**
 * Launches the auditor. This class does not extend Application on purpose: Java refuses to start a
 * main class that does when JavaFX is loaded from the class path, as it is in this build.
 */
public class Main {

    public static void main(String[] args) {
        Application.launch(EdraApp.class, args);
    }
}