package dev.chernet.edra.presentation;

import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.ScanResult;
import dev.chernet.edra.domain.ScanState;
import dev.chernet.edra.domain.SupportStatus;
import dev.chernet.edra.service.ScanListener;
import dev.chernet.edra.service.ScanService;
import dev.chernet.edra.service.ScanSession;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/** The Dashboard screen: runs scans, shows live per-device progress, and ranks devices by risk. */
public class DashboardController implements ScanListener {

    private final ScanService service;
    private final Consumer<ScanResult> openFindings;
    private final Button runButton = new Button("Run scan");
    private final Label subtitle = new Label("No scan yet. Add devices, then run a scan.");
    private final Label scanned = new Label("0");
    private final Label scannedNote = new Label("");
    private final Label pastSupport = new Label("0");
    private final Label failedChecks = new Label("0");
    private final Label failedNote = new Label("");
    private final ProgressBar progress = new ProgressBar(0);
    private final FlowPane stateChips = new FlowPane(8, 8);
    private final Map<String, Label> chipsByHost = new HashMap<>();
    private final ObservableList<ScanResult> ranked = FXCollections.observableArrayList();
    private final VBox view;
    private ScanSession session;

    public DashboardController(ScanService service, Consumer<ScanResult> openFindings) {
        this.service = service;
        this.openFindings = openFindings;
        service.addListener(this);
        view = buildView();
    }

    public Node view() {
        return view;
    }

    /** Starts a scan of every saved device, or stops the scan that is running. */
    public void onRunScan() {
        if (service.isScanning()) {
            service.stopScan();
            runButton.setText("Run scan");
            subtitle.setText("Scan stopped. Finished results were kept.");
            return;
        }
        List<Device> devices;
        try {
            devices = service.devices();
        } catch (SQLException e) {
            new Alert(Alert.AlertType.ERROR, "Could not load devices: " + e.getMessage()).showAndWait();
            return;
        }
        if (devices.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "Add a device on the Devices screen first.").showAndWait();
            return;
        }
        ranked.clear();
        chipsByHost.clear();
        stateChips.getChildren().clear();
        for (Device device : devices) {
            Label chip = new Label();
            chipsByHost.put(device.hostname(), chip);
            stateChips.getChildren().add(chip);
        }
        progress.setProgress(0);
        session = service.startScan(devices);
        runButton.setText("Stop scan");
        subtitle.setText("Scanning " + count(devices.size(), "device") + "...");
        updateSummary();
    }

    // Scan threads call these two methods, so each one hands its work to the JavaFX thread.
    @Override
    public void onStateChanged(Device device, ScanState state) {
        Platform.runLater(() -> {
            Label chip = chipsByHost.get(device.hostname());
            if (chip != null) {
                chip.setText(device.hostname() + "  " + pretty(state));
                chip.getStyleClass().setAll("label", "chip", "chip-" + state.name().toLowerCase());
            }
        });
    }

    @Override
    public void onDeviceComplete(ScanResult result) {
        Platform.runLater(() -> {
            // Ignore a late result from a scan that was stopped before a new one started.
            if (session == null || !session.results().contains(result)) {
                return;
            }
            ranked.add(result);
            FXCollections.sort(ranked, Comparator.comparingInt(ScanResult::score).reversed());
            progress.setProgress((double) session.results().size() / chipsByHost.size());
            if (session.isFinished()) {
                runButton.setText("Run scan");
                subtitle.setText("Last scan finished with " + count(ranked.size(), "device") + ".");
            }
            updateSummary();
        });
    }

    private void updateSummary() {
        long reached = ranked.stream().filter(result -> result.grade() != null).count();
        long unsupported = ranked.stream()
                .filter(result -> result.status() == SupportStatus.END_OF_SUPPORT
                        || result.status() == SupportStatus.END_OF_VULN_SUPPORT)
                .count();
        long failed = ranked.stream().mapToLong(DashboardController::failedCount).sum();
        long devicesWithFailures = ranked.stream().filter(result -> failedCount(result) > 0).count();
        scanned.setText(String.valueOf(ranked.size()));
        scannedNote.setText(reached + " reached, " + (ranked.size() - reached) + " not reached");
        pastSupport.setText(String.valueOf(unsupported));
        failedChecks.setText(String.valueOf(failed));
        failedNote.setText("Across " + count(devicesWithFailures, "device"));
    }

    private VBox buildView() {
        Label title = new Label("Network risk overview");
        title.getStyleClass().add("page-title");
        subtitle.getStyleClass().add("muted");
        runButton.getStyleClass().add("primary");
        runButton.setOnAction(event -> onRunScan());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, new VBox(4, title, subtitle), spacer, runButton);

        pastSupport.getStyleClass().add("danger");
        HBox cards = new HBox(16,
                card("Devices scanned", scanned, scannedNote),
                card("Past end of support", pastSupport, new Label("Replace or isolate")),
                card("Failed checks", failedChecks, failedNote));

        progress.setMaxWidth(Double.MAX_VALUE);
        Label progressTitle = new Label("Scan progress");
        progressTitle.getStyleClass().add("section-title");
        VBox progressPanel = new VBox(10, progressTitle, progress, stateChips);
        progressPanel.getStyleClass().add("panel");

        TableView<ScanResult> table = new TableView<>(ranked);
        table.getColumns().add(column("Device", result -> result.device().hostname()));
        table.getColumns().add(column("Address", result -> result.device().address()));
        table.getColumns().add(column("Support", result -> pretty(result.status())));
        table.getColumns().add(column("Failed checks", result -> String.valueOf(failedCount(result))));
        table.getColumns().add(gradeColumn());
        table.getColumns().add(column("Score", result -> result.grade() == null ? "Not scored"
                : String.valueOf(result.score())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Results appear here as each device finishes."));
        table.setRowFactory(tableView -> {
            TableRow<ScanResult> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openFindings.accept(row.getItem());
                }
            });
            return row;
        });
        Label rankTitle = new Label("Devices ranked by risk");
        rankTitle.getStyleClass().add("section-title");
        Label rankNote = new Label("Score 0 to 100, higher means act sooner."
                + " Double-click a device for its findings.");
        rankNote.getStyleClass().add("muted");
        VBox rankPanel = new VBox(10, rankTitle, rankNote, table);
        rankPanel.getStyleClass().add("panel");
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(rankPanel, Priority.ALWAYS);

        VBox screen = new VBox(20, header, cards, progressPanel, rankPanel);
        screen.getStyleClass().add("screen");
        return screen;
    }

    private static VBox card(String title, Label value, Label note) {
        Label heading = new Label(title);
        heading.getStyleClass().add("muted");
        value.getStyleClass().add("card-value");
        note.getStyleClass().add("muted");
        VBox card = new VBox(4, heading, value, note);
        card.getStyleClass().add("panel");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private static TableColumn<ScanResult, String> column(String title, Function<ScanResult, String> value) {
        TableColumn<ScanResult, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        return column;
    }

    // Colors the letter grade with the same palette as the design (green A through red F).
    private static TableColumn<ScanResult, String> gradeColumn() {
        TableColumn<ScanResult, String> column = column("Grade",
                result -> result.grade() == null ? "-" : result.grade().name());
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String grade, boolean empty) {
                super.updateItem(grade, empty);
                getStyleClass().removeIf(style -> style.startsWith("grade-"));
                setText(empty ? null : grade);
                if (!empty && !"-".equals(grade)) {
                    getStyleClass().add("grade-" + grade.toLowerCase());
                }
            }
        });
        return column;
    }

    private static long failedCount(ScanResult result) {
        return result.findings().stream().filter(finding -> !finding.passed()).count();
    }

    // "1 device" but "2 devices".
    private static String count(long number, String noun) {
        return number + " " + noun + (number == 1 ? "" : "s");
    }

    // Turns an enum name such as END_OF_VULN_SUPPORT into "End of vuln support".
    private static String pretty(Enum<?> value) {
        String words = value.name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }
}