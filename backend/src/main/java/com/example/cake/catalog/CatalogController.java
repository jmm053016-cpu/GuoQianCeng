package com.example.cake.catalog;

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
@RequestMapping("/api/admin/v1/catalog")
public class CatalogController {
    private final JdbcTemplate jdbcTemplate;

    public CatalogController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/categories")
    public ApiResponse<List<Map<String, Object>>> categories(
            @RequestParam(defaultValue = "1") long shopId, HttpServletRequest request) {
        List<Map<String, Object>> rows = jdbcTemplate.query(
                "SELECT id, name, sort_no AS sortNo, status FROM category "
                        + "WHERE shop_id = ? AND deleted = 0 ORDER BY sort_no, id",
                (resultSet, rowNum) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", resultSet.getLong("id"));
                    row.put("name", resultSet.getString("name"));
                    row.put("sortNo", resultSet.getInt("sortNo"));
                    row.put("status", resultSet.getString("status"));
                    return row;
                }, shopId);
        return ApiResponse.success(rows, request.getHeader("X-Request-Id"));
    }

    @GetMapping("/products")
    public ApiResponse<List<Map<String, Object>>> products(
            @RequestParam(defaultValue = "1") long shopId,
            @RequestParam(required = false) Long categoryId,
            HttpServletRequest request) {
        String sql = "SELECT p.id, p.category_id AS categoryId, c.name AS categoryName, p.name, "
                + "p.subtitle, p.cover_url AS coverUrl, p.min_prepare_minutes AS minPrepareMinutes, "
                + "p.status, p.booking_status AS bookingStatus "
                + "FROM cake_product p JOIN category c ON c.id = p.category_id "
                + "WHERE p.shop_id = ? AND p.deleted = 0 AND c.deleted = 0 ";
        if (categoryId != null) {
            sql += "AND p.category_id = ? ";
        }
        sql += "ORDER BY p.sort_no, p.id";
        Object[] parameters = categoryId == null ? new Object[]{shopId} : new Object[]{shopId, categoryId};
        List<Map<String, Object>> rows = jdbcTemplate.query(sql, (resultSet, rowNum) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", resultSet.getLong("id"));
            row.put("categoryId", resultSet.getLong("categoryId"));
            row.put("categoryName", resultSet.getString("categoryName"));
            row.put("name", resultSet.getString("name"));
            row.put("subtitle", resultSet.getString("subtitle"));
            row.put("coverUrl", resultSet.getString("coverUrl"));
            row.put("minPrepareMinutes", resultSet.getInt("minPrepareMinutes"));
            row.put("status", resultSet.getString("status"));
            row.put("bookingStatus", resultSet.getString("bookingStatus"));
            return row;
        }, parameters);
        return ApiResponse.success(rows, request.getHeader("X-Request-Id"));
    }
}
