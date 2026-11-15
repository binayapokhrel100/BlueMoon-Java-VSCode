package edu.bluemoon.apartments.data;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ResidentProfileDao {
    private final JdbcTemplate jdbcTemplate;

    public ResidentProfileDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<ResidentProfile> findForResident(long userId) {
        String sql = """
                SELECT COALESCE(rp.id, 0) AS id,
                       u.id AS user_id,
                       u.email,
                       u.phone,
                       rp.secondary_email,
                       rp.secondary_phone,
                       rp.emergency_contact_name,
                       rp.emergency_contact_phone,
                       COALESCE(rp.preferred_contact_method, 'Email')
                           AS preferred_contact_method
                FROM users u
                LEFT JOIN resident_profiles rp ON rp.user_id = u.id
                WHERE u.id = ?
                """;

        List<ResidentProfile> profiles = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ResidentProfile(
                        rs.getLong("id"),
                        rs.getLong("user_id"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("secondary_email"),
                        rs.getString("secondary_phone"),
                        rs.getString("emergency_contact_name"),
                        rs.getString("emergency_contact_phone"),
                        rs.getString("preferred_contact_method")),
                userId);

        return profiles.stream().findFirst();
    }

    public void createForResident(
            long residentId,
            String secondaryEmail,
            String secondaryPhone,
            String emergencyContactName,
            String emergencyContactPhone,
            String preferredContactMethod) {

        String sql = """
                INSERT INTO resident_profiles (
                    user_id,
                    secondary_email,
                    secondary_phone,
                    emergency_contact_name,
                    emergency_contact_phone,
                    preferred_contact_method
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                residentId,
                secondaryEmail,
                secondaryPhone,
                emergencyContactName,
                emergencyContactPhone,
                preferredContactMethod);
    }

    @Transactional
    public void updateContactInformation(
            long residentId,
            String email,
            String phone,
            String secondaryEmail,
            String secondaryPhone,
            String emergencyContactName,
            String emergencyContactPhone,
            String preferredContactMethod) {

        int userRowsUpdated = jdbcTemplate.update(
                """
                UPDATE users
                SET email = ?, phone = ?
                WHERE id = ?
                """,
                email,
                phone,
                residentId);

        if (userRowsUpdated == 0) {
            throw new IllegalStateException(
                    "Resident account was not found.");
        }

        int profileRowsUpdated = jdbcTemplate.update(
                """
                UPDATE resident_profiles
                SET secondary_email = ?,
                    secondary_phone = ?,
                    emergency_contact_name = ?,
                    emergency_contact_phone = ?,
                    preferred_contact_method = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE user_id = ?
                """,
                secondaryEmail,
                secondaryPhone,
                emergencyContactName,
                emergencyContactPhone,
                preferredContactMethod,
                residentId);

        if (profileRowsUpdated == 0) {
            createForResident(
                    residentId,
                    secondaryEmail,
                    secondaryPhone,
                    emergencyContactName,
                    emergencyContactPhone,
                    preferredContactMethod);
        }
    }
}