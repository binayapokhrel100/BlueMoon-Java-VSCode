package edu.bluemoon.apartments.data;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;

@Repository
public class ResidentPetDao {
    private final JdbcTemplate jdbcTemplate;

    public ResidentPetDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ResidentPet> findForResident(long residentId) {
        String sql = """
                SELECT id, resident_id, pet_name, animal_type, breed,
                       weight_lbs, approval_status
                FROM resident_pets
                WHERE resident_id = ?
                ORDER BY id
                """;

        return jdbcTemplate.query(sql, (resultSet, rowNumber) -> new ResidentPet(
                resultSet.getLong("id"),
                resultSet.getLong("resident_id"),
                resultSet.getString("pet_name"),
                resultSet.getString("animal_type"),
                resultSet.getString("breed"),
                resultSet.getBigDecimal("weight_lbs"),
                resultSet.getString("approval_status")), residentId);
    }

    public void createForResident(
            long residentId,
            String petName,
            String animalType,
            String breed,
            BigDecimal weightLbs) {
        String sql = """
                INSERT INTO resident_pets (
                    resident_id, pet_name, animal_type, breed, weight_lbs,
                    approval_status
                )
                VALUES (?, ?, ?, ?, ?, 'Pending')
                """;

        jdbcTemplate.update(
                sql,
                residentId,
                petName,
                animalType,
                breed,
                weightLbs);
    }
}