package com.example.cake.reservation;

import com.example.cake.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/v1/reservations")
public class ReservationController {
    private final JdbcTemplate jdbcTemplate;
    public ReservationController(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(defaultValue = "1") long shopId, HttpServletRequest request) {
        List<Map<String, Object>> rows = jdbcTemplate.query("SELECT id, booking_date AS bookingDate, start_time AS startTime, end_time AS endTime, capacity, occupied_count AS occupiedCount, status FROM reservation_slot WHERE shop_id = ? AND deleted = 0 AND booking_date >= CURRENT_DATE ORDER BY booking_date, start_time LIMIT 100", (rs, rowNum) -> {
            Map<String, Object> row = new LinkedHashMap<>(); row.put("id", rs.getLong("id")); row.put("bookingDate", rs.getDate("bookingDate")); row.put("startTime", rs.getTime("startTime")); row.put("endTime", rs.getTime("endTime")); row.put("capacity", rs.getInt("capacity")); row.put("occupiedCount", rs.getInt("occupiedCount")); row.put("status", rs.getString("status")); return row;
        }, shopId);
        return ApiResponse.success(rows, request.getHeader("X-Request-Id"));
    }
}
