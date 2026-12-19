package com.receiptscanner.remote;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.receiptscanner.exception.StorageException;
import com.receiptscanner.util.Mappers;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Small HTTP client for the Receipt API (the Spring Boot server).
 * <p>
 * It sends JSON requests (GET, POST, PUT, DELETE) and turns the answers
 * back into Java objects with Jackson. Network problems and error answers
 * become a {@link StorageException} with a clear message.
 */
public class ApiClient {

    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper mapper = Mappers.json();

    /**
     * Creates a client.
     *
     * @param baseUrl the server address, for example "http://localhost:8080"
     */
    public ApiClient(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("The server address is required.");
        }
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /**
     * Tells whether the server is running and answering.
     *
     * @return {@code true} if the server answered
     */
    public boolean isAvailable() {
        try {
            HttpResponse<String> r = http.send(request("/rates?from=USD&to=USD&date=2000-01-01")
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            return r.statusCode() == 200;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Sends a GET request.
     *
     * @param <T>  the type of the answer
     * @param path the path, for example "/receipts"
     * @param type the type of the answer
     * @return the answer, or {@code null} if the server answered 404
     * @throws StorageException if the server cannot be reached or answers an error
     */
    public <T> T get(String path, TypeReference<T> type) throws StorageException {
        HttpResponse<String> r = send(request(path).GET().build());
        return r.statusCode() == 404 ? null : read(r, type);
    }

    /**
     * Sends a POST request with a JSON body.
     *
     * @param <T>  the type of the answer
     * @param path the path
     * @param body the object to send
     * @param type the type of the answer
     * @return the answer
     * @throws StorageException if the server cannot be reached or answers an error
     */
    public <T> T post(String path, Object body, TypeReference<T> type) throws StorageException {
        return read(send(request(path).POST(json(body)).build()), type);
    }

    /**
     * Sends a PUT request with a JSON body.
     *
     * @param <T>  the type of the answer
     * @param path the path
     * @param body the object to send
     * @param type the type of the answer
     * @return the answer
     * @throws StorageException if the server cannot be reached or answers an error
     */
    public <T> T put(String path, Object body, TypeReference<T> type) throws StorageException {
        return read(send(request(path).PUT(json(body)).build()), type);
    }

    /**
     * Sends a DELETE request.
     *
     * @param path the path
     * @return the JSON answer, or {@code null} if the answer has no body
     *         (204) or the resource did not exist (404)
     * @throws StorageException if the server cannot be reached or answers an error
     */
    public JsonNode delete(String path) throws StorageException {
        HttpResponse<String> r = send(request(path).DELETE().build());
        if (r.statusCode() == 404 || r.body() == null || r.body().isBlank()) {
            return null;
        }
        return read(r, new TypeReference<JsonNode>() { });
    }

    /**
     * Encodes a value for use in a URL query, for example "CEDAR MARKET"
     * becomes "CEDAR+MARKET".
     *
     * @param value the value
     * @return the encoded value
     */
    public static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    /**
     * Returns the server address.
     *
     * @return the base URL
     */
    public String getBaseUrl() {
        return baseUrl;
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
    }

    private HttpRequest.BodyPublisher json(Object body) throws StorageException {
        try {
            return HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body));
        } catch (IOException e) {
            throw new StorageException("Could not convert the data to JSON: " + e.getMessage(), e);
        }
    }

    private HttpResponse<String> send(HttpRequest request) throws StorageException {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new StorageException("The Receipt API at " + baseUrl
                    + " cannot be reached. Is the Spring Boot server running?", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new StorageException("The request to the Receipt API was interrupted.", e);
        }
    }

    private <T> T read(HttpResponse<String> response, TypeReference<T> type) throws StorageException {
        int status = response.statusCode();
        if (status >= 400) {
            String message = response.body();
            try {
                JsonNode error = mapper.readTree(response.body());
                if (error.hasNonNull("message")) {
                    message = error.get("message").asText();
                }
            } catch (IOException ignored) {
                // the body is not JSON: keep it as it is
            }
            throw new StorageException("The Receipt API answered " + status + ": " + message);
        }
        try {
            return mapper.readValue(response.body(), type);
        } catch (IOException e) {
            throw new StorageException("Unexpected answer from the Receipt API: " + e.getMessage(), e);
        }
    }
}
