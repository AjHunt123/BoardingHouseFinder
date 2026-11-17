package com.boardinghousefinder.security;

import com.boardinghousefinder.model.Role;

/** Who is calling the API, taken from a verified Firebase login token. role can be null if the token has no role claim. */
public record AuthenticatedUser(String uid, String email, Role role) {
}
