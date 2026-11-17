package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.Campus;

import java.util.List;
import java.util.Optional;

public interface CampusRepository {

    List<Campus> findAll();

    Optional<Campus> findById(String id);

    /** Saves the campus. When it has no id yet, one is created and set on the object. */
    Campus save(Campus campus);
}
