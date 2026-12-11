package com.devconnect.DevConnect.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/health")
    public String getHealth() {
        return "DevConnect Application is LIVE and HEALTHY!!!";
    }

    @GetMapping("/api/v1/status")
    public Map<String, Object> getStatus() {
        Map<String, Object> map = new HashMap<>();
        map.put("Status", "Live and Healthy");
        map.put("Application : ","DevConnect");
        map.put("Version : ","1.0.0");
        map.put("DateTime", LocalDateTime.now());

        return map;
    }
}
