package com.boardinghousefinder.model;

/** PENDING -> APPROVED / DECLINED (by the landlord) or CANCELLED (by the student); APPROVED -> COMPLETED (stay over) or CANCELLED. */
public enum ReservationStatus { PENDING, APPROVED, DECLINED, CANCELLED, COMPLETED }
