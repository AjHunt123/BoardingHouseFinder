package com.boardinghousefinder.repository;

import java.util.function.Function;

/**
 * Runs business logic as one atomic transaction. The function may run more than once when there is
 * a conflict, so it must only change things through the DataTransaction it is given.
 * Exceptions thrown inside (for example ConflictException) cancel the transaction and reach the caller unchanged.
 */
public interface TransactionRunner {

    <T> T execute(Function<DataTransaction, T> work);
}
