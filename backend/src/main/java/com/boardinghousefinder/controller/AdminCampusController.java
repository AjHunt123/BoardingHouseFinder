package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.CampusRequest;
import com.boardinghousefinder.dto.CampusResponse;
import com.boardinghousefinder.mapper.ListingMapper;
import com.boardinghousefinder.service.ReferenceDataService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Administrators add campuses (the reference points for distance) and fix their coordinates. */
@RestController
@RequestMapping(value = "/api/admin/campuses", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCampusController {

    private final ReferenceDataService referenceData;
    private final ListingMapper mapper;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CampusResponse create(@Valid @RequestBody CampusRequest request) {
        return mapper.toCampus(referenceData.createCampus(request));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public CampusResponse update(@PathVariable String id, @Valid @RequestBody CampusRequest request) {
        return mapper.toCampus(referenceData.updateCampus(id, request));
    }
}
