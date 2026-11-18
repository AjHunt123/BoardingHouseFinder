package com.boardinghousefinder.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Reads "Authorization: Bearer <token>", verifies it, refuses suspended/deactivated accounts, and tells
 * Spring Security who the user is. Without a valid token nothing is set and protected endpoints answer 401.
 * (Not a @Component on purpose: SecurityConfig adds it to the security chain exactly once.)
 */
public class FirebaseTokenAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final TokenVerifier tokenVerifier;
    private final BlockedAccounts blockedAccounts;
    private final JsonErrorWriter errorWriter;

    public FirebaseTokenAuthenticationFilter(TokenVerifier tokenVerifier, BlockedAccounts blockedAccounts,
                                             JsonErrorWriter errorWriter) {
        this.tokenVerifier = tokenVerifier;
        this.blockedAccounts = blockedAccounts;
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(PREFIX)) {
            Optional<AuthenticatedUser> verified = tokenVerifier.verify(header.substring(PREFIX.length()).trim());
            if (verified.isPresent()) {
                AuthenticatedUser user = verified.get();
                if (blockedAccounts.isBlocked(user.uid())) {
                    errorWriter.write(request, response, HttpStatus.FORBIDDEN,
                            "Your account is suspended or deactivated. Please contact an administrator.");
                    return;
                }
                List<GrantedAuthority> authorities = user.role() == null
                        ? List.of()
                        : List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name()));
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(user, null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        chain.doFilter(request, response);
    }
}
