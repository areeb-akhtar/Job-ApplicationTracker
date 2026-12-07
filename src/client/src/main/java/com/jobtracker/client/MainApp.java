package com.jobtracker.client;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainApp extends Application {

    private final ApiClient apiClient = new ApiClient();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "application-api-client");
        thread.setDaemon(true);
        return thread;
    });
    private final ObservableList<JobApplication> applications = FXCollections.observableArrayList();

    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final TextField companySearch = new TextField();
    private final DatePicker appliedFromFilter = new DatePicker();
    private final DatePicker appliedToFilter = new DatePicker();
    private final Button refreshButton = new Button("Refresh");
    private final ComboBox<String> statusChange = new ComboBox<>();
    private final Button changeStatusButton = new Button("Change status");
    private final Button viewHistoryButton = new Button("View history");
    private final Label errorMessage = new Label();
    private final TableView<JobApplication> table = new TableView<>(applications);
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(300));

    @Override
    public void start(Stage stage) {
        statusFilter.getItems().addAll("All", "APPLIED", "INTERVIEW", "OFFER", "REJECTED");
        statusFilter.setValue("All");
        companySearch.setPromptText("Search company");
        errorMessage.setStyle("-fx-text-fill: #b00020;");
        errorMessage.setWrapText(true);

        configureTable();
        configureFilters();
        configureStatusActions();

        HBox filters = new HBox(10,
                new Label("Status:"),
                statusFilter,
                companySearch,
                new Label("Applied from:"),
                appliedFromFilter,
                new Label("Applied to:"),
                appliedToFilter,
                refreshButton
        );
        filters.setPadding(new Insets(10));

        HBox actions = new HBox(10,
                new Label("Change status:"),
                statusChange,
                changeStatusButton,
                viewHistoryButton
        );
        actions.setPadding(new Insets(8, 0, 0, 0));

        BorderPane root = new BorderPane();
        root.setTop(filters);
        VBox content = new VBox(8, errorMessage, table, actions);
        content.setPadding(new Insets(0, 10, 10, 10));
        root.setCenter(content);

        stage.setTitle("Job Application Tracker");
        stage.setScene(new Scene(root, 900, 520));
        stage.show();
        loadApplications();
    }

    @Override
    public void stop() {
        executor.shutdownNow();
    }

    private void configureTable() {
        TableColumn<JobApplication, String> companyColumn = new TableColumn<>("Company");
        companyColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().company()));

        TableColumn<JobApplication, String> positionColumn = new TableColumn<>("Position");
        positionColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().position()));

        TableColumn<JobApplication, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().status()));

        TableColumn<JobApplication, LocalDate> appliedDateColumn = new TableColumn<>("Applied Date");
        appliedDateColumn.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(cell.getValue().appliedDate()));

        TableColumn<JobApplication, String> notesColumn = new TableColumn<>("Notes");
        notesColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().notes()));

        table.getColumns().setAll(List.of(
                companyColumn,
                positionColumn,
                statusColumn,
                appliedDateColumn,
                notesColumn
        ));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private void configureFilters() {
        refreshButton.setOnAction(event -> loadApplications());
        statusFilter.valueProperty().addListener((observable, oldValue, newValue) -> loadApplications());
        companySearch.textProperty().addListener((observable, oldValue, newValue) -> searchDelay.playFromStart());
        appliedFromFilter.valueProperty().addListener((observable, oldValue, newValue) -> loadApplications());
        appliedToFilter.valueProperty().addListener((observable, oldValue, newValue) -> loadApplications());
        searchDelay.setOnFinished(event -> loadApplications());
    }

    private void configureStatusActions() {
        statusChange.getItems().addAll("APPLIED", "INTERVIEW", "OFFER", "REJECTED");
        statusChange.setPromptText("Select status");
        changeStatusButton.setDisable(true);
        viewHistoryButton.setDisable(true);

        table.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            viewHistoryButton.setDisable(selected == null);
            statusChange.setValue(null);
            updateStatusButtonState();
        });
        statusChange.valueProperty().addListener((observable, oldValue, newValue) ->
                updateStatusButtonState());
        changeStatusButton.setOnAction(event -> changeSelectedStatus());
        viewHistoryButton.setOnAction(event -> showSelectedHistory());
    }

    private void updateStatusButtonState() {
        changeStatusButton.setDisable(
                table.getSelectionModel().getSelectedItem() == null || statusChange.getValue() == null
        );
    }

    private void loadApplications() {
        String selectedStatus = "All".equals(statusFilter.getValue()) ? null : statusFilter.getValue();
        String company = companySearch.getText();
        LocalDate appliedFrom = appliedFromFilter.getValue();
        LocalDate appliedTo = appliedToFilter.getValue();
        errorMessage.setText("Loading applications...");
        refreshButton.setDisable(true);

        Task<List<JobApplication>> task = new Task<>() {
            @Override
            protected List<JobApplication> call() throws Exception {
                return apiClient.listApplications(selectedStatus, company, appliedFrom, appliedTo);
            }
        };
        task.setOnSucceeded(event -> {
            applications.setAll(task.getValue());
            errorMessage.setText("");
            refreshButton.setDisable(false);
        });
        task.setOnFailed(event -> {
            Throwable failure = task.getException();
            errorMessage.setText("Unable to load applications: "
                    + (failure == null ? "unknown error" : failure.getMessage()));
            refreshButton.setDisable(false);
        });
        executor.execute(task);
    }

    private void changeSelectedStatus() {
        JobApplication selected = table.getSelectionModel().getSelectedItem();
        String newStatus = statusChange.getValue();
        if (selected == null || newStatus == null) {
            return;
        }

        errorMessage.setText("Updating status...");
        changeStatusButton.setDisable(true);
        Task<JobApplication> task = new Task<>() {
            @Override
            protected JobApplication call() throws Exception {
                return apiClient.updateStatus(selected.id(), newStatus);
            }
        };
        task.setOnSucceeded(event -> {
            errorMessage.setText("");
            loadApplications();
        });
        task.setOnFailed(event -> {
            Throwable failure = task.getException();
            errorMessage.setText("Unable to change status: "
                    + (failure == null ? "unknown error" : failure.getMessage()));
            updateStatusButtonState();
        });
        executor.execute(task);
    }

    private void showSelectedHistory() {
        JobApplication selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Application status history");
        dialog.setHeaderText(selected.company() + " - " + selected.position());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TableView<StatusHistoryEntry> historyTable = createHistoryTable();
        Label historyMessage = new Label("Loading status history...");
        VBox content = new VBox(8, historyMessage, historyTable);
        content.setPrefSize(760, 360);
        dialog.getDialogPane().setContent(content);
        dialog.show();

        Task<List<StatusHistoryEntry>> task = new Task<>() {
            @Override
            protected List<StatusHistoryEntry> call() throws Exception {
                return apiClient.listStatusHistory(selected.id());
            }
        };
        task.setOnSucceeded(event -> {
            List<StatusHistoryEntry> history = task.getValue();
            historyTable.setItems(FXCollections.observableArrayList(history));
            historyMessage.setText(history.isEmpty() ? "No status history is available." : "");
        });
        task.setOnFailed(event -> {
            Throwable failure = task.getException();
            historyMessage.setText("Unable to load status history: "
                    + (failure == null ? "unknown error" : failure.getMessage()));
            historyMessage.setStyle("-fx-text-fill: #b00020;");
        });
        executor.execute(task);
    }

    private TableView<StatusHistoryEntry> createHistoryTable() {
        TableView<StatusHistoryEntry> historyTable = new TableView<>();
        TableColumn<StatusHistoryEntry, String> fromStatusColumn = new TableColumn<>("From Status");
        fromStatusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().fromStatus() == null ? "(initial)" : cell.getValue().fromStatus()
        ));

        TableColumn<StatusHistoryEntry, String> toStatusColumn = new TableColumn<>("To Status");
        toStatusColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().toStatus()));

        TableColumn<StatusHistoryEntry, String> changedAtColumn = new TableColumn<>("Changed At");
        changedAtColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().changedAt().toString()));

        TableColumn<StatusHistoryEntry, Long> daysColumn = new TableColumn<>("Days in Status");
        daysColumn.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(cell.getValue().daysInStatus()));

        historyTable.getColumns().setAll(List.of(
                fromStatusColumn,
                toStatusColumn,
                changedAtColumn,
                daysColumn
        ));
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        return historyTable;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
