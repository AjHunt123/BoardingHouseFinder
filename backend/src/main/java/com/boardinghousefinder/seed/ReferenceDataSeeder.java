package com.boardinghousefinder.seed;

import com.boardinghousefinder.model.Amenity;
import com.boardinghousefinder.model.Campus;
import com.boardinghousefinder.repository.AmenityRepository;
import com.boardinghousefinder.repository.CampusRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Fills the amenity and campus lists the first time the app starts (all environments).
 * It only writes when a collection is empty, so it is safe to run on every start.
 * Campus coordinates are approximate map points: check them on openstreetmap.org and correct
 * them with PUT /api/admin/campuses/{id} if needed.
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class ReferenceDataSeeder implements CommandLineRunner {

    private final AmenityRepository amenityRepository;
    private final CampusRepository campusRepository;

    @Override
    public void run(String... args) {
        try {
            if (amenityRepository.findAll().isEmpty()) {
                List<Amenity> amenities = List.of(
                        new Amenity("wifi", "Wi-Fi", "wifi"),
                        new Amenity("air-conditioning", "Air conditioning", "ac"),
                        new Amenity("fan", "Electric fan", "fan"),
                        new Amenity("private-bathroom", "Private bathroom", "bath-private"),
                        new Amenity("shared-bathroom", "Shared bathroom", "bath-shared"),
                        new Amenity("kitchen", "Kitchen access", "kitchen"),
                        new Amenity("laundry", "Laundry area", "laundry"),
                        new Amenity("parking", "Parking", "parking"),
                        new Amenity("cctv-security", "CCTV / security", "cctv"),
                        new Amenity("study-area", "Study area", "study"),
                        new Amenity("water-included", "Water included", "water"),
                        new Amenity("electricity-included", "Electricity included", "power"),
                        new Amenity("furnished", "Furnished", "furnished"),
                        new Amenity("refrigerator", "Refrigerator", "fridge"),
                        new Amenity("pet-friendly", "Pet friendly", "pet"),
                        new Amenity("no-curfew", "No curfew", "no-curfew"));
                amenities.forEach(amenityRepository::save);
                log.info("Seeded {} amenities.", amenities.size());
            }
            if (campusRepository.findAll().isEmpty()) {
                campusRepository.save(Campus.builder().id("uc-main")
                        .name("University of Cebu - Main Campus")
                        .address("Sanciangko St., Cebu City")
                        .latitude(10.29692).longitude(123.89693).build());
                campusRepository.save(Campus.builder().id("uc-banilad")
                        .name("University of Cebu - Banilad Campus")
                        .address("Gov. M. Cuenco Ave., Banilad, Cebu City")
                        .latitude(10.33833).longitude(123.91194).build());
                log.info("Seeded 2 campuses (approximate coordinates; verify on OpenStreetMap).");
            }
        } catch (RuntimeException e) {
            log.warn("Could not seed reference data: {}", e.getMessage());
        }
    }
}
