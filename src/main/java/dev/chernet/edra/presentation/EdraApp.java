package dev.chernet.edra.presentation;

import dev.chernet.edra.domain.CdpRule;
import dev.chernet.edra.domain.CiscoConfigParser;
import dev.chernet.edra.domain.EosMatcher;
import dev.chernet.edra.domain.ExecTimeoutRule;
import dev.chernet.edra.domain.HttpServerRule;
import dev.chernet.edra.domain.PasswordEncryptionRule;
import dev.chernet.edra.domain.PasswordRule;
import dev.chernet.edra.domain.RemoteLoggingRule;
import dev.chernet.edra.domain.Rule;
import dev.chernet.edra.domain.SnmpCommunityRule;
import dev.chernet.edra.domain.SshVersionRule;
import dev.chernet.edra.domain.TelnetRule;
import dev.chernet.edra.domain.VtyAccessClassRule;
import dev.chernet.edra.infrastructure.CredentialStore;
import dev.chernet.edra.infrastructure.CsvExporter;
import dev.chernet.edra.infrastructure.DeviceRepository;
import dev.chernet.edra.infrastructure.EolDatabase;
import dev.chernet.edra.service.CollectorService;
import dev.chernet.edra.service.RiskScorer;
import dev.chernet.edra.service.ScanService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The JavaFX application: builds the services, the four screens, and the sidebar that moves between
 * them. Data lives in ~/.edra, outside the project folder, so nothing local is ever committed.
 */
public class EdraApp extends Application {

    private static final Path DATA_DIR = Path.of(System.getProperty("user.home"), ".edra");
    private static final int TIMEOUT_SECONDS = 10;
    private static final int MAX_ATTEMPTS = 3;
    private static final Duration RETRY_DELAY = Duration.ofSeconds(2);
    private static final int SCAN_THREADS = 4;
    private static final String CREDENTIALS_TEMPLATE = """
            # Device logins for the Edge Device Risk Auditor. Keep this file private.
            # Add one username and password per credential name used on the Devices screen:
            # lab.username=auditor
            # lab.password=change-me
            """;

    private final List<String> startupWarnings = new ArrayList<>();
    private final BorderPane root = new BorderPane();
    private final List<Button> navButtons = new ArrayList<>();
    private DeviceRepository repository;
    private ScanService service;

    @Override
    public void start(Stage stage) {
        try {
            Files.createDirectories(DATA_DIR);
            repository = new DeviceRepository("jdbc:sqlite:" + DATA_DIR.resolve("edra.db"));
            CollectorService collector =
                    new CollectorService(loadCredentials(), TIMEOUT_SECONDS, MAX_ATTEMPTS, RETRY_DELAY);
            service = new ScanService(repository, collector, new CiscoConfigParser(), allRules(),
                    new EosMatcher(loadEolData()), new RiskScorer(), new CsvExporter(), SCAN_THREADS);
        } catch (IOException | SQLException e) {
            new Alert(Alert.AlertType.ERROR, "The auditor could not start: " + e.getMessage()).showAndWait();
            Platform.exit();
            return;
        }

        FindingsController findings = new FindingsController();
        HistoryController history = new HistoryController(service);
        DevicesController devices = new DevicesController(service);
        DashboardController dashboard = new DashboardController(service, result -> {
            findings.show(result);
            select(2, findings.view());
        });

        VBox sidebar = new VBox(
                new Label("Edge Device\nRisk Auditor"),
                navButton("Dashboard", 0, dashboard.view(), () -> { }),
                navButton("Devices", 1, devices.view(), devices::refresh),
                navButton("Findings", 2, findings.view(), () -> { }),
                navButton("History and reports", 3, history.view(), history::refresh));
        sidebar.getStyleClass().add("sidebar");
        sidebar.getChildren().get(0).getStyleClass().add("app-title");
        root.setLeft(sidebar);
        select(0, dashboard.view());

        Scene scene = new Scene(root, 1180, 760);
        scene.getStylesheets().add(getClass().getResource("/edra.css").toExternalForm());
        stage.setTitle("Edge Device Risk Auditor");
        stage.setScene(scene);
        stage.show();
        startupWarnings.forEach(warning -> new Alert(Alert.AlertType.WARNING, warning).showAndWait());
    }

    @Override
    public void stop() throws SQLException {
        if (service != null) {
            service.stopScan();
        }
        if (repository != null) {
            repository.close();
        }
    }

    private Button navButton(String text, int index, Node screen, Runnable onOpen) {
        Button button = new Button(text);
        button.getStyleClass().add("nav");
        button.setOnAction(event -> {
            onOpen.run();
            select(index, screen);
        });
        navButtons.add(button);
        return button;
    }

    private void select(int index, Node screen) {
        for (int i = 0; i < navButtons.size(); i++) {
            navButtons.get(i).getStyleClass().remove("nav-active");
            if (i == index) {
                navButtons.get(i).getStyleClass().add("nav-active");
            }
        }
        root.setCenter(screen);
    }

    // On first run, create an empty, owner-only credentials file and tell the owner where it is.
    private CredentialStore loadCredentials() throws IOException {
        Path file = DATA_DIR.resolve("credentials.properties");
        if (Files.notExists(file)) {
            Files.writeString(file, CREDENTIALS_TEMPLATE);
            try {
                Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException e) {
                // Windows has no POSIX permissions; the file stays in the user's own profile folder.
            }
            startupWarnings.add("No device logins are saved yet. Add them to " + file
                    + " and restart the auditor before scanning.");
        }
        return new CredentialStore(file);
    }

    // Missing end-of-life data must not stop the app: every model becomes UNKNOWN and checks still run.
    private EolDatabase loadEolData() {
        try {
            return EolDatabase.loadBundled(LocalDate.now());
        } catch (IOException e) {
            startupWarnings.add("End-of-life data could not be read, so every model will show as UNKNOWN: "
                    + e.getMessage());
            return EolDatabase.empty();
        }
    }

    private static List<Rule> allRules() {
        return List.of(new TelnetRule(), new SshVersionRule(), new PasswordRule(),
                new PasswordEncryptionRule(), new HttpServerRule(), new SnmpCommunityRule(),
                new VtyAccessClassRule(), new ExecTimeoutRule(), new RemoteLoggingRule(), new CdpRule());
    }
}