package com.boardinghousefinder.security;

import com.boardinghousefinder.dto.DevLoginResponse;
import com.boardinghousefinder.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * DEVELOPMENT ONLY. The real apps sign in with the Firebase SDK. For testing with Swagger or curl
 * (no app yet) this asks Firebase's sign-in service for a token. It needs the Codespaces secret
 * FIREBASE_WEB_API_KEY. This class is not created in production.
 */
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevPasswordLogin {

    private static final String ENDPOINT =
            "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=";

    private final ObjectMapper objectMapper;
    private final HttpClient client = HttpClient.newHttpClient();

    public DevLoginResponse login(String email, String password) {
        String apiKey = System.getenv("FIREBASE_WEB_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "FIREBASE_WEB_API_KEY is not set. Add it as a Codespaces secret and rebuild the codespace.");
        }
        try {
            String body = objectMapper.writeValueAsString(
                    Map.of("email", email, "password", password, "returnSecureToken", true));
            HttpRequest request = HttpRequest.newBuilder(
                            URI.create(ENDPOINT + URLEncoder.encode(apiKey, StandardCharsets.UTF_8)))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode json = objectMapper.readTree(response.body());
            if (response.statusCode() != 200) {
                String reason = json.path("error").path("message").asText("LOGIN_FAILED");
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Login failed: " + reason);
            }
            return new DevLoginResponse(json.path("idToken").asText(), json.path("expiresIn").asText(),
                    "Use as header  Authorization: Bearer <idToken>  (dev only)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Login was interrupted.");
        } catch (IOException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Could not reach Firebase sign-in service.");
        }
    }
}
