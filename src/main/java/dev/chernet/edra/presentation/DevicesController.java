package dev.chernet.edra.presentation;

import dev.chernet.edra.domain.Device;
import dev.chernet.edra.service.ScanService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.List;
import java.util.function.Function;

/** The Devices screen: lists the inventory and adds new devices after validating them (UC1 and UC2). */
public class DevicesController {

    // Index in this list is the device's exposure level (0, 1, or 2).
    private static final List<String> EXPOSURE_LEVELS =
            List.of("Internal only", "Guest or partner networks", "Internet-facing");

    private final ScanService service;
    private final ObservableList<Device> devices = FXCollections.observableArrayList();
    private final TextField hostname = new TextField();
    private final TextField address = new TextField();
    private final TextField credentialRef = new TextField("lab");
    private final ChoiceBox<String> exposure =
            new ChoiceBox<>(FXCollections.observableArrayList(EXPOSURE_LEVELS));
    private final Label message = new Label();
    private final VBox view;

    public DevicesController(ScanService service) {
        this.service = service;
        view = buildView();
        refresh();
    }

    public Node view() {
        return view;
    }

    /** Reloads the inventory from the database. */
    public void refresh() {
        try {
            devices.setAll(service.devices());
        } catch (SQLException e) {
            showError("Could not load devices: " + e.getMessage());
        }
    }

    /** Validates the form and saves the device, explaining why if it cannot be saved. */
    public void onAddDevice() {
        try {
            Device device = deviceFromForm();
            service.addDevice(device);
            refresh();
            hostname.clear();
            address.clear();
            showSuccess("Saved " + device.hostname() + ".");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (SQLException e) {
            showError("Could not save the device: " + e.getMessage());
        }
    }

    /** Tries to log in to the device in the form on a background thread, so the window stays responsive. */
    public void onTestConnection() {
        Device device;
        try {
            device = deviceFromForm();
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }
        message.getStyleClass().removeAll("message-error", "message-ok");
        message.setText("Connecting to " + device.address() + "...");
        Task<Void> test = new Task<>() {
            @Override
            protected Void call() throws Exception {
                service.testConnection(device);
                return null;
            }
        };
        test.setOnSucceeded(event -> showSuccess("Connected to " + device.hostname() + " and logged in."));
        test.setOnFailed(event -> showError("Connection failed: " + test.getException().getMessage()));
        Thread thread = new Thread(test, "test-connection");
        thread.setDaemon(true);
        thread.start();
    }

    // The Device constructor does the validation, so its message is shown to the owner as is.
    private Device deviceFromForm() {
        int level = exposure.getSelectionModel().getSelectedIndex();
        return new Device(hostname.getText(), address.getText(), credentialRef.getText(), level);
    }

    private void showError(String text) {
        message.getStyleClass().removeAll("message-error", "message-ok");
        message.getStyleClass().add("message-error");
        message.setText(text);
    }

    private void showSuccess(String text) {
        message.getStyleClass().removeAll("message-error", "message-ok");
        message.getStyleClass().add("message-ok");
        message.setText(text);
    }

    private VBox buildView() {
        Label title = new Label("Device inventory");
        title.getStyleClass().add("page-title");
        Label note = new Label("Devices are scanned over SSH with read-only show commands.");
        note.getStyleClass().add("muted");

        TableView<Device> table = new TableView<>(devices);
        table.getColumns().add(column("Name", Device::hostname));
        table.getColumns().add(column("Address", Device::address));
        table.getColumns().add(column("Credentials", Device::credentialRef));
        table.getColumns().add(column("Exposure", device -> EXPOSURE_LEVELS.get(device.exposure())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No devices yet. Add one with the form."));
        Label listTitle = new Label("Devices");
        listTitle.getStyleClass().add("section-title");
        VBox listPanel = new VBox(10, listTitle, table);
        listPanel.getStyleClass().add("panel");
        VBox.setVgrow(table, Priority.ALWAYS);
        HBox.setHgrow(listPanel, Priority.ALWAYS);

        hostname.setPromptText("e.g. R1-2911");
        address.setPromptText("e.g. 192.168.10.1");
        exposure.getSelectionModel().selectFirst();
        Button test = new Button("Test connection");
        test.getStyleClass().add("secondary");
        test.setOnAction(event -> onTestConnection());
        Button save = new Button("Save device");
        save.getStyleClass().add("primary");
        save.setOnAction(event -> onAddDevice());
        message.setWrapText(true);
        Label formTitle = new Label("Add device");
        formTitle.getStyleClass().add("section-title");
        Label privacy = new Label("Passwords stay in ~/.edra/credentials.properties and are never saved"
                + " in the scan database.");
        privacy.getStyleClass().add("muted");
        privacy.setWrapText(true);
        VBox form = new VBox(10, formTitle,
                field("Name", hostname), field("IPv4 address", address),
                field("Credential name", credentialRef), field("Network exposure", exposure),
                privacy, new HBox(10, test, save), message);
        form.getStyleClass().add("panel");
        form.setPrefWidth(320);
        form.setMinWidth(320);

        HBox body = new HBox(20, listPanel, form);
        VBox.setVgrow(body, Priority.ALWAYS);
        VBox screen = new VBox(20, new VBox(4, title, note), body);
        screen.getStyleClass().add("screen");
        return screen;
    }

    private static VBox field(String label, Node input) {
        Label text = new Label(label);
        text.getStyleClass().add("field-label");
        return new VBox(6, text, input);
    }

    private static TableColumn<Device, String> column(String title, Function<Device, String> value) {
        TableColumn<Device, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        return column;
    }
}