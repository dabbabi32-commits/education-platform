package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Repo.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

// Kept separate from UserImpl on purpose: UserImpl needs the PasswordEncoder, and
// this class is needed by the security config, so merging them creates a circular dependency.
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepo userRepo;

    @Override
    public UserDetails loadUserByUsername(String accountName) throws UsernameNotFoundException {
        return userRepo.findByAccountName(accountName)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}