package com.example.cake.catalog;

import com.example.cake.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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

    @PostMapping("/products")
    public ApiResponse<Map<String, Object>> createProduct(@RequestBody Map<String, Object> body,
                                                            HttpServletRequest request) {
        String name = Objects.toString(body.get("name"), "").trim();
        Number categoryId = body.get("categoryId") instanceof Number value ? value : null;
        if (name.isBlank() || categoryId == null) {
            throw new IllegalArgumentException("商品名称和分类不能为空");
        }
        String subtitle = Objects.toString(body.get("subtitle"), null);
        Number minPrepareMinutes = body.get("minPrepareMinutes") instanceof Number value ? value : 360;
        jdbcTemplate.update("INSERT INTO cake_product (shop_id, category_id, name, subtitle, min_prepare_minutes, status, booking_status) VALUES (?, ?, ?, ?, ?, 'DRAFT', 'AVAILABLE')",
                1L, categoryId.longValue(), name, subtitle, minPrepareMinutes.intValue());
        Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return ApiResponse.success(Map.of("id", id, "name", name, "status", "DRAFT"), request.getHeader("X-Request-Id"));
    }

    @PutMapping("/products/{id}")
    public ApiResponse<Map<String, Object>> updateProduct(@PathVariable long id, @RequestBody Map<String, Object> body,
                                                            HttpServletRequest request) {
        String name = Objects.toString(body.get("name"), "").trim();
        Number categoryId = body.get("categoryId") instanceof Number value ? value : null;
        Number minPrepareMinutes = body.get("minPrepareMinutes") instanceof Number value ? value : 360;
        if (name.isBlank() || categoryId == null) {
            throw new IllegalArgumentException("商品名称和分类不能为空");
        }
        int updated = jdbcTemplate.update("UPDATE cake_product SET category_id = ?, name = ?, subtitle = ?, min_prepare_minutes = ? WHERE id = ? AND deleted = 0",
                categoryId.longValue(), name, Objects.toString(body.get("subtitle"), null), minPrepareMinutes.intValue(), id);
        if (updated == 0) throw new IllegalArgumentException("商品不存在");
        return ApiResponse.success(Map.of("id", id, "name", name), request.getHeader("X-Request-Id"));
    }

    @PutMapping("/products/{id}/status")
    public ApiResponse<Map<String, Object>> updateProductStatus(@PathVariable long id, @RequestBody Map<String, Object> body,
                                                                  HttpServletRequest request) {
        String status = Objects.toString(body.get("status"), "DRAFT");
        if (!status.equals("DRAFT") && !status.equals("PUBLISHED")) throw new IllegalArgumentException("商品状态不合法");
        int updated = jdbcTemplate.update("UPDATE cake_product SET status = ? WHERE id = ? AND deleted = 0", status, id);
        if (updated == 0) throw new IllegalArgumentException("商品不存在");
        return ApiResponse.success(Map.of("id", id, "status", status), request.getHeader("X-Request-Id"));
    }
}
