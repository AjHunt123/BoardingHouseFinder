package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.CampusRequest;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.model.Amenity;
import com.boardinghousefinder.model.Campus;
import com.boardinghousefinder.repository.AmenityRepository;
import com.boardinghousefinder.repository.CampusRepository;
import com.boardinghousefinder.service.ReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReferenceDataServiceImpl implements ReferenceDataService {

    private static final long TTL_MILLIS = 5 * 60 * 1000L;

    private final AmenityRepository amenityRepository;
    private final CampusRepository campusRepository;

    private volatile List<Amenity> amenityCache;
    private volatile long amenitiesLoadedAt;
    private volatile List<Campus> campusCache;
    private volatile long campusesLoadedAt;

    @Override
    public List<Amenity> amenities() {
        List<Amenity> current = amenityCache;
        if (current == null || expired(amenitiesLoadedAt)) {
            current = List.copyOf(amenityRepository.findAll());
            amenityCache = current;
            amenitiesLoadedAt = System.currentTimeMillis();
        }
        return current;
    }

    @Override
    public List<Campus> campuses() {
        List<Campus> current = campusCache;
        if (current == null || expired(campusesLoadedAt)) {
            current = List.copyOf(campusRepository.findAll());
            campusCache = current;
            campusesLoadedAt = System.currentTimeMillis();
        }
        return current;
    }

    @Override
    public Campus getCampus(String id) {
        return campuses().stream().filter(c -> c.getId().equals(id)).findFirst()
                .orElseThrow(() -> new NotFoundException("Campus not found."));
    }

    @Override
    public Campus createCampus(CampusRequest request) {
        Campus campus = Campus.builder().build();
        copy(request, campus);
        campusRepository.save(campus);
        campusCache = null;
        return campus;
    }

    @Override
    public Campus updateCampus(String id, CampusRequest request) {
        Campus campus = campusRepository.findById(id).orElseThrow(() -> new NotFoundException("Campus not found."));
        copy(request, campus);
        campusRepository.save(campus);
        campusCache = null;
        return campus;
    }

    private void copy(CampusRequest request, Campus campus) {
        campus.setName(request.name().trim());
        campus.setAddress(request.address() == null || request.address().isBlank() ? null : request.address().trim());
        campus.setLatitude(request.latitude());
        campus.setLongitude(request.longitude());
    }

    private boolean expired(long loadedAt) {
        return System.currentTimeMillis() - loadedAt > TTL_MILLIS;
    }
}
