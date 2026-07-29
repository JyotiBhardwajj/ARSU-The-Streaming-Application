package com.example.arsu.service;

import com.example.arsu.exception.InvalidCredentialsException;
import com.example.arsu.model.User;
import com.example.arsu.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Date;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final RedisTemplate<String, Object> redisTemplate;

    @Transactional
    public User registerUser(User user) {
        log.info("Attempting to register user: {}", user.getUsername());
        if (!userRepository.findByUsername(user.getUsername()).isEmpty()) {
            log.warn("Registration failed: Username {} already exists", user.getUsername());
            throw new IllegalArgumentException("Username already exists");
        }
        if (!userRepository.findByEmail(user.getEmail()).isEmpty()) {
            log.warn("Registration failed: Email {} already exists", user.getEmail());
            throw new IllegalArgumentException("Email already exists");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setCreatedAt(new Date());
        user.setUpdatedAt(new Date());
        User savedUser = userRepository.save(user);
        cacheUser(savedUser);
        log.info("User {} registered successfully", user.getUsername());
        return savedUser;
    }

    @Transactional(readOnly = true)
    public User loginUser(String username, String password) {
        log.info("User login attempt for username: {}", username);
        User user = getCachedUser(username);
        if (user == null) {
            user = userRepository.findByUsername(username).stream().findFirst().orElse(null);
            if (user != null) {
                cacheUser(user);
            }
        }
        if (user != null && passwordEncoder.matches(password, user.getPassword())) {
            log.info("User {} logged in successfully", username);
            return user;
        }
        log.warn("Login failed for user: {}", username);
        throw new InvalidCredentialsException("Invalid username or password");
    }

    private void cacheUser(User user) {
        try {
            redisTemplate.opsForValue().set(user.getUsername(), user, 1, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Redis cache write skipped for user {}: {}", user.getUsername(), e.getMessage(), e);
        }
    }

    private User getCachedUser(String username) {
        try {
            return (User) redisTemplate.opsForValue().get(username);
        } catch (Exception e) {
            log.warn("Redis cache read skipped for user {}: {}", username, e.getMessage(), e);
            return null;
        }
    }
}
