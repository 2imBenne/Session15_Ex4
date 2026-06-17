package com.session15_bai4.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import com.session15_bai4.model.User;
import com.session15_bai4.repository.UserRepository;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.save(new User("user", passwordEncoder.encode("user123"), "USER"));
            userRepository.save(new User("librarian", passwordEncoder.encode("lib123"), "LIBRARIAN"));
            userRepository.save(new User("admin", passwordEncoder.encode("admin123"), "ADMIN,USER,LIBRARIAN"));
        }
    }
}
