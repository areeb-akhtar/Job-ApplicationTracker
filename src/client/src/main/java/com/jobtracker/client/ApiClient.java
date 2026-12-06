package com.jobtracker.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class ApiClient {

    private static final String APPLICATIONS_URL = "http://localhost:8080/api/applications";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ApiClient() {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public List<JobApplication> listApplications(String status, String company)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(buildUri(status, company))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Backend returned HTTP " + response.statusCode());
        }

        return objectMapper.readValue(response.body(), new TypeReference<>() {});
    }

    private URI buildUri(String status, String company) {
        List<String> parameters = new ArrayList<>();
        addParameter(parameters, "status", status);
        addParameter(parameters, "company", company);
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
