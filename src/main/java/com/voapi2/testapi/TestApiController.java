package com.voapi2.testapi;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/test-api")
public class TestApiController {

    @GetMapping("/users/{id}")
    public String getUser(@PathVariable String id) {

        return "Test user with ID: " + id;
    }

    @PostMapping("/login")
    public String login() {

        return "Test login endpoint";
    }
}