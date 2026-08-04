package com.sikayetvar.beStaj.auth.config;

import com.sikayetvar.beStaj.auth.entity.Role;
import com.sikayetvar.beStaj.auth.entity.User;
import com.sikayetvar.beStaj.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Register endpoint'i olmadığı için, uygulama ilk kez ayağa kalktığında
 * users tablosu boşsa test amaçlı bir admin ve bir user hesabı oluşturur.
 */
@Component
@RequiredArgsConstructor
public class UserSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {

        if (userRepository.count() > 0)
            return;

        userRepository.save(new User("admin", passwordEncoder.encode("admin123"), Role.ADMIN));
        userRepository.save(new User("user", passwordEncoder.encode("user123"), Role.USER));
    }
}
