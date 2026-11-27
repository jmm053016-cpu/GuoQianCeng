package com.example.cake.health;

import com.example.cake.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {
    @GetMapping
    public ApiResponse<Map<String, String>> health(HttpServletRequest request) {
        String requestId = request.getHeader("X-Request-Id");
        return ApiResponse.success(Map.of("status", "UP", "service", "cake-ordering-server"), requestId);
    }
}
