package com.devops.demo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HomeController {

    @GetMapping("/")
    public String home() {

        return "Welcome to Enterprise Jenkins DevSecOps Pipeline";
    }

    @GetMapping("/api/status")
    public Map<String, String> status() {

        return Map.of(
            "application", "Enterprise DevOps Application",
            "status", "UP",
            "version", "1.0.0"
        );
    }
}