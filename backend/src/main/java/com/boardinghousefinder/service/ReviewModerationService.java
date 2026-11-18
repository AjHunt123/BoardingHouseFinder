package com.boardinghousefinder.service;

/** Administrators can hide a review (it disappears and no longer counts in the rating) and restore it. */
public interface ReviewModerationService {

    void hide(String reviewId);

    void restore(String reviewId);
}
