package com.boardinghousefinder.service;

import java.util.Map;

/** Small interface: the controller depends on this, not on Firestore (Dependency Inversion). */
public interface HealthService {

    /** Writes and reads back a test document to prove the database connection works. */
    Map<String, Object> checkDatabase();
}
