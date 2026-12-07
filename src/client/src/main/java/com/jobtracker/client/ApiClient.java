package com.jobtracker.client;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

public class ApiClient {

    private static final String APPLICATIONS_URL = "http://localhost:8080/api/applications";
    private static final String REMINDERS_URL = "http://localhost:8080/api/reminders";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ApiClient() {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public List<JobApplication> listApplications(
            String status,
            String company,
            LocalDate appliedFrom,
            LocalDate appliedTo
    )
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(buildUri(status, company, appliedFrom, appliedTo))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        requireSuccess(response);

        return objectMapper.readValue(response.body(), new TypeReference<>() {});
    }

    public JobApplication updateStatus(Long id, String status) throws IOException, InterruptedException {
        String requestBody = objectMapper.writeValueAsString(Map.of("status", status));
        HttpRequest request = HttpRequest.newBuilder(URI.create(APPLICATIONS_URL + "/" + id + "/status"))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        requireSuccess(response);
        return objectMapper.readValue(response.body(), JobApplication.class);
    }

    public JobApplication createApplication(CreateApplicationRequest application)
            throws IOException, InterruptedException {
        String requestBody = objectMapper.writeValueAsString(application);
        HttpRequest request = HttpRequest.newBuilder(URI.create(APPLICATIONS_URL))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        requireSuccess(response);
        return objectMapper.readValue(response.body(), JobApplication.class);
    }

    public void deleteApplication(Long id) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(APPLICATIONS_URL + "/" + id))
                .header("Accept", "application/json")
                .DELETE()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        requireSuccess(response);
    }

    public List<StatusHistoryEntry> listStatusHistory(Long id) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(APPLICATIONS_URL + "/" + id + "/history"))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        requireSuccess(response);
        return objectMapper.readValue(response.body(), new TypeReference<>() {});
    }

    public RemindersResponse listReminders() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(REMINDERS_URL))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        requireSuccess(response);
        return objectMapper.readValue(response.body(), RemindersResponse.class);
    }

    private void requireSuccess(HttpResponse<String> response) throws IOException {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException(backendErrorMessage(response));
        }
    }

    private String backendErrorMessage(HttpResponse<String> response) {
        try {
            JsonNode body = objectMapper.readTree(response.body());
            String message = body.path("message").asText();
            if (!message.isBlank()) {
                return message;
            }
        } catch (JsonProcessingException ignored) {
            return "Backend returned HTTP " + response.statusCode();
        }
        return "Backend returned HTTP " + response.statusCode();
    }

    private URI buildUri(String status, String company, LocalDate appliedFrom, LocalDate appliedTo) {
        List<String> parameters = new ArrayList<>();
        addParameter(parameters, "status", status);
        addParameter(parameters, "company", company);
        addParameter(parameters, "appliedFrom", appliedFrom == null ? null : appliedFrom.toString());
        addParameter(parameters, "appliedTo", appliedTo == null ? null : appliedTo.toString());
        String query = parameters.isEmpty() ? "" : "?" + String.join("&", parameters);
        return URI.create(APPLICATIONS_URL + query);
    }

    private void addParameter(List<String> parameters, String name, String value) {
        if (value != null && !value.isBlank()) {
            parameters.add(encode(name) + "=" + encode(value.trim()));
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
