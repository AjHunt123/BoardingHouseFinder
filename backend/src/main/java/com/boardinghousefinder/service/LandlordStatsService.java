package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.LandlordStatsResponse;

public interface LandlordStatsService {

    LandlordStatsResponse statsFor(String landlordUid);
}
