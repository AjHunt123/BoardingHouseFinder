package com.boardinghousefinder.model;

/** DRAFT -> PENDING (submitted) -> APPROVED or REJECTED (by an admin). Landlords can ARCHIVE; admins can SUSPEND. */
public enum ListingStatus { DRAFT, PENDING, APPROVED, REJECTED, SUSPENDED, ARCHIVED }
