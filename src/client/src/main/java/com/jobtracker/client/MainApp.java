package com.jobtracker.client;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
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
    private final Button refreshButton = new Button("Refresh");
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

        HBox filters = new HBox(10,
                new Label("Status:"),
                statusFilter,
                companySearch,
                refreshButton
        );
        filters.setPadding(new Insets(10));

        BorderPane root = new BorderPane();
        root.setTop(filters);
        VBox content = new VBox(8, errorMessage, table);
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

        table.getColumns().addAll(
                companyColumn,
                positionColumn,
                statusColumn,
                appliedDateColumn,
                notesColumn
        );
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void configureFilters() {
        refreshButton.setOnAction(event -> loadApplications());
        statusFilter.valueProperty().addListener((observable, oldValue, newValue) -> loadApplications());
        companySearch.textProperty().addListener((observable, oldValue, newValue) -> searchDelay.playFromStart());
        searchDelay.setOnFinished(event -> loadApplications());
    }

    private void loadApplications() {
        String selectedStatus = "All".equals(statusFilter.getValue()) ? null : statusFilter.getValue();
        String company = companySearch.getText();
        errorMessage.setText("Loading applications...");
        refreshButton.setDisable(true);

        Task<List<JobApplication>> task = new Task<>() {
            @Override
            protected List<JobApplication> call() throws Exception {
                return apiClient.listApplications(selectedStatus, company);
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

    public static void main(String[] args) {
        launch(args);
    }
}
