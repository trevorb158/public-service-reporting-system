package com.psr.security;

import com.psr.entity.AuthorityStaff;
import com.psr.entity.Resident;
import com.psr.service.AuthorityStaffService;
import com.psr.service.ResidentService;
import com.psr.service.SystemAdminService;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;

/**
 * Custom UserDetailsService that loads residents and staff members.
 * Residents authenticate with phone number; staff authenticate with username.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final ResidentService residentService;
    private final AuthorityStaffService authorityStaffService;
    private final SystemAdminService systemAdminService;

    public CustomUserDetailsService(ResidentService residentService, AuthorityStaffService authorityStaffService,
            SystemAdminService systemAdminService) {
        this.residentService = residentService;
        this.authorityStaffService = authorityStaffService;
        this.systemAdminService = systemAdminService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Try to find as a resident (phone number)
        Optional<Resident> resident = residentService.findByPhoneNumber(username);
        if (resident.isPresent()) {
            Resident r = resident.get();
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            authorities.add(new SimpleGrantedAuthority("ROLE_RESIDENT"));
            // Store resident ID as principal: "RESIDENT_<id>"
            String principal = "RESIDENT_" + r.getId();
            return User.builder()
                .username(principal)
                .password(r.getPasswordHash())
                .authorities(authorities)
                .build();
        }

        // Try to find as authority staff (username)
        Optional<AuthorityStaff> staff = authorityStaffService.findByUsername(username);
        if (staff.isPresent()) {
            AuthorityStaff s = staff.get();
            if (!s.isActive()) throw new UsernameNotFoundException("Account unavailable");
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            authorities.add(new SimpleGrantedAuthority("ROLE_AUTHORITY_STAFF"));
            // Store staff ID and authority ID: "STAFF_<id>_AUTH_<authorityId>"
            String principal = "STAFF_" + s.getId() + "_AUTH_" + s.getAuthorityId();
            return User.builder()
                .username(principal)
                .password(s.getPasswordHash())
                .authorities(authorities)
                .build();
        }

        var admin = systemAdminService.findByUsername(username);
        if (admin.isPresent()) {
            var account = admin.get();
            return User.builder().username("ADMIN_" + account.getId()).password(account.getPasswordHash())
                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")).build();
        }

        throw new UsernameNotFoundException("User not found: " + username);
    }
}
