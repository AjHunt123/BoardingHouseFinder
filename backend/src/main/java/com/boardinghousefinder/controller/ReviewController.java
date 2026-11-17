package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.ReviewRequest;
import com.boardinghousefinder.dto.ReviewResponse;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /** Students review a stay (approved or completed reservation), once per reservation. */
    @PostMapping(value = "/api/reviews", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse create(@AuthenticationPrincipal AuthenticatedUser user,
                                 @Valid @RequestBody ReviewRequest request) {
        return reviewService.create(user.uid(), request);
    }

    @GetMapping("/api/listings/{id}/reviews")
    public List<ReviewResponse> forListing(@PathVariable String id) {
        return reviewService.listForListing(id);
    }
}
