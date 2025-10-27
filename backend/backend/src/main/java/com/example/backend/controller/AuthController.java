package com.example.backend.controller;

import com.example.backend.dto.ApiResponse;
import com.example.backend.model.User;
import com.example.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse> signup(@RequestBody User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Email already exists!"));
        }

        try {
            // Set name from fullName if name is not provided
            if ((user.getName() == null || user.getName().trim().isEmpty()) && 
                user.getFullName() != null && !user.getFullName().trim().isEmpty()) {
                user.setName(user.getFullName().split("\\s+")[0]); // Set first name as name
            }
            
            user.setPassword(passwordEncoder.encode(user.getPassword()));
            User savedUser = userRepository.save(user);
            return ResponseEntity.ok(ApiResponse.success("User registered successfully!", savedUser));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Error during registration: " + e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse> login(@RequestBody User user) {
        return userRepository.findByEmail(user.getEmail())
                .map(dbUser -> {
                    if (passwordEncoder.matches(user.getPassword(), dbUser.getPassword())) {
                        return ResponseEntity.ok(ApiResponse.success("Login successful!"));
                    } else {
                        return ResponseEntity.status(401)
                                .body(ApiResponse.error("Invalid password!"));
                    }
                })
                .orElse(ResponseEntity.status(404)
                        .body(ApiResponse.error("User not found!")));
    }
}
