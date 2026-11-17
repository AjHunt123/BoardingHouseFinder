package com.boardinghousefinder.security;

import java.util.Optional;

/** Checks a login token. Empty means the token is missing, expired, forged or malformed. */
public interface TokenVerifier {

    Optional<AuthenticatedUser> verify(String idToken);
}
