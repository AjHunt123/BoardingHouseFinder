package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.exception.ApiException;
import com.boardinghousefinder.repository.DataTransaction;
import com.boardinghousefinder.repository.TransactionRunner;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.function.Function;

/**
 * Runs work inside a Firestore transaction. Firestore re-runs the function if another request
 * changed the data it read, which is what stops two approvals from taking the last slot.
 */
@Component
@RequiredArgsConstructor
public class FirestoreTransactionRunner implements TransactionRunner {

    private final Firestore firestore;

    @Override
    public <T> T execute(Function<DataTransaction, T> work) {
        try {
            return firestore.runTransaction(tx -> work.apply(new FirestoreDataTransaction(firestore, tx))).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during a database transaction", e);
        } catch (ExecutionException e) {
            // Our own errors (409 Conflict, 404 ...) are thrown inside the function; hand them back unchanged.
            for (Throwable cause = e; cause != null; cause = cause.getCause()) {
                if (cause instanceof ApiException apiException) {
                    throw apiException;
                }
            }
            throw new IllegalStateException("The database transaction failed", e);
        }
    }
}
