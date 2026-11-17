package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.AmenityResponse;
import com.boardinghousefinder.dto.CampusResponse;
import com.boardinghousefinder.mapper.ListingMapper;
import com.boardinghousefinder.service.ReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Lists the apps use to build filter menus: amenities and campuses. Any logged-in user. */
@RestController
@RequestMapping(produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class ReferenceDataController {

    private final ReferenceDataService referenceData;
    private final ListingMapper mapper;

    @GetMapping("/api/amenities")
    public List<AmenityResponse> amenities() {
        return referenceData.amenities().stream().map(mapper::toAmenity).toList();
    }

    @GetMapping("/api/campuses")
    public List<CampusResponse> campuses() {
        return referenceData.campuses().stream().map(mapper::toCampus).toList();
    }
}
