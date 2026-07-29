package com.example.arsu.controller;

import com.example.arsu.model.User;
import com.example.arsu.service.UserService;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class LoginRequest {
        @NotBlank(message = "Username is required")
        private String username;

        @NotBlank(message = "Password is required")
        private String password;
    }

    @PostMapping("/register")
    public User registerUser(@Valid @RequestBody User user) {
        log.info("REST request to register user: {}", user.getUsername());
        return userService.registerUser(user);
    }

    @PostMapping("/login")
    public User loginUser(@Valid @RequestBody LoginRequest loginRequest) {
        log.info("REST request to login user: {}", loginRequest.getUsername());
        return userService.loginUser(loginRequest.getUsername(), loginRequest.getPassword());
    }
}