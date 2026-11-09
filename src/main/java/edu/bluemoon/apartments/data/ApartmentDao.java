package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ApartmentDao {
    private final JdbcTemplate jdbcTemplate;

    public ApartmentDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ApartmentSummary getSummary() {
        String sql = """
                SELECT
                    COUNT(*) AS total,
                    COALESCE(SUM(CASE WHEN is_occupied THEN 1 ELSE 0 END), 0) AS occupied,
                    COALESCE(SUM(CASE WHEN is_occupied THEN 0 ELSE 1 END), 0) AS available
                FROM apartments
                """;

        return jdbcTemplate.queryForObject(
                sql,
                (resultSet, rowNumber) -> new ApartmentSummary(
                        resultSet.getInt("total"),
                        resultSet.getInt("occupied"),
                        resultSet.getInt("available")));
    }

    public List<Apartment> findAll() {
        String sql = """
                SELECT id, unit_number, floor, bedrooms, bathrooms, square_feet,
                       monthly_rent, is_occupied, has_patio, parking_type,
                       pets_allowed, pet_deposit, monthly_pet_rent
                FROM apartments
                ORDER BY unit_number
                """;

        return jdbcTemplate.query(sql, (resultSet, rowNumber) -> new Apartment(
                resultSet.getLong("id"),
                resultSet.getString("unit_number"),
                resultSet.getObject("floor", Integer.class),
                resultSet.getInt("bedrooms"),
                resultSet.getBigDecimal("bathrooms"),
                resultSet.getObject("square_feet", Integer.class),
                resultSet.getBigDecimal("monthly_rent"),
                resultSet.getBoolean("is_occupied"),
                resultSet.getBoolean("has_patio"),
                resultSet.getString("parking_type"),
                resultSet.getBoolean("pets_allowed"),
                resultSet.getBigDecimal("pet_deposit"),
                resultSet.getBigDecimal("monthly_pet_rent")));
    }

    public Optional<Apartment> findForResident(long residentId) {
        String sql = """
                SELECT a.id, a.unit_number, a.floor, a.bedrooms, a.bathrooms,
                       a.square_feet, a.monthly_rent, a.is_occupied, a.has_patio,
                       a.parking_type, a.pets_allowed, a.pet_deposit,
                       a.monthly_pet_rent
                FROM apartments a
                JOIN users u ON u.apartment_id = a.id
                WHERE u.id = ?
                """;

        return jdbcTemplate.query(
                sql,
                (resultSet, rowNumber) -> new Apartment(
                        resultSet.getLong("id"),
                        resultSet.getString("unit_number"),
                        resultSet.getObject("floor", Integer.class),
                        resultSet.getInt("bedrooms"),
                        resultSet.getBigDecimal("bathrooms"),
                        resultSet.getObject("square_feet", Integer.class),
                        resultSet.getBigDecimal("monthly_rent"),
                        resultSet.getBoolean("is_occupied"),
                        resultSet.getBoolean("has_patio"),
                        resultSet.getString("parking_type"),
                        resultSet.getBoolean("pets_allowed"),
                        resultSet.getBigDecimal("pet_deposit"),
                        resultSet.getBigDecimal("monthly_pet_rent")),
                residentId
        ).stream().findFirst();
    }

    public void create(
            String unitNumber,
            Integer floor,
            int bedrooms,
            BigDecimal bathrooms,
            Integer squareFeet,
            BigDecimal monthlyRent,
            boolean hasPatio,
            String parkingType,
            boolean petsAllowed,
            BigDecimal petDeposit,
            BigDecimal monthlyPetRent) {

        String sql = """
                INSERT INTO apartments (
                    unit_number,
                    floor,
                    bedrooms,
                    bathrooms,
                    square_feet,
                    monthly_rent,
                    has_patio,
                    parking_type,
                    pets_allowed,
                    pet_deposit,
                    monthly_pet_rent
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                new Object[] {
                        unitNumber,
                        floor,
                        bedrooms,
                        bathrooms,
                        squareFeet,
                        monthlyRent,
                        hasPatio,
                        parkingType,
                        petsAllowed,
                        petDeposit,
                        monthlyPetRent
                },
                new int[] {
                        Types.VARCHAR,
                        Types.INTEGER,
                        Types.INTEGER,
                        Types.DECIMAL,
                        Types.INTEGER,
                        Types.DECIMAL,
                        Types.BOOLEAN,
                        Types.VARCHAR,
                        Types.BOOLEAN,
                        Types.DECIMAL,
                        Types.DECIMAL
                });
    }

    public int update(
            long apartmentId,
            String unitNumber,
            Integer floor,
            int bedrooms,
            BigDecimal bathrooms,
            Integer squareFeet,
            BigDecimal monthlyRent,
            boolean hasPatio,
            String parkingType,
            boolean petsAllowed,
            BigDecimal petDeposit,
            BigDecimal monthlyPetRent) {

        String sql = """
                UPDATE apartments
                SET unit_number = ?,
                    floor = ?,
                    bedrooms = ?,
                    bathrooms = ?,
                    square_feet = ?,
                    monthly_rent = ?,
                    has_patio = ?,
                    parking_type = ?,
                    pets_allowed = ?,
                    pet_deposit = ?,
                    monthly_pet_rent = ?
                WHERE id = ?
                """;

        return jdbcTemplate.update(
                sql,
                new Object[] {
                        unitNumber,
                        floor,
                        bedrooms,
                        bathrooms,
                        squareFeet,
                        monthlyRent,
                        hasPatio,
                        parkingType,
                        petsAllowed,
                        petDeposit,
                        monthlyPetRent,
                        apartmentId
                },
                new int[] {
                        Types.VARCHAR,
                        Types.INTEGER,
                        Types.INTEGER,
                        Types.DECIMAL,
                        Types.INTEGER,
                        Types.DECIMAL,
                        Types.BOOLEAN,
                        Types.VARCHAR,
                        Types.BOOLEAN,
                        Types.DECIMAL,
                        Types.DECIMAL,
                        Types.BIGINT
                });
    }

    public void markOccupied(long apartmentId) {
        String sql = """
                UPDATE apartments
                SET is_occupied = TRUE
                WHERE id = ?
                  AND is_occupied = FALSE
                """;

        int updatedRows = jdbcTemplate.update(sql, apartmentId);

        if (updatedRows == 0) {
            throw new IllegalStateException(
                    "This apartment is already occupied or could not be found.");
        }
    }

    public void releaseForArchivedResident(long apartmentId) {
        String sql = """
                UPDATE apartments
                SET is_occupied = FALSE
                WHERE id = ?
                """;

        int updatedRows = jdbcTemplate.update(sql, apartmentId);

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "The resident's apartment could not be released.");
        }
    }

    public void markAvailable(long apartmentId) {
        String sql = """
                UPDATE apartments
                SET is_occupied = FALSE
                WHERE id = ?
                  AND is_occupied = TRUE
                """;

        int updatedRows = jdbcTemplate.update(sql, apartmentId);

        if (updatedRows == 0) {
            throw new IllegalStateException(
                    "The apartment could not be marked available.");
        }
    }
}