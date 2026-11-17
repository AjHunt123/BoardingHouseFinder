package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.CampusRequest;
import com.boardinghousefinder.model.Amenity;
import com.boardinghousefinder.model.Campus;

import java.util.List;

/** Amenities and campuses: small lists that rarely change, so they are cached in memory. */
public interface ReferenceDataService {

    List<Amenity> amenities();

    List<Campus> campuses();

    /** Throws NotFoundException when the campus does not exist. */
    Campus getCampus(String id);

    Campus createCampus(CampusRequest request);

    Campus updateCampus(String id, CampusRequest request);
}
