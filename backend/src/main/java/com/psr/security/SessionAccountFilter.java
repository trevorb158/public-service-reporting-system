package com.psr.security;

import com.psr.service.AccountSecurityService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Rechecks the account on each session request so changes revoke existing sessions. */
public class SessionAccountFilter extends OncePerRequestFilter {
    public static final String FINGERPRINT = "psr.accountFingerprint";
    private final AccountSecurityService accounts;
    public SessionAccountFilter(AccountSecurityService accounts) { this.accounts = accounts; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var session = request.getSession(false);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (session != null && auth != null && auth.isAuthenticated()
                && auth.getName().matches("(RESIDENT_[0-9]+|STAFF_[0-9]+_AUTH_[0-9]+|ADMIN_[0-9]+)")) {
            String saved = (String) session.getAttribute(FINGERPRINT);
            String current = accounts.fingerprint(auth.getName()).orElse(null);
            if (saved == null || current == null || !saved.equals(current)) {
                session.invalidate();
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
