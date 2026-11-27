package com.example.cake.order;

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
@RequestMapping("/api/admin/v1/orders")
public class OrderController {
    private final JdbcTemplate jdbcTemplate;

    public OrderController(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") long shopId,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        String sql = "SELECT id, order_no AS orderNo, fulfillment_type AS fulfillmentType, "
                + "booking_date AS bookingDate, booking_start_time AS bookingStartTime, "
                + "payable_amount AS payableAmount, payment_status AS paymentStatus, "
                + "order_status AS orderStatus, contact_name AS contactName, contact_phone AS contactPhone, created_at AS createdAt "
                + "FROM cake_order WHERE shop_id = ? AND deleted = 0 ";
        if (status != null && !status.isBlank()) sql += "AND order_status = ? ";
        sql += "ORDER BY created_at DESC LIMIT 100";
        Object[] params = status == null || status.isBlank() ? new Object[]{shopId} : new Object[]{shopId, status};
        List<Map<String, Object>> rows = jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", rs.getLong("id")); row.put("orderNo", rs.getString("orderNo"));
            row.put("fulfillmentType", rs.getString("fulfillmentType")); row.put("bookingDate", rs.getDate("bookingDate"));
            row.put("bookingStartTime", rs.getTime("bookingStartTime")); row.put("payableAmount", rs.getBigDecimal("payableAmount"));
            row.put("paymentStatus", rs.getString("paymentStatus")); row.put("orderStatus", rs.getString("orderStatus"));
            row.put("contactName", rs.getString("contactName")); row.put("contactPhone", rs.getString("contactPhone"));
            row.put("createdAt", rs.getTimestamp("createdAt")); return row;
        }, params);
        return ApiResponse.success(rows, request.getHeader("X-Request-Id"));
    }
}
