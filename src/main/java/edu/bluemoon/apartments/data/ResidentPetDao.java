package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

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

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ResidentPet(
                        rs.getLong("id"),
                        rs.getLong("resident_id"),
                        rs.getString("pet_name"),
                        rs.getString("animal_type"),
                        rs.getString("breed"),
                        rs.getBigDecimal("weight_lbs"),
                        rs.getString("approval_status")),
                residentId);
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

    public List<AdminPetApplication> findAllForAdmin() {
        String sql = """
                SELECT rp.id,
                       rp.resident_id,
                       CONCAT_WS(' ', u.first_name, u.last_name) AS resident_name,
                       u.email AS resident_email,
                       a.unit_number,
                       rp.pet_name,
                       rp.animal_type,
                       rp.breed,
                       rp.weight_lbs,
                       rp.approval_status,
                       COALESCE(a.pets_allowed, FALSE) AS pets_allowed,
                       COALESCE(a.pet_deposit, 0) AS pet_deposit,
                       COALESCE(a.monthly_pet_rent, 0) AS monthly_pet_rent
                FROM resident_pets rp
                JOIN users u ON u.id = rp.resident_id
                LEFT JOIN apartments a ON a.id = u.apartment_id
                ORDER BY
                    CASE
                        WHEN LOWER(rp.approval_status) = 'pending' THEN 0
                        ELSE 1
                    END,
                    rp.id DESC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new AdminPetApplication(
                        rs.getLong("id"),
                        rs.getLong("resident_id"),
                        rs.getString("resident_name"),
                        rs.getString("resident_email"),
                        rs.getString("unit_number"),
                        rs.getString("pet_name"),
                        rs.getString("animal_type"),
                        rs.getString("breed"),
                        rs.getBigDecimal("weight_lbs"),
                        rs.getString("approval_status"),
                        rs.getBoolean("pets_allowed"),
                        rs.getBigDecimal("pet_deposit"),
                        rs.getBigDecimal("monthly_pet_rent")));
    }

    /**
     * Changes only a pending application.
     * Approval is allowed only when the resident's apartment permits pets.
     */
    public int decidePendingApplication(long petId, String decision) {
        String sql = """
                UPDATE resident_pets rp
                SET approval_status = ?,
                    approved_at = CASE
                        WHEN ? = 'Approved' THEN CURRENT_TIMESTAMP
                        ELSE NULL
                    END
                WHERE rp.id = ?
                  AND LOWER(rp.approval_status) = 'pending'
                  AND (
                      ? = 'Denied'
                      OR EXISTS (
                          SELECT 1
                          FROM users u
                          JOIN apartments a ON a.id = u.apartment_id
                          WHERE u.id = rp.resident_id
                            AND a.pets_allowed = TRUE
                      )
                  )
                """;

        return jdbcTemplate.update(
                sql,
                decision,
                decision,
                petId,
                decision);
    }

    /**
     * Returns apartment pet fees and the number of approved pets for a month.
     * The deposit count includes only pets approved during that billing month.
     */
    public PetBillingSummary billingSummaryForResident(
            long residentId,
            LocalDate billingMonth) {
        LocalDate monthStart = billingMonth.withDayOfMonth(1);
        LocalDate nextMonth = monthStart.plusMonths(1);

        Timestamp startTimestamp =
                Timestamp.valueOf(monthStart.atStartOfDay());
        Timestamp nextMonthTimestamp =
                Timestamp.valueOf(nextMonth.atStartOfDay());

        String sql = """
                SELECT
                    COUNT(*) FILTER (
                        WHERE LOWER(COALESCE(rp.approval_status, '')) = 'approved'
                    ) AS approved_pet_count,
                    COUNT(*) FILTER (
                        WHERE LOWER(COALESCE(rp.approval_status, '')) = 'approved'
                          AND rp.approved_at >= ?
                          AND rp.approved_at < ?
                    ) AS pets_approved_this_month,
                    COALESCE(MAX(a.pet_deposit), 0) AS pet_deposit,
                    COALESCE(MAX(a.monthly_pet_rent), 0) AS monthly_pet_rent
                FROM users u
                LEFT JOIN apartments a ON a.id = u.apartment_id
                LEFT JOIN resident_pets rp ON rp.resident_id = u.id
                WHERE u.id = ?
                GROUP BY a.pet_deposit, a.monthly_pet_rent
                """;

        List<PetBillingSummary> summaries = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new PetBillingSummary(
                        rs.getLong("approved_pet_count"),
                        rs.getLong("pets_approved_this_month"),
                        rs.getBigDecimal("pet_deposit"),
                        rs.getBigDecimal("monthly_pet_rent")),
                startTimestamp,
                nextMonthTimestamp,
                residentId);

        return summaries.stream()
                .findFirst()
                .orElse(new PetBillingSummary(
                        0,
                        0,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO));
    }
}