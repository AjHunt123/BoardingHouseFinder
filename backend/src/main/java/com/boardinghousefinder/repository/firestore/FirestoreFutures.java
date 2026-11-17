package com.boardinghousefinder.repository.firestore;

import com.google.api.core.ApiFuture;

import java.util.concurrent.ExecutionException;

/** Waits for a Firestore call to finish and turns its checked exceptions into one clear error. */
final class FirestoreFutures {

    private FirestoreFutures() {
    }

    static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for Firestore", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Firestore request failed", e);
        }
    }
}
