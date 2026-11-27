package com.example.cake.shop;

import com.example.cake.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/admin/v1/shop")
public class ShopController {
    private final JdbcTemplate jdbcTemplate;
    public ShopController(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    @GetMapping
    public ApiResponse<Map<String, Object>> get(@RequestParam(defaultValue = "1") long shopId, HttpServletRequest request) {
        Map<String, Object> shop = jdbcTemplate.queryForMap("SELECT id, name, phone, address, announcement, pickup_enabled AS pickupEnabled, delivery_enabled AS deliveryEnabled, business_hours_json AS businessHoursJson, delivery_rule_json AS deliveryRuleJson, status FROM shop WHERE id = ? AND status <> 'CLOSED'", shopId);
        return ApiResponse.success(shop, request.getHeader("X-Request-Id"));
    }

    @PutMapping
    public ApiResponse<Map<String, Object>> update(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        long shopId = body.get("id") instanceof Number value ? value.longValue() : 1L;
        String name = Objects.toString(body.get("name"), "").trim();
        if (name.isBlank()) throw new IllegalArgumentException("门店名称不能为空");
        jdbcTemplate.update("UPDATE shop SET name = ?, phone = ?, address = ?, announcement = ?, pickup_enabled = ?, delivery_enabled = ? WHERE id = ?", name, Objects.toString(body.get("phone"), null), Objects.toString(body.get("address"), null), Objects.toString(body.get("announcement"), null), Boolean.TRUE.equals(body.get("pickupEnabled")) ? 1 : 0, Boolean.TRUE.equals(body.get("deliveryEnabled")) ? 1 : 0, shopId);
        return ApiResponse.success(Map.of("id", shopId, "name", name), request.getHeader("X-Request-Id"));
    }
}
