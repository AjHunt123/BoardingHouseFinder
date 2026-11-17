package com.boardinghousefinder.mapper;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.model.Amenity;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.service.ReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Builds a full listing response, looking up amenity names and campus distances from the cached reference data. */
@Component
@RequiredArgsConstructor
public class ListingViewAssembler {

    private final ReferenceDataService referenceData;
    private final ListingMapper mapper;

    public ListingResponse detail(BoardingHouse listing, boolean includeOwner) {
        Map<String, Amenity> byId = referenceData.amenities().stream()
                .collect(Collectors.toMap(Amenity::getId, Function.identity()));
        return mapper.toDetail(listing, byId, referenceData.campuses(), includeOwner);
    }
}
