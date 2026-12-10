package com.voapi2.controller;

import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @PostMapping("/login")
    public Map<String, String> login(
            @RequestBody Map<String, String> request) {

        String username =
                request.get("username");

        String password =
                request.get("password");

        Map<String, String> response =
                new HashMap<>();

        if ("admin".equals(username)
                && "admin123".equals(password)) {

            response.put(
                    "token",
                    "VOAPI2-DEMO-TOKEN-12345"
            );

            response.put(
                    "message",
                    "Login successful"
            );

            return response;
        }

        response.put(
                "message",
                "Invalid username or password"
        );

        return response;
    }
}