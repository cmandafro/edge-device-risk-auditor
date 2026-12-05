package dev.chernet.edra.presentation;

import dev.chernet.edra.domain.Finding;
import dev.chernet.edra.domain.ScanResult;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Comparator;
import java.util.function.Function;

/** The Findings screen: one device's grade and every check, with the commands that fix failures (UC4). */
public class FindingsController {

    private final Label title = new Label("No device selected");
    private final Label details = new Label("Run a scan, then double-click a device on the dashboard.");
    private final Label grade = new Label("-");
    private final Label score = new Label("");
    private final Label message = new Label();
    private final ObservableList<Finding> findings = FXCollections.observableArrayList();
    private final TableView<Finding> table = new TableView<>(findings);
    private final VBox view;

    public FindingsController() {
        view = buildView();
    }

    public Node view() {
        return view;
    }

    /** Shows one device's result, with failed checks first and the most severe at the top. */
    public void show(ScanResult result) {
        title.setText(result.device().hostname());
        details.setText(result.device().address() + "  ·  Support: " + pretty(result.status())
                + "  ·  Scan: " + pretty(result.device().state()));
        grade.getStyleClass().removeIf(style -> style.startsWith("grade-"));
        if (result.grade() == null) {
            grade.setText("-");
            score.setText("Not scored: the device could not be checked");
        } else {
            grade.setText(result.grade().name());
            grade.getStyleClass().add("grade-" + result.grade().name().toLowerCase());
            score.setText(result.score() + " / 100");
        }
        findings.setAll(result.findings());
        FXCollections.sort(findings, Comparator.comparing(Finding::passed).thenComparing(Finding::severity));
        message.setText("");
    }

    // Copies the full fix, line breaks included, so it can be pasted straight into the device CLI.
    private void copySelectedFix() {
        Finding selected = table.getSelectionModel().getSelectedItem();
        if (selected == null || selected.passed()) {
            message.setText("Select a failed check to copy its fix.");
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(selected.remediation());
        Clipboard.getSystemClipboard().setContent(content);
        message.setText("Copied the fix for \"" + selected.ruleName() + "\".");
    }

    private VBox buildView() {
        title.getStyleClass().add("page-title");
        details.getStyleClass().add("muted");
        grade.getStyleClass().add("grade-badge");
        score.getStyleClass().add("score");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(14, new VBox(4, title, details), spacer, grade, score);
        header.setStyle("-fx-alignment: center-left;");

        table.getColumns().add(column("Check", Finding::ruleName));
        table.getColumns().add(column("Severity", finding -> pretty(finding.severity())));
        table.getColumns().add(column("Result", finding -> finding.passed() ? "Passed" : "Failed"));
        table.getColumns().add(column("Fix", finding -> finding.remediation().replace("\n", "  /  ")));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No checks to show."));
        Button copy = new Button("Copy fix");
        copy.getStyleClass().add("secondary");
        copy.setOnAction(event -> copySelectedFix());
        message.getStyleClass().add("muted");
        Label note = new Label("The auditor suggests fixes but never changes a device's configuration.");
        note.getStyleClass().add("muted");
        VBox panel = new VBox(10, table, new HBox(12, copy, message), note);
        panel.getStyleClass().add("panel");
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(panel, Priority.ALWAYS);

        VBox screen = new VBox(20, header, panel);
        screen.getStyleClass().add("screen");
        return screen;
    }

    private static TableColumn<Finding, String> column(String title, Function<Finding, String> value) {
        TableColumn<Finding, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        return column;
    }

    // Turns an enum name such as END_OF_VULN_SUPPORT into "End of vuln support".
    private static String pretty(Enum<?> value) {
        String words = value.name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }
}