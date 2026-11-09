package edu.bluemoon.apartments.data;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ResidentVehicleDao {
    private final JdbcTemplate jdbcTemplate;

    public ResidentVehicleDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ResidentVehicle> findForResident(long residentId) {
        String sql = """
                SELECT id, vehicle_year, make, model, color, license_plate,
                       license_state, parking_space_number, created_at
                FROM resident_vehicles
                WHERE resident_id = ?
                ORDER BY created_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new ResidentVehicle(
                        rs.getLong("id"),
                        rs.getObject("vehicle_year", Integer.class),
                        rs.getString("make"),
                        rs.getString("model"),
                        rs.getString("color"),
                        rs.getString("license_plate"),
                        rs.getString("license_state"),
                        rs.getString("parking_space_number"),
                        rs.getTimestamp("created_at").toLocalDateTime()
                ),
                residentId
        );
    }
}