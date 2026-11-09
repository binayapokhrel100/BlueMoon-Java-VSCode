package edu.bluemoon.apartments.data;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminMaintenanceDao {
    private final JdbcTemplate jdbcTemplate;

    public AdminMaintenanceDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<AdminMaintenanceRequest> findAllRequests() {
        String sql = """
                SELECT m.request_number,
                       u.first_name,
                       u.last_name,
                       u.email,
                       a.unit_number,
                       m.category,
                       m.location_detail,
                       m.description,
                       m.urgency,
                       m.status,
                       m.created_at
                FROM maintenance_requests m
                JOIN users u ON u.id = m.resident_id
                JOIN apartments a ON a.id = m.apartment_id
                ORDER BY m.created_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new AdminMaintenanceRequest(
                        rs.getString("request_number"),
                        rs.getString("first_name") + " " + rs.getString("last_name"),
                        rs.getString("email"),
                        rs.getString("unit_number"),
                        rs.getString("category"),
                        rs.getString("location_detail"),
                        rs.getString("description"),
                        rs.getString("urgency"),
                        rs.getString("status"),
                        rs.getTimestamp("created_at").toLocalDateTime()
                )
        );
    }
}