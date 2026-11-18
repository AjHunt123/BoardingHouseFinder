package com.boardinghousefinder.repository;

import java.util.Map;

/** Counts documents per value of one field, for the administrator dashboard. */
public interface StatsRepository {

    /** For example countByField("users", "role") -> {STUDENT=10, LANDLORD=5, ADMIN=2}. */
    Map<String, Integer> countByField(String collection, String field);
}
