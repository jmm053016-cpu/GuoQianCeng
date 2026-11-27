package com.example.cake.reservation;

import com.example.cake.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.dao.DuplicateKeyException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/admin/v1/reservations", "/api/admin/v1/reservation/slots"})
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

    public record NewSlot(LocalDate bookingDate, LocalTime startTime, LocalTime endTime, Integer capacity) {}

    @PostMapping
    @Transactional
    public ApiResponse<Void> create(@RequestBody NewSlot slot, HttpServletRequest request) {
        if (slot.bookingDate() == null || slot.startTime() == null || slot.endTime() == null
                || !slot.startTime().isBefore(slot.endTime())) {
            throw new IllegalArgumentException("请选择日期，结束时间须晚于开始时间");
        }
        if (slot.capacity() == null || slot.capacity() < 1) {
            throw new IllegalArgumentException("容量须为正整数");
        }
        // Serialize schedule changes for the single MVP shop before checking intersections.
        jdbcTemplate.queryForObject("SELECT id FROM shop WHERE id = 1 AND deleted = 0 FOR UPDATE", Long.class);
        if (Boolean.FALSE.equals(jdbcTemplate.queryForObject("SELECT TIMESTAMP(?, ?) > NOW()",
                Boolean.class, slot.bookingDate(), slot.startTime()))) {
            throw new IllegalArgumentException("档期开始时间须晚于当前时间");
        }
        Integer conflicts = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM reservation_slot
                WHERE shop_id = 1 AND booking_date = ? AND deleted = 0
                    AND start_time < ? AND end_time > ?
                """, Integer.class, slot.bookingDate(), slot.endTime(), slot.startTime());
        if (conflicts != null && conflicts > 0) {
            throw new IllegalArgumentException("与已有档期重叠，请调整时间");
        }
        try {
            jdbcTemplate.update("""
                    INSERT INTO reservation_slot (shop_id, booking_date, start_time, end_time, capacity)
                    VALUES (1, ?, ?, ?, ?)
                    """, slot.bookingDate(), slot.startTime(), slot.endTime(), slot.capacity());
        } catch (DuplicateKeyException ex) {
            throw new IllegalArgumentException("该时段已有档期记录");
        }
        return ApiResponse.success(null, request.getHeader("X-Request-Id"));
    }
}
