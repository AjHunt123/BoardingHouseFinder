package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.ActivityResponse;
import com.boardinghousefinder.dto.UserPresenceResponse;
import com.boardinghousefinder.service.ActivityService;
import com.boardinghousefinder.service.PresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Who is online and what everyone has been doing. Administrators only. */
@RestController
@RequestMapping(value = "/api/admin", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminActivityController {

    private final PresenceService presenceService;
    private final ActivityService activityService;

    /** GET /api/admin/presence?onlineOnly=true — every user with an online/offline flag. */
    @GetMapping("/presence")
    public List<UserPresenceResponse> presence(@RequestParam(defaultValue = "false") boolean onlineOnly) {
        return onlineOnly ? presenceService.online() : presenceService.allUsers();
    }

    /** GET /api/admin/activity?limit=100 — newest actions by anyone. */
    @GetMapping("/activity")
    public List<ActivityResponse> activity(@RequestParam(defaultValue = "100") int limit) {
        return activityService.recent(limit);
    }

    /** GET /api/admin/activity/users/{uid}?limit=100 — newest actions by one user. */
    @GetMapping("/activity/users/{uid}")
    public List<ActivityResponse> userActivity(@PathVariable String uid,
                                               @RequestParam(defaultValue = "100") int limit) {
        return activityService.forUser(uid, limit);
    }
}
