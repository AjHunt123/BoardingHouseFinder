package com.boardinghousefinder.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Connects the backend to Firebase using a service account.
 *
 * The key is read from the environment variable FIREBASE_SERVICE_ACCOUNT_JSON (the whole JSON
 * text, stored as a GitHub Codespaces secret). As a fallback it uses the standard
 * GOOGLE_APPLICATION_CREDENTIALS file path. The key is never committed to Git.
 */
@Slf4j
@Configuration
public class FirebaseConfig {

    private static final String ENV_JSON = "FIREBASE_SERVICE_ACCOUNT_JSON";

    @Bean
    public FirebaseApp firebaseApp() throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) {
            return FirebaseApp.getInstance();
        }
        GoogleCredentials credentials = loadCredentials();
        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(credentials)
                .build();
        FirebaseApp app = FirebaseApp.initializeApp(options);
        log.info("Firebase initialised.");
        return app;
    }

    /** The Firestore "(default)" database of the Firebase project. */
    @Bean
    public Firestore firestore(FirebaseApp firebaseApp) {
        return FirestoreClient.getFirestore(firebaseApp);
    }

    private GoogleCredentials loadCredentials() throws IOException {
        String json = System.getenv(ENV_JSON);
        if (json != null && !json.isBlank()) {
            return GoogleCredentials.fromStream(
                    new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
        }
        try {
            return GoogleCredentials.getApplicationDefault();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "No Firebase credentials found. Create the Codespaces secret "
                    + ENV_JSON + " (contents of your service account JSON), then rebuild/restart "
                    + "the codespace so the secret is loaded.", e);
        }
    }
}
