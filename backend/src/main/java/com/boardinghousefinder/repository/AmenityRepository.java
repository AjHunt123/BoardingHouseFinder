package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.Amenity;

import java.util.List;

public interface AmenityRepository {

    List<Amenity> findAll();

    void save(Amenity amenity);
}
