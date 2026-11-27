package com.example.cake.dashboard;

import com.example.cake.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/v1/dashboard")
public class DashboardController {
    private final JdbcTemplate jdbcTemplate;

    public DashboardController(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary(@RequestParam(defaultValue = "1") long shopId,
                                                      HttpServletRequest request) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("todayOrderCount", scalarLong("SELECT COUNT(*) FROM cake_order WHERE shop_id = ? AND deleted = 0 AND booking_date = CURRENT_DATE", shopId));
        result.put("todayRevenue", scalarDecimal("SELECT COALESCE(SUM(paid_amount), 0) FROM cake_order WHERE shop_id = ? AND deleted = 0 AND booking_date = CURRENT_DATE", shopId));
        result.put("pendingOrderCount", scalarLong("SELECT COUNT(*) FROM cake_order WHERE shop_id = ? AND deleted = 0 AND order_status IN ('PENDING_PAYMENT', 'PENDING_ACCEPT')", shopId));
        result.put("monthOrderCount", scalarLong("SELECT COUNT(*) FROM cake_order WHERE shop_id = ? AND deleted = 0 AND created_at >= DATE_FORMAT(CURRENT_DATE, '%Y-%m-01')", shopId));
        result.put("production", jdbcTemplate.queryForMap("""
                SELECT CURRENT_DATE AS bookingDate, COUNT(*) AS slotCount,
                       COALESCE(SUM(capacity), 0) AS capacity,
                       COALESCE(SUM(occupied_count), 0) AS occupied
                FROM reservation_slot
                WHERE shop_id = ? AND deleted = 0 AND booking_date = CURRENT_DATE AND status = 'OPEN'
                """, shopId));
        result.put("recentOrders", recentOrders(shopId));
        return ApiResponse.success(result, request.getHeader("X-Request-Id"));
    }

    private long scalarLong(String sql, long shopId) { Long value = jdbcTemplate.queryForObject(sql, Long.class, shopId); return value == null ? 0 : value; }
    private BigDecimal scalarDecimal(String sql, long shopId) { BigDecimal value = jdbcTemplate.queryForObject(sql, BigDecimal.class, shopId); return value == null ? BigDecimal.ZERO : value; }
    private List<Map<String, Object>> recentOrders(long shopId) {
        return jdbcTemplate.query("SELECT order_no AS orderNo, contact_name AS contactName, fulfillment_type AS fulfillmentType, payable_amount AS payableAmount, order_status AS orderStatus FROM cake_order WHERE shop_id = ? AND deleted = 0 ORDER BY created_at DESC LIMIT 5", (rs, rowNum) -> {
            Map<String, Object> row = new LinkedHashMap<>(); row.put("orderNo", rs.getString("orderNo")); row.put("contactName", rs.getString("contactName")); row.put("fulfillmentType", rs.getString("fulfillmentType")); row.put("payableAmount", rs.getBigDecimal("payableAmount")); row.put("orderStatus", rs.getString("orderStatus")); return row;
        }, shopId);
    }
}
