package dev.chernet.edra.presentation;

import dev.chernet.edra.service.ScanService;
import dev.chernet.edra.service.ScanSession;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

/** The History and reports screen: lists this run's scans and exports a CSV fix plan (UC5). */
public class HistoryController {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final ScanService service;
    private final ObservableList<ScanSession> sessions = FXCollections.observableArrayList();
    private final TableView<ScanSession> table = new TableView<>(sessions);
    private final Label message = new Label();
    private final VBox view;

    public HistoryController(ScanService service) {
        this.service = service;
        view = buildView();
    }

    public Node view() {
        return view;
    }

    /** Reloads the list of scans, newest first. */
    public void refresh() {
        List<ScanSession> all = service.sessions();
        sessions.setAll(all.reversed());
    }

    /** Saves the selected scan, or the newest one, as a CSV fix plan in a file the owner chooses. */
    public void onExport() {
        ScanSession chosen = table.getSelectionModel().getSelectedItem();
        if (chosen == null && !sessions.isEmpty()) {
            chosen = sessions.getFirst();
        }
        if (chosen == null) {
            message.setText("Run a scan first, then export it here.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save fix plan");
        chooser.setInitialFileName("edra-fix-plan.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File file = chooser.showSaveDialog(view.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            service.export(chosen, file.toPath());
            message.setText("Saved " + file.getName() + ".");
        } catch (IOException e) {
            message.setText("Could not save the file: " + e.getMessage());
        }
    }

    private VBox buildView() {
        Label title = new Label("Scan history and export");
        title.getStyleClass().add("page-title");
        Label note = new Label("Scans from this session are listed here; every result is also saved in"
                + " ~/.edra/edra.db.");
        note.getStyleClass().add("muted");

        table.getColumns().add(column("Started", session -> TIME.format(session.startedAt())));
        table.getColumns().add(column("Devices", session -> String.valueOf(session.results().size())));
        table.getColumns().add(column("Average risk",
                session -> String.format("%.0f", session.averageScore())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No scans yet."));
        Label listTitle = new Label("Past scans");
        listTitle.getStyleClass().add("section-title");
        VBox listPanel = new VBox(10, listTitle, table);
        listPanel.getStyleClass().add("panel");
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(listPanel, Priority.ALWAYS);

        Label exportTitle = new Label("Export the fix plan");
        exportTitle.getStyleClass().add("section-title");
        Label exportNote = new Label("Devices ranked by risk, with the failed checks and fixes for each.");
        exportNote.getStyleClass().add("muted");
        Button export = new Button("Export CSV fix plan");
        export.getStyleClass().add("primary");
        export.setOnAction(event -> onExport());
        VBox exportPanel = new VBox(8, exportTitle, exportNote, export, message);
        exportPanel.getStyleClass().add("panel");

        VBox screen = new VBox(20, new VBox(4, title, note), listPanel, exportPanel);
        screen.getStyleClass().add("screen");
        return screen;
    }

    private static TableColumn<ScanSession, String> column(String title,
                                                           Function<ScanSession, String> value) {
        TableColumn<ScanSession, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        return column;
    }
}